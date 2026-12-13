package com.shatteredpixel.shatteredpixeldungeon.ai;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.api.Api;
import com.shatteredpixel.shatteredpixeldungeon.api.Result;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.noosa.Game;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 托管模式：英雄空闲时把局面交给模型，按它回的玩家级命令代为操作。
 *
 * 一次请求只换一个决策。走在路上、攻击动画、弹窗期间都不请求，所以一次
 * {@code go} 走到远处只需一次调用。任何失败、卡住或英雄阵亡都会自动交还操作。
 */
public final class Autoplay {

	private static final String SYSTEM =
			"你在一款像素地牢 roguelike 里代替玩家操作，目标是让英雄活得久、下到更深的楼层。\n"
					+ "每回合给你一份局面，你只回一行命令。\n"
					+ "可用命令：\n"
					+ "go <x> <y>          走向该格：自动绕路，到达后自动攻击该格敌人、拾取物品、上下楼梯、开门\n"
					+ "rest                一直休息到被打断（回血用，周围安全时才用）\n"
					+ "wait                原地等一回合\n"
					+ "search              搜寻周围（找陷阱和暗门）\n"
					+ "use <n>             使用/饮用/阅读/装备背包第 n 件物品\n"
					+ "throw <n> <x> <y>   把第 n 件物品投掷到该格（药剂、炸弹、种子）\n"
					+ "drop <n>            丢掉第 n 件物品\n"
					+ "玩法要点：地上的物品值得顺路捡（地图上的 !）；更好的武器护甲、成对的戒指要换上（use）；\n"
					+ "血少先治疗或休息；饥饿时吃东西；被打不过的敌人追上就投掷药剂或用卷轴；\n"
					+ "下楼（地图上的 >）才能到更深的楼层。\n"
					+ "只输出命令本身：不要解释、不要引号、不要代码块。\n";

	/** 两次请求之间的最短间隔，防止空转命令把请求打满。 */
	private static final float MIN_INTERVAL = 1f;
	/** 同一条命令连续出现这么多次就认为卡住了。 */
	private static final int MAX_REPEATS = 8;
	/** 连续这么多条命令执行失败就交还操作。 */
	private static final int MAX_FAILURES = 5;

	private static final Pattern COMMAND =
			Pattern.compile("\\b(go|wait|rest|search|use|throw|drop)\\b[\\s:：,，()（）\\[\\]]*([0-9]+(?:[\\s,，]+[0-9]+){0,2})?");

	private static boolean active;
	private static boolean pending;
	private static int steps;
	private static int repeats;
	private static int failures;
	private static float nextAt;
	private static String lastCommand = "";
	private static String lastError = "";
	private static String lastNotice = "";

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
		lastError = "";
		lastNotice = "";
		nextAt = Game.timeTotal;

		FloatingText.show(hero.sprite.x + hero.sprite.width / 2f, hero.sprite.y - 3,
				Messages.get(Autoplay.class, "started"), 0x44ff88);
	}

	public static void stop(String reason) {
		boolean wasActive = active;
		active = false;
		pending = false;
		if (!wasActive) return;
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
		String view = PlayerView.serialize();
		if (!lastError.isEmpty()) {
			view = "上一步执行失败：" + lastError + "\n\n" + view;
		}
		AiApi.complete(SYSTEM, view, new AiApi.TextCallback() {
			@Override
			public void onText(String text) {
				pending = false;
				if (active) decide(text);
			}

			@Override
			public void onFailure(String reason) {
				pending = false;
				stop(reason);
			}
		});
	}

	private static void decide(String reply) {
		Hero hero = Dungeon.hero;
		//请求在途时局面可能变了（玩家自己点了一下、开了窗），这一条就作废
		if (hero == null || !hero.isAlive() || !hero.ready || GameScene.showingWindow()) return;

		String command = firstCommand(reply);
		if (command == null) {
			stop(Messages.get(Autoplay.class, "no_command"));
			return;
		}

		if (command.equals(lastCommand)) {
			if (++repeats >= MAX_REPEATS) {
				stop(Messages.get(Autoplay.class, "stuck", command));
				return;
			}
		} else {
			repeats = 0;
			lastCommand = command;
		}

		Result result = Api.execute(command);
		if (!result.isOk()) {
			lastError = command + " -> " + result.error();
			if (++failures >= MAX_FAILURES) {
				stop(Messages.get(Autoplay.class, "rejected", command, result.error()));
			}
			nextAt = Game.timeTotal + MIN_INTERVAL;
			return;
		}
		failures = 0;
		lastError = "";
		steps++;
		lastNotice = "";
		GLog.i(Messages.get(Autoplay.class, "log", command));
		nextAt = Game.timeTotal + MIN_INTERVAL;
	}

	/** 模型爱加解释、括号、中文标点：在回复里找第一条能认出来的命令。 */
	private static String firstCommand(String reply) {
		if (reply == null) return null;
		Matcher matcher = COMMAND.matcher(reply.toLowerCase(Locale.ROOT));
		while (matcher.find()) {
			String verb = matcher.group(1);
			if (verb.equals("wait") || verb.equals("rest") || verb.equals("search")) return verb;
			String numbers = matcher.group(2);
			if (numbers == null) continue;
			String[] parts = numbers.trim().split("[\\s,，]+");
			if (verb.equals("go") && parts.length >= 2) return "go " + parts[0] + " " + parts[1];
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
