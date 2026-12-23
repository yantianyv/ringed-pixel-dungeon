package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;

import java.util.ArrayList;
import java.util.List;

/**
 * 原地等待的三类前提：敌人进入近战/射程、状态结束、条件休息。
 *
 * 只看玩家看得见的东西：可见敌人与英雄的距离、英雄状态栏上的图标和饥饿提示。
 * 不读敌人的行动队列或能量，也不为等待预支任何物品。
 * 每次等待都是一次真人输入（点工具栏的等待一下），不是原地空转；
 * 条件休息逐回合点「等待」一下，靠自然回血，不用「长按休息」整段睡完。
 */
final class TravelTacticsWait {
	private TravelTacticsWait() {}

	private static final int MELEE = 1;        // 贴身一格
	private static final int RANGE = 2;        // 两格：法杖、投掷的常见射程
	private static final int TEMPO_TURNS = 6;  // 等敌人靠近的回合预算
	private static final int BUFF_TURNS = 12;  // 等状态自然消退的回合预算
	//条件休息一回合点一次等待，自然回血约每 10 回合 1 点；给足到八成生命的预算，饿了提前收手
	private static final int REST_TURNS = 60;
	private static final int MAX_STEPS = 64;

	static void offer(UiFrame frame) {
		Hero hero = Dungeon.hero;
		Level level = Dungeon.level;
		if (hero == null || level == null || !hero.ready || !hero.isAlive()) return;
		if (TravelTacticsPath.waitButton() == null) return;
		List<Mob> enemies = new ArrayList<>();
		TravelTacticsPath.enemies(hero, level, enemies);

		if (!enemies.isEmpty()) {
			//敌人已经贴身：这时该打或该退，不在这里等。
			if (TravelTacticsPath.guarded(level, hero.pos, enemies)) return;
			Mob near = nearest(hero, level, enemies);
			if (near == null) return;
			frame.bind(near);
			frame.button("等 " + near.name() + " 进近战 ≤" + TEMPO_TURNS + " 回合", () -> Tactics.start(
					"等敌人进近战", MAX_STEPS, await(near, MELEE)));
			if (level.distance(hero.pos, near.pos) > RANGE) {
				frame.bind(near);
				frame.button("等 " + near.name() + " 进射程 ≤" + TEMPO_TURNS + " 回合", () -> Tactics.start(
						"等敌人进射程", MAX_STEPS, await(near, RANGE)));
			}
			return;
		}

		String state = endingState(hero);
		if (state != null) {
			frame.bind(hero);
			frame.button("等「" + state + "」结束 ≤" + BUFF_TURNS + " 回合", () -> Tactics.start(
					"等状态结束", MAX_STEPS, untilGone(state)));
		}
		int hp = hero.HP, full = hero.HT;
		int target = Math.min(full, Math.max(hp + 1, (full * 4 + 4) / 5));
		if (hp < target) {
			frame.bind(hero);
			frame.button("休到八成生命", () -> Tactics.start("休到八成生命", MAX_STEPS, rest(target)));
		}
		if (hp < full) {
			frame.bind(hero);
			frame.button("休到满生命", () -> Tactics.start("休到满生命", MAX_STEPS, rest(full)));
		}
	}

	private static Mob nearest(Hero hero, Level level, List<Mob> enemies) {
		Mob best = null;
		for (Mob mob : enemies) {
			if (best == null || level.distance(hero.pos, mob.pos) < level.distance(hero.pos, best.pos)) best = mob;
		}
		return best;
	}

	/** 状态栏上看得见的那个状态名；没有就返回 null。 */
	private static String endingState(Hero hero) {
		for (Buff buff : hero.buffs()) {
			if (buff.icon() == BuffIndicator.NONE) continue;
			String name = buff.name();
			if (name == null || name.trim().isEmpty()) continue;
			return name.trim();
		}
		return null;
	}

	private static boolean stillThere(Hero hero, String state) {
		for (Buff buff : hero.buffs()) {
			if (buff.icon() == BuffIndicator.NONE) continue;
			String name = buff.name();
			if (name != null && name.trim().equals(state)) return true;
		}
		return false;
	}

