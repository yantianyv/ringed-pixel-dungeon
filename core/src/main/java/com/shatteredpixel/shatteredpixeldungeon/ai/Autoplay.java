package com.shatteredpixel.shatteredpixeldungeon.ai;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.api.Api;
import com.shatteredpixel.shatteredpixeldungeon.api.Result;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.noosa.Game;
import com.watabou.utils.Signal;

import java.util.ArrayDeque;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 托管模式：英雄空闲时把局面交给模型，按它回的玩家级命令代为操作。
 *
 * 一次请求只换一个决策。走在路上、攻击动画、弹窗期间都不请求，所以一次
 * {@code go} 走到远处只需一次调用。任何失败、卡住或英雄阵亡都会自动交还操作。
 *
 * 每次请求带三类上下文：最近行动（命令与结果）、最近事件（游戏日志）、当前局面。
 * 模型看不到自己上一步干了什么就会原地打转，所以前两类和局面一样重要。
 */
public final class Autoplay {

	private static final String SYSTEM =
			"你在一款像素地牢 roguelike 里代替玩家操作，目标是让英雄活得久、下到更深的楼层。\n"
					+ "每回合给你一份局面，你只回一行命令。\n"
					+ "可用命令：\n"
					+ "go <x> <y>          走向该格：纯移动，自动绕路，用于探索和接近目标\n"
					+ "attack <x> <y>      攻击该格敌人（会自动追击），连续攻击同一敌人是正常打法\n"
					+ "pickup [x y]        拾取物品：不带坐标捡脚下，带坐标走过去捡（地图上的 !）\n"
					+ "open <x> <y>        打开该格的箱子或锁着的门\n"
					+ "descend [x y]       下楼：不带坐标踩脚下楼梯，带坐标走到楼梯再下\n"
					+ "ascend [x y]        上楼\n"
					+ "rest                一直休息到被打断（回血用，周围安全时才用）\n"
					+ "wait                原地等一回合\n"
					+ "search              搜寻周围（找陷阱和暗门）\n"
					+ "use <n>             使用/饮用/阅读/装备背包第 n 件物品\n"
					+ "throw <n> <x> <y>   把第 n 件物品投掷到该格（药剂、炸弹、种子）\n"
					+ "drop <n>            丢掉第 n 件物品\n"
					+ "玩法要点：地上的物品值得顺路捡（地图上的 !）；更好的武器护甲、成对的戒指要换上（use）；\n"
					+ "血少先治疗或休息；饥饿时吃东西；被打不过的敌人追上就投掷药剂或用卷轴；\n"
					+ "下楼（地图上的 >）才能到更深的楼层。\n"
					+ "参考最近行动与最近事件：不要重复已经失败的操作，事件里说你缺钥匙就别再开那个箱子。\n"
					+ "附带当前画面截图：用它识别房间类型（陷阱房/迷宫/花园/宝藏房等）、门和物品图标，\n"
					+ "命令里的坐标以文字局面和字符画地图为准，不要用截图估坐标。\n"
					+ "只输出命令本身：不要解释、不要引号、不要代码块。\n";

	/** 两次请求之间的最短间隔，防止空转命令把请求打满。 */
	private static final float MIN_INTERVAL = 1f;
	/** 同一条命令连续出现这么多次就认为卡住了。 */
	private static final int MAX_REPEATS = 4;
	/** 连续这么多条命令执行失败就交还操作。 */
	private static final int MAX_FAILURES = 5;
	private static final int MAX_HISTORY = 10;
	private static final int MAX_EVENTS = 8;

	private static final Pattern COMMAND =
			Pattern.compile("\\b(go|attack|pickup|open|descend|ascend|wait|rest|search|use|throw|drop)\\b[\\s:：,，()（）\\[\\]]*([0-9]+(?:[\\s,，]+[0-9]+){0,2})?");

	private static boolean active;
	private static boolean pending;
	private static int steps;
	private static int repeats;
	private static int failures;
	private static float nextAt;
	private static String lastCommand = "";
	private static String lastNotice = "";
	/** 模型/供应商不接受截图时降级为纯文本，不再重试图。 */
	private static boolean vision = true;

	private static final ArrayDeque<String> history = new ArrayDeque<>();
	private static final ArrayDeque<String> events = new ArrayDeque<>();
	/** 当前这条命令执行期间冒出来的事件，用来把结果和因果一起回喂。 */
	private static final java.util.ArrayList<String> outcomes = new java.util.ArrayList<>();

