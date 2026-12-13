package com.shatteredpixel.shatteredpixeldungeon.ai;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.api.Api;
import com.shatteredpixel.shatteredpixeldungeon.api.Result;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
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
			"你在一款像素地牢 roguelike 里代替玩家操作。每回合给你一份当前局面，你只回一行命令。\n"
					+ "可用命令：\n"
					+ "go <x> <y>  走向该格：会自动绕路，到达后自动处理该格上的敌人、物品、楼梯\n"
					+ "wait        原地等一回合\n"
					+ "use <n>     使用背包里编号为 n 的物品\n"
					+ "坐标写作 (x,y)，x 向右增大，y 向下增大；要攻击相邻敌人就 go 到它所在的格；"
					+ "要下楼就 go 到「下楼」所在的格。\n"
					+ "只输出命令本身：不要解释、不要引号、不要代码块。";

	/** 两次请求之间的最短间隔，防止空转命令把请求打满。 */
	private static final float MIN_INTERVAL = 1f;
	/** 同一条命令连续出现这么多次就认为卡住了。 */
	private static final int MAX_REPEATS = 8;
	/** 连续这么多条命令执行失败就交还操作。 */
	private static final int MAX_FAILURES = 3;

	private static final Pattern COMMAND =
			Pattern.compile("\\b(go|wait|use)\\b[\\s:：,，()（）\\[\\]]*([0-9]+(?:[\\s,，]+[0-9]+)?)?");

	private static boolean active;
	private static boolean pending;
	private static int steps;
	private static int repeats;
	private static int failures;
	private static float nextAt;
	private static String lastCommand = "";

	private Autoplay() {
	}

	public static boolean active() {
		return active;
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
		nextAt = Game.elapsed;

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
		if (Game.elapsed < nextAt) return;

		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) {
			stop(Messages.get(Autoplay.class, "hero_dead"));
			return;
		}
		//有动作在跑、有弹窗占着、不在关卡里，都不是发请求的时机
		if (!hero.ready || GameScene.showingWindow()) return;

		pending = true;
		AiApi.complete(SYSTEM, PlayerView.serialize(), new AiApi.TextCallback() {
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
			//模型给错目标是常事，连错三条再交还操作
			if (++failures >= MAX_FAILURES) {
				stop(Messages.get(Autoplay.class, "rejected", command, result.error()));
			}
			nextAt = Game.elapsed + MIN_INTERVAL;
			return;
		}
		failures = 0;
		steps++;
		nextAt = Game.elapsed + MIN_INTERVAL;
	}

	/** 模型爱加解释、括号、中文标点：在回复里找第一条能认出来的命令。 */
	private static String firstCommand(String reply) {
		if (reply == null) return null;
		Matcher matcher = COMMAND.matcher(reply.toLowerCase(Locale.ROOT));
		while (matcher.find()) {
			String verb = matcher.group(1);
			if (verb.equals("wait")) return "wait";
			String numbers = matcher.group(2);
			if (numbers == null) continue;
			String[] parts = numbers.trim().split("[\\s,，]+");
			if (verb.equals("go") && parts.length >= 2) return "go " + parts[0] + " " + parts[1];
			if (verb.equals("use") && parts.length >= 1) return "use " + parts[0];
		}
		return null;
	}

	private static void notice(String text) {
		GameScene.show(new WndMessage(text));
	}

}