	/** 等指定敌人走到 range 格以内；它消失、贴身、进入射程或到点都交回。 */
	private static Tactics.Step await(final Mob target, final int range) {
		return new Tactics.Step() {
			private float start = -1;

			@Override public String run(int done) {
				Hero hero = Dungeon.hero;
				Level level = Dungeon.level;
				if (!TravelTacticsPath.usable(hero, level)) return "当前不可行动";
				if (level.distance(hero.pos, target.pos) <= range) {
					return range == MELEE ? "敌人已到近战范围，改由战斗处理" : "敌人已进入射程，改由战斗处理";
				}
				if (start < 0) start = TravelTacticsPath.turn();
				if (TravelTacticsPath.turn() - start > TEMPO_TURNS) return "等够 " + TEMPO_TURNS + " 回合，敌人还没靠近";
				List<Mob> enemies = new ArrayList<>();
				TravelTacticsPath.enemies(hero, level, enemies);
				if (!enemies.contains(target)) return "目标已不在视野";
				if (TravelTacticsPath.guarded(level, hero.pos, enemies)) return "别的敌人已经贴身";
				if (TravelTacticsPath.aimed(level, hero.pos, enemies)) return "已有敌人正对着这里，不再枯等";
				Button wait = TravelTacticsPath.waitButton();
				if (wait == null || !wait.aiClick()) return "当前无法等待";
				return null;
			}
		};
	}

	/** 等一个状态自然结束；状态没了、来敌人或到点都交回。 */
	private static Tactics.Step untilGone(String state) {
		return new Tactics.Step() {
			private float start = -1;

			@Override public String run(int done) {
				Hero hero = Dungeon.hero;
				Level level = Dungeon.level;
				if (!TravelTacticsPath.usable(hero, level)) return "当前不可行动";
				if (start < 0) start = TravelTacticsPath.turn();
				List<Mob> enemies = new ArrayList<>();
				TravelTacticsPath.enemies(hero, level, enemies);
				if (!enemies.isEmpty()) return "视野里出现了敌人，改由战斗处理";
				if (!stillThere(hero, state)) return "「" + state + "」已结束";
				if (TravelTacticsPath.turn() - start >= BUFF_TURNS) return "等够 " + BUFF_TURNS + " 回合，状态还在";
				Button wait = TravelTacticsPath.waitButton();
				if (wait == null || !wait.aiClick()) return "当前无法等待";
				return null;
			}
		};
	}

	/**
	 * 条件休息：每回合点一次工具栏「等待」（一次短休、一回合），靠英雄自身回血逐回合达标。
	 * 不用长按休息整段睡完；生命到目标、饿了、来敌人、受伤或到点都交回。
	 */
	private static Tactics.Step rest(int target) {
		return new Tactics.Step() {
			private float start = -1;

			@Override public String run(int done) {
				Hero hero = Dungeon.hero;
				Level level = Dungeon.level;
				if (!TravelTacticsPath.usable(hero, level)) return "当前不可行动";
				if (start < 0) start = TravelTacticsPath.turn();
				if (hero.HP >= target || hero.HP >= hero.HT) return "生命已达目标";
				if (hungry(hero)) return "已经饿了，不再休息";
				List<Mob> enemies = new ArrayList<>();
				TravelTacticsPath.enemies(hero, level, enemies);
				if (!enemies.isEmpty()) return "视野里出现了敌人，不再休息";
				if (TravelTacticsPath.turn() - start > REST_TURNS) return "休息够 " + REST_TURNS + " 回合仍未达标";
				Button wait = TravelTacticsPath.waitButton();
				if (wait == null || !wait.aiClick()) return "当前无法等待";
				return null;
			}
		};
	}

	/** 饿了或更糟：玩家在状态栏上看得见，就停止休息。 */
	private static boolean hungry(Hero hero) {
		Hunger hunger = hero.buff(Hunger.class);
		return hunger != null && hunger.icon() != BuffIndicator.NONE;
	}
}