	private static final Signal.Listener<String> logListener = new Signal.Listener<String>() {
		@Override
		public boolean onSignal(String text) {
			if (text == null || text.equals(GLog.NEW_LINE)) return false;
			//自己打的决策日志不喂回去
			if (text.startsWith("AI：") || text.startsWith("AI: ")) return false;
			events.addLast(text);
			while (events.size() > MAX_EVENTS) events.removeFirst();
			outcomes.add(text);
			return false;
		}
	};

	private Autoplay() {
	}

	public static boolean active() {
		return active;
	}

	/** 给状态条看的当前一句话。 */
	public static String status() {
		if (!lastNotice.isEmpty()) return lastNotice;
		if (pending) return "AI 正在思考…（已决策 " + steps + " 次）";
		return "AI 托管中 · 已决策 " + steps + " 次";
	}

	public static void toggle() {
		if (active) {
			stop(null);
		} else {
			start();
		}
	}

	public static void start() {
		if (active) return;
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) {
			notice(Messages.get(Autoplay.class, "no_hero"));
			return;
		}
		if (SPDSettings.aiApiKey().isEmpty() || SPDSettings.aiModel().isEmpty()) {
			notice(Messages.get(Autoplay.class, "no_config"));
			return;
		}

		active = true;
		pending = false;
		steps = 0;
		repeats = 0;
		failures = 0;
		lastCommand = "";
		lastNotice = "";
		vision = true;
		history.clear();
		events.clear();
		GLog.update.add(logListener);
		nextAt = Game.timeTotal;

		FloatingText.show(hero.sprite.x + hero.sprite.width / 2f, hero.sprite.y - 3,
				Messages.get(Autoplay.class, "started"), 0x44ff88);
	}

	public static void stop(String reason) {
		boolean wasActive = active;
		active = false;
		pending = false;
		if (!wasActive) return;
		GLog.update.remove(logListener);
		if (reason != null) {
			notice(Messages.get(Autoplay.class, "stopped", reason));
		}
	}

	/** 每帧由 {@code GameScene.update()} 调用。 */
	public static void tick() {
		if (!active || pending) return;
		if (Game.timeTotal < nextAt) return;

		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) {
			stop(Messages.get(Autoplay.class, "hero_dead"));
			return;
		}
		//有动作在跑、有弹窗占着、不在关卡里，都不是发请求的时机
		if (!hero.ready || GameScene.showingWindow()) return;

		pending = true;
		String image = vision ? ViewCapture.dataUrl() : null;
		final boolean usedImage = image != null;
		AiApi.complete(SYSTEM, buildRequest(), image, new AiApi.TextCallback() {
			@Override
			public void onText(String text) {
				pending = false;
				if (active) decide(text);
			}

			@Override
			public void onFailure(String reason) {
				pending = false;
				if (!active) return;
				if (usedImage) {
					//供应商或模型不支持图片输入，之后都只发文字
					vision = false;
					record("（截图未被接受，之后只发文字局面）");
					nextAt = Game.timeTotal + MIN_INTERVAL;
					return;
				}
				//偶发的空回复、截断、超时都按可重试处理，连续失败到上限才交还操作
				record("（请求失败：" + reason + "）");
				if (++failures >= MAX_FAILURES) {
					stop(reason);
				} else {
					nextAt = Game.timeTotal + MIN_INTERVAL;
				}
			}
		});
	}

	private static String buildRequest() {
		StringBuilder sb = new StringBuilder();
		if (!history.isEmpty()) {
			sb.append("最近行动（旧→新）：\n");
			for (String line : history) sb.append(line).append('\n');
			sb.append('\n');
		}
		if (!events.isEmpty()) {
			sb.append("最近事件（旧→新）：\n");
			for (String line : events) sb.append(line).append('\n');
			sb.append('\n');
		}
		sb.append(PlayerView.serialize());
		return sb.toString();
	}

	private static void decide(String reply) {
		Hero hero = Dungeon.hero;
		//请求在途时局面可能变了（玩家自己点了一下、开了窗），这一条就作废
		if (hero == null || !hero.isAlive() || !hero.ready || GameScene.showingWindow()) return;

		String command = firstCommand(reply);
		if (command == null) {
			record("（上一条回复无法解析，请只回一行命令，不要解释）");
			if (++failures >= MAX_FAILURES) {
				stop(Messages.get(Autoplay.class, "no_command"));
			}
			nextAt = Game.timeTotal + MIN_INTERVAL;
			return;
		}

		boolean sameAsLast = command.equals(lastCommand);
		lastCommand = command;

		//编号越界、坐标出图这类错误在本地就能判，不该真的去执行
		String invalid = validate(command);
		if (invalid != null) {
			record(command + " -> 未执行：" + invalid);
			if (++failures >= MAX_FAILURES) {
				stop(Messages.get(Autoplay.class, "rejected", command, invalid));
			}
			nextAt = Game.timeTotal + MIN_INTERVAL;
			return;
		}

		outcomes.clear();
		int posBefore = hero.pos;
		Result result = Api.execute(command);
		String outcome = outcomeOf(result);

		//只有「同一条命令且原地不动」才算重复：追击同一个敌人时位置在变，是有效操作
		boolean moved = posBefore != hero.pos;
		if (moved || !sameAsLast || !result.isOk() || command.startsWith("attack")) {
			repeats = 0;
		} else {
			repeats++;
			outcome += "（执行后位置没有变化，重复它不会有新效果，请换目标）";
		}
		record(command + " -> " + outcome);

		if (repeats >= MAX_REPEATS) {
			stop(Messages.get(Autoplay.class, "stuck", command));
			return;
		}
		if (!result.isOk()) {
			if (++failures >= MAX_FAILURES) {
				stop(Messages.get(Autoplay.class, "rejected", command, result.error()));
			}
			nextAt = Game.timeTotal + MIN_INTERVAL;
			return;
		}
		failures = 0;
		steps++;
		lastNotice = "";
		GLog.i(Messages.get(Autoplay.class, "log", command));
		nextAt = Game.timeTotal + MIN_INTERVAL;
	}

	/** 命令的结果：成功时附上它引发的游戏事件，失败时给错误。 */
	private static String outcomeOf(Result result) {
		if (!result.isOk()) return result.error();
		if (outcomes.isEmpty()) return "完成，没有新情况";
		StringBuilder sb = new StringBuilder();
		//最多带两条，避免长文本把历史淹掉
		int from = Math.max(0, outcomes.size() - 2);
		for (int i = from; i < outcomes.size(); i++) {
			if (sb.length() > 0) sb.append('；');
			sb.append(outcomes.get(i));
		}
		return sb.toString();
	}

	private static void record(String line) {
		history.addLast(line);
		while (history.size() > MAX_HISTORY) history.removeFirst();
	}

	private static String validate(String command) {
		Hero hero = Dungeon.hero;
		if (hero == null) return "no hero";
		String[] parts = command.split(" ");
		try {
			switch (parts[0]) {
				case "use":
				case "drop":
					return validateItem(hero, parts[1]);
				case "throw": {
					String error = validateItem(hero, parts[1]);
					return error != null ? error : validateCell(parts[2], parts[3]);
				}
				case "go":
				case "attack":
				case "open":
					return validateCell(parts[1], parts[2]);
				case "pickup":
				case "descend":
				case "ascend":
					return parts.length >= 3 ? validateCell(parts[1], parts[2]) : null;
				default:
					return null;
			}
		} catch (RuntimeException e) {
			return "命令格式不对";
		}
	}

	private static String validateItem(Hero hero, String index) {
		int n = Integer.parseInt(index);
		if (PlayerView.itemAt(hero, n) == null) return "背包里没有第 " + n + " 件物品";
		return null;
	}

	private static String validateCell(String xs, String ys) {
		Level level = Dungeon.level;
		int x = Integer.parseInt(xs), y = Integer.parseInt(ys);
		if (x < 0 || y < 0 || x >= level.width() || y >= level.height()) return "坐标超出地图";
		//走向未探索格、贴墙格都是探路的正常手段，能不能到交给 Hero.handle 判断
		return null;
	}

	/** 模型爱加解释、括号、中文标点：在回复里找第一条能认出来的命令。 */
	private static String firstCommand(String reply) {
		if (reply == null) return null;
		Matcher matcher = COMMAND.matcher(reply.toLowerCase(Locale.ROOT));
		while (matcher.find()) {
			String verb = matcher.group(1);
			if (verb.equals("wait") || verb.equals("rest") || verb.equals("search")) return verb;
			String numbers = matcher.group(2);
			if (numbers == null) {
				//pickup/descend/ascend 可以不带坐标，表示脚下
				if (verb.equals("pickup") || verb.equals("descend") || verb.equals("ascend")) return verb;
				continue;
			}
			String[] parts = numbers.trim().split("[\\s,，]+");
			if (parts.length >= 2 && (verb.equals("go") || verb.equals("attack") || verb.equals("open")
					|| verb.equals("pickup") || verb.equals("descend") || verb.equals("ascend"))) {
				return verb + " " + parts[0] + " " + parts[1];
			}
			if (verb.equals("use") && parts.length >= 1) return "use " + parts[0];
			if (verb.equals("drop") && parts.length >= 1) return "drop " + parts[0];
			if (verb.equals("throw") && parts.length >= 3) {
				return "throw " + parts[0] + " " + parts[1] + " " + parts[2];
			}
		}
		return null;
	}

	private static void notice(String text) {
		GameScene.show(new WndMessage(text));
	}

}
