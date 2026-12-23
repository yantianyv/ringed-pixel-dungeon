package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.WildMagic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.ai.PlayerView;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 按当前局面提供短期战术按钮。
 *
 * 每个按钮只启动一段本地推进的动作序列：一次点击执行一次真人输入（点格或点控件），
 * 次数是上限而不是承诺。每一步都按对象身份重认目标，重算射线、邻接与落点，
 * 只用玩家看得见的敌人、陷阱和物品，不为攻击目标走路，也不读敌人的行动队列。
 * 走位每次只点相邻一格，绝不点远处格子让英雄自行穿越未核对的路径。
 * 受伤、新敌人、敌人贴身、弹窗或选格由执行器（{@link Tactics}）统一交回决策权。
 */
final class CombatTactics {
	private CombatTactics() {}

	private static final int COMBO = 2;      //连续近战：默认只打两下，避免把好局打崩
	private static final int SUSTAIN = 6;    //继续近战：打到目标倒下或局面变化为止
	private static final int BOW = 6;        //弓：射到贴身（执行器也会在敌人贴身时交回）
	private static final int THROW = 3;      //投掷：受携带数量与该上限双重限制
	private static final int ZAP = 2;        //魔弹：最多连打两发，看效果与充能
	private static final int HIT_RUN = 3;    //边打边退：攻-退-攻
	private static final int GUARD = 4;      //守门/窄道：最多等四回合
	private static final int KITE = 4;       //保持距离：射或退
	private static final int RETREAT = 4;    //安全撤退：最多连退几格，每格一次点击

	/** 点击时按此刻局面对齐守卫，再生成这一步的输入。 */
	private interface Plan {
		Tactics.Step begin(Guard guard);
	}

	static void offer(UiFrame frame) {
		Hero hero = Dungeon.hero;
		Level level = Dungeon.level;
		if (hero == null || level == null || !hero.ready || !hero.isAlive()) return;
		if (GameScene.targeting() != null || GameScene.interfaceBlockingHero()) return;

		List<Mob> near = new ArrayList<>(), far = new ArrayList<>();
		for (Mob mob : level.mobs) {
			if (mob.alignment != Char.Alignment.ENEMY || !PlayerView.visibleEnemy(hero, level, mob)) continue;
			if (level.adjacent(hero.pos, mob.pos)) near.add(mob);
			else far.add(mob);
		}
		if (near.isEmpty() && far.isEmpty()) return;

		//offer 只读局面：不点按钮、不打开瞄准器、不写任何对象状态。
		List<Offer> offers = new ArrayList<>();
		if (!near.isEmpty()) {
			for (Mob mob : near.subList(0, Math.min(near.size(), 2))) melee(offers, hero, level, mob);
		}
		retreat(offers, hero, level, nearest(hero, level, near.isEmpty() ? far : near));
		if (!far.isEmpty()) {
			Mob threat = nearest(hero, level, far);
			guard(offers, hero, level, threat);
			ranged(offers, hero, level, threat);
		}
		if (offers.isEmpty()) return;

		List<Offer> shown = new ArrayList<>();
		for (Offer offer : offers) if (offer.stillOffered()) shown.add(offer);
		if (shown.isEmpty()) return;
		frame.line("战斗战术（点击后本地推进，受伤或局面变化即重新决策）");
		for (Offer offer : shown) {
			frame.bind(hero);
			if (offer.subject != null) frame.bind(offer.subject);
			if (offer.item != null) frame.bind(offer.item);
			frame.button(offer.label, () -> Tactics.start(offer.label, offer.max, offer.plan.begin(new Guard())));
		}
	}

	// ---------- 近战：只打邻格，不追 ----------

	private static void melee(List<Offer> offers, Hero hero, Level level, Mob mob) {
		String who = mob.name() + " " + at(level, mob.pos);
		offers.add(new Offer("连击" + COMBO + " " + who, COMBO, mob, null, guard -> combo(guard, mob),
				plan -> readyFor(plan.hero, plan.level, mob, true)));
		offers.add(new Offer("续战 " + who, SUSTAIN, mob, null, guard -> combo(guard, mob),
				plan -> readyFor(plan.hero, plan.level, mob, true)));
		if (stepBack(hero, level, mob.pos) >= 0) {
			offers.add(new Offer("边打边退" + HIT_RUN + " " + who, HIT_RUN, mob, null, guard -> hitRun(guard, mob),
				plan -> readyFor(plan.hero, plan.level, mob, true) && stepBack(plan.hero, plan.level, mob.pos) >= 0));
		}
	}

	private static Tactics.Step combo(Guard guard, Mob target) {
		return done -> {
			String stop = guard.ready();
			if (stop != null) return stop;
			String gone = check(guard, target, true);
			if (gone != null) return gone;
			GameScene.handleCell(target.pos);
			return null;
		};
	}

	/** 攻-退-攻：偶数步打邻格，奇数步退一格，退路每步重挑。 */
	private static Tactics.Step hitRun(Guard guard, Mob target) {
		return done -> {
			String stop = guard.ready();
			if (stop != null) return stop;
			String gone = check(guard, target, done % 2 == 0);
			if (gone != null) return gone;
			if (done % 2 == 0) {
				GameScene.handleCell(target.pos);
				return null;
			}
			int back = stepBack(guard.hero, guard.level, target.pos);
			if (back < 0) return "没有安全的退路";
			return walk(guard, back, done);
		};
	}

	// ---------- 走位：退一格、安全撤退到门口/窄道、守门、窄道 ----------

	private static void retreat(List<Offer> offers, Hero hero, Level level, Mob threat) {
		if (threat == null) return;
		int one = stepBack(hero, level, threat.pos);
		if (one >= 0) offers.add(new Offer("退1格 " + at(level, one), 1, null, null, guard -> moveOne(one),
				plan -> stepBack(plan.hero, plan.level, threat.pos) >= 0));
		int away = stepBackSafe(hero, level);
		if (away >= 0) {
			offers.add(new Offer("安全撤退 ≤" + RETREAT + " " + at(level, away), RETREAT, null, null,
					guard -> done -> retreatOne(guard, done),
					plan -> stepBackSafe(plan.hero, plan.level) >= 0));
			return;
		}
		//无直接安全退路时才考虑退到已知安全路径尽头的门口/窄道，用途写清以免被当成原地退开。
		int toChoke = stepBackToChoke(hero, level, threat.pos);
		if (toChoke >= 0) {
			offers.add(new Offer("退向门口/窄道 ≤" + RETREAT + " " + at(level, toChoke), RETREAT, null, null,
					guard -> done -> retreatOne(guard, done),
					plan -> stepBackSafe(plan.hero, plan.level) >= 0
							|| stepBackToChoke(plan.hero, plan.level, threat.pos) >= 0));
		}
	}

	private static Tactics.Step moveOne(int cell) {
		return done -> {
			String stop = Dungeon.hero == null || Dungeon.level == null ? "局面已变化" : null;
			if (stop != null) return stop;
			if (!Dungeon.hero.ready) return "尚未轮到你行动";
			if (GameScene.targeting() != null || QuickSlotButton.targetingSlot != -1) return "瞄准还没有结束";
			if (GameScene.interfaceBlockingHero()) return "界面正在接管输入";
			if (Dungeon.hero.pos == cell) return "已经在这一格";
			if (!Dungeon.level.adjacent(Dungeon.hero.pos, cell)) return "只按相邻格移动";
			if (!safe(Dungeon.hero, Dungeon.level, cell)) return "落点已不安全";
			GameScene.handleCell(cell);
			return null;
		};
	}

	/** 安全撤退的每一步：只点相邻格，每步重新挑一个更远且不贴其他敌人的邻格；没有直接退路时沿已知安全路径退向门口/窄道。 */
	private static String retreatOne(Guard guard, int done) {
		Hero hero = guard.hero;
		int next = stepBackSafe(hero, guard.level);
		if (next < 0) {
			int threat = nearestThreat(hero, guard.level);
			if (threat >= 0) next = stepBackToChoke(hero, guard.level, threat);
		}
		if (next < 0) return "没有更安全的邻格";
		return walk(guard, next, done);
	}

	/**
	 * 守门与窄道：站在可卡位的位置才等敌人自己走进来。
	 * 门与窄道里只留一个通往贴身敌人的入口，且该入口当前可走（关着的门挡住即不提供）。
	 */
	private static void guard(List<Offer> offers, Hero hero, Level level, Mob threat) {
		if (chokeStance(level, hero.pos, threat.pos)) {
			String label = door(level, hero.pos) ? "守门卡位 ≤" + GUARD : "窄道卡位 ≤" + GUARD;
			offers.add(new Offer(label, GUARD, threat, null, guard -> hold(guard, threat),
					plan -> readyFor(plan.hero, plan.level, threat, false)
							&& chokeStance(plan.level, plan.hero.pos, threat.pos)));
		}
	}

	private static Tactics.Step hold(Guard guard, Mob target) {
		return done -> {
			String stop = guard.ready();
			if (stop != null) return stop;
			String gone = check(guard, target, false);
			if (gone != null) return gone;
			if (guard.level.adjacent(guard.hero.pos, target.pos)) {
				GameScene.handleCell(target.pos);
				return null;
			}
			if (!chokeStance(guard.level, guard.hero.pos, target.pos)) return "站位已不在门口或窄道";
			//只按回合等待，不查敌人还需要几回合：等待本身就是一次真人输入。
			Button wait = Toolbar.waitButton();
			if (wait == null || !wait.visible || !wait.active || !wait.aiClick()) return "当前无法等待";
			return null;
		};
	}

	// ---------- 远程：弓连射至贴身、有限投掷、单体法杖 ----------

	private static void ranged(List<Offer> offers, Hero hero, Level level, Mob target) {
		if (!CombatBrief.CLEAR.equals(CombatBrief.lineOfFire(hero, level, target))) return;
		String who = target.name() + " " + at(level, target.pos);
		for (int slot = 0; slot < QuickSlot.SIZE; slot++) {
			if (!Dungeon.quickslot.isNonePlaceholder(slot)) continue;
			Item item = Dungeon.quickslot.getItem(slot);
			if (item == null || !InventoryBrief.accessible(hero, item)) continue;
			Button button = QuickSlotButton.quickAction(slot);
			if (button == null || !button.visible || !button.active) continue;
			if (AimedAction.verb(item) == null) continue;
			if (item instanceof SpiritBow) {
				offers.add(new Offer("弓射至贴身 " + who, BOW, target, item,
						guard -> shoot(guard, target, item, button),
						plan -> readyFor(plan.hero, plan.level, target, false)
								&& hasLine(plan.hero, plan.level, target) && AimedAction.verb(item) != null));
				offers.add(new Offer("保持距离 ≤" + KITE + " " + who, KITE, target, item,
						guard -> kite(guard, target, item, button),
						plan -> readyFor(plan.hero, plan.level, target, false) && AimedAction.verb(item) != null));
			} else if (item instanceof MissileWeapon) {
				int max = Math.min(item.quantity(), THROW);
				if (max <= 0) continue;
				offers.add(new Offer("连投≤" + max + " " + item.title() + " → " + who, max, target, item,
						guard -> shoot(guard, target, item, button),
						plan -> readyFor(plan.hero, plan.level, target, false)
								&& hasLine(plan.hero, plan.level, target) && AimedAction.verb(item) != null
								&& item.quantity() > 0));
			} else if (single(hero, item)) {
				offers.add(new Offer("魔弹单发≤" + ZAP + " " + item.title() + " → " + who, ZAP, target, item,
						guard -> shoot(guard, target, item, button),
						plan -> readyFor(plan.hero, plan.level, target, false) && single(plan.hero, item)
								&& hasLine(plan.hero, plan.level, target)));
			}
		}
	}

	/**
	 * 只给魔法飞弹连发：标签写的是「单发」，上限只给魔弹，不连带其他法杖。
	 * 瓦解、雷霆等会穿透或连锁伤到其他角色，不进这里。
	 * 只认玩家可见的状态：物品名称已公开为魔弹（对照同一套文案），实际默认动作是普通施法，
	 * 且界面上的充能是大于 0 的数字；伪装、未鉴定、元素技模式或「0/…」「?/…」都不提供。
	 */
	private static boolean single(Hero hero, Item item) {
		Wand wand = item instanceof Wand ? (Wand) item
				: item instanceof MagesStaff ? ((MagesStaff) item).wand() : null;
		if (!(wand instanceof WandOfMagicMissile) || hero == null) return false;
		if (!Wand.AC_ZAP.equals(item.defaultAction())) return false;
		if (!wandNameKnown(wand)) return false;
		return chargesVisible(item.status());
	}

	/** 界面上显示的名字确实是「魔弹法杖」；未鉴定、被伪装或改名都对不上。 */
	private static boolean wandNameKnown(Wand wand) {
		return wand.name().equals(Messages.get(WandOfMagicMissile.class, "name"));
	}

	/** 快捷栏/物品格上的充能文字要是「数字/数字」且当前数大于 0；「0/…」「?/…」和隐藏状态都不算。 */
	private static boolean chargesVisible(String status) {
		if (status == null) return false;
		int slash = status.indexOf('/');
		if (slash <= 0 || slash + 1 >= status.length()) return false;
		String current = status.substring(0, slash).trim();
		if (current.isEmpty() || current.equals("?")) return false;
		for (int i = 0; i < current.length(); i++) {
			if (!Character.isDigit(current.charAt(i))) return false;
		}
		return Integer.parseInt(current) > 0;
	}

	private static Tactics.Step shoot(Guard guard, Mob target, Item item, Button button) {
		return done -> {
			String stop = guard.ready();
			if (stop != null) return stop;
			String gone = check(guard, target, false);
			if (gone != null) return gone;
			return letFly(guard, target, item, button);
		};
	}

	/** 保持距离：拉开到两格以上再射，两格内先退一格；贴身由执行器交回。 */
	private static Tactics.Step kite(Guard guard, Mob target, Item item, Button button) {
		return done -> {
			String stop = guard.ready();
			if (stop != null) return stop;
			String gone = check(guard, target, false);
			if (gone != null) return gone;
			if (guard.level.distance(guard.hero.pos, target.pos) <= 2) {
				int back = stepBack(guard.hero, guard.level, target.pos);
				if (back < 0) return "没有可退的格子";
				return walk(guard, back, done);
			}
			return letFly(guard, target, item, button);
		};
	}

	/** 发射前的最后一次核对：物品还在身上、目标不贴身、射线未变、瞄准器确实打开。 */
	private static String letFly(Guard guard, Mob target, Item item, Button button) {
		Hero hero = guard.hero;
		Level level = guard.level;
		if (!InventoryBrief.accessible(hero, item)) return "物品已不在身上";
		if (AimedAction.verb(item) == null) return "该物品此刻不可用";
		if (level.adjacent(hero.pos, target.pos)) return "敌人已贴身，改用近战";
		if (!CombatBrief.CLEAR.equals(CombatBrief.lineOfFire(hero, level, target))) return "射线已受阻";
		if (item instanceof Wand || item instanceof MagesStaff) {
			Wand wand = item instanceof Wand ? (Wand) item : ((MagesStaff) item).wand();
			if (wand == null || !wandNameKnown(wand) || !chargesVisible(item.status()))
				return "法杖充能不足或看不清";
			if (wand instanceof WandOfMagicMissile && !Wand.AC_ZAP.equals(item.defaultAction()))
				return "当前动作不是普通施法";
			if (wand instanceof WandOfMagicMissile && hero.buff(MagicImmune.class) != null
					&& hero.buff(WildMagic.WildMagicTracker.class) == null) return "当前被禁魔";
		}
		int cell = target.pos;
		if (!AimedAction.fire(hero, level, item, button, target, cell)) return "瞄准未打开";
		return null;
	}

	// ---------- 单步执行与重验 ----------

	/** 点相邻格走一次。返回 null 表示已派发，否则是不能走的原因。 */
	private static String walk(Guard guard, int cell, int done) {
		Hero hero = guard.hero;
		if (hero.pos == cell) return "已经在这一格";
		if (!guard.level.adjacent(hero.pos, cell)) return "只按相邻格移动";
		if (!safe(hero, guard.level, cell)) return "落点已不安全";
		if (guard.moveStep >= 0 && guard.moveStep < done && hero.pos == guard.moveFrom) return "上次移动未生效";
		guard.moveFrom = hero.pos;
		guard.moveStep = done;
		GameScene.handleCell(cell);
		return null;
	}

	/** 按对象身份复核目标：同格换成别的角色也不再打，超出攻击范围就停手，不追击。 */
	private static String check(Guard guard, Mob target, boolean requireAdjacent) {
		Hero hero = guard.hero;
		Level level = guard.level;
		if (target == null || !target.isAlive() || target.pos < 0) return "目标已消失";
		if (Actor.findChar(target.pos) != target) return "目标格已换人";
		if (!PlayerView.visibleEnemy(hero, level, target)) return "目标已不可见";
		if (requireAdjacent && !level.adjacent(hero.pos, target.pos)) return "目标已不在邻格，不追击";
		return null;
	}

	/** offer 阶段的只读核对：看同一英雄、同一层是否仍满足条件。不点任何控件。 */
	private static boolean readyFor(Hero hero, Level level, Mob target, boolean adjacent) {
		if (hero == null || level == null || Dungeon.hero != hero || Dungeon.level != level) return false;
		if (!hero.ready || !hero.isAlive()) return false;
		if (target == null || !target.isAlive() || target.pos < 0) return false;
		if (Actor.findChar(target.pos) != target) return false;
		if (!PlayerView.visibleEnemy(hero, level, target)) return false;
		return !adjacent || level.adjacent(hero.pos, target.pos);
	}

	private static boolean hasLine(Hero hero, Level level, Mob target) {
		return CombatBrief.CLEAR.equals(CombatBrief.lineOfFire(hero, level, target));
	}

	/** 战术起点：只记对局与上一次点过的移动；公共中断由执行器负责。 */
	private static final class Guard {
		final Hero hero = Dungeon.hero;
		final Level level = Dungeon.level;
		final int depth = Dungeon.depth;
		int moveFrom = -1, moveStep = -1;

		String ready() {
			if (Dungeon.hero != hero || Dungeon.level != level || Dungeon.depth != depth) return "局面已变化";
			if (!hero.isAlive()) return "英雄已阵亡";
			if (!hero.ready) return "尚未轮到你行动";
			if (GameScene.targeting() != null || QuickSlotButton.targetingSlot != -1) return "瞄准还没有结束";
			if (GameScene.interfaceBlockingHero()) return "界面正在接管输入";
			return null;
		}
	}

	private interface Check {
		boolean stillValid(Guard guard);
	}

	private static final class Offer {
		final String label;
		final int max;
		final Object subject, item;
		final Plan plan;
		final Check check;

		Offer(String label, int max, Object subject, Object item, Plan plan, Check check) {
			this.label = label;
			this.max = max;
			this.subject = subject;
			this.item = item;
			this.plan = plan;
			this.check = check;
		}

		/** 绑定前再核一次：只读当前局面，不触发点击或打开界面。 */
		boolean stillOffered() {
			Guard guard = new Guard();
			return guard.ready() == null && (check == null || check.stillValid(guard));
		}
	}

	// ---------- 地形：只用已知且看得见的信息 ----------

	/** 退一格：在邻格里挑离威胁更远的那一格，不必是直线后退。 */
	private static int stepBack(Hero hero, Level level, int threat) {
		int width = level.width(), x = hero.pos % width, y = hero.pos / width;
		int best = -1, gap = level.distance(hero.pos, threat);
		for (int i = 0; i < 4; i++) {
			int cell = neighbor(level, hero.pos, x, y, i);
			if (cell < 0 || !safe(hero, level, cell)) continue;
			int distance = level.distance(cell, threat);
			if (distance > gap) {
				best = cell;
				gap = distance;
			}
		}
		return best;
	}

	/** 安全撤退的一格：同样要求离所有可见敌人都更远，且落脚处不贴任何可见敌人。 */
	private static int stepBackSafe(Hero hero, Level level) {
		int width = level.width(), x = hero.pos % width, y = hero.pos / width;
		int best = -1, score = 0;
		for (int i = 0; i < 4; i++) {
			int cell = neighbor(level, hero.pos, x, y, i);
			if (cell < 0 || !safe(hero, level, cell) || threatened(hero, level, cell)) continue;
			int gap = gap(hero, level, cell);
			if (gap > gap(hero, level, hero.pos) && gap > score) {
				best = cell;
				score = gap;
			}
		}
		return best;
	}

	/**
	 * 退到门口/窄道的第一步：沿玩家已知、看得清、当下干净的安全路，走到下一个可卡位格。
	 * 每步只返回相邻一格；沿途每格重验可站人、不贴可见敌人、没有可见阻挡。
	 */
	private static int stepBackToChoke(Hero hero, Level level, int threat) {
		int target = chokeGoal(hero, level, threat);
		if (target < 0) return -1;
		int first = routeStep(level, hero.pos, target);
		if (first < 0 || first == hero.pos) return -1;
		if (level.getTransition(first) != null || !level.adjacent(hero.pos, first)) return -1;
		//每一步重验：不贴可见敌人、不是可见陷阱/物品堆/特殊地形，才点这一格。
		if (!safe(hero, level, first) || threatened(hero, level, first)) return -1;
		return first;
	}

	/** 已知安全路径尽头最近的门口/窄道格；只认走过或测绘过、此刻能站、不贴可见敌人的格子。 */
	private static int chokeGoal(Hero hero, Level level, int threat) {
		int best = -1, bestLen = Integer.MAX_VALUE;
		for (int cell = 0; cell < level.length(); cell++) {
			if (cell == hero.pos || !known(level, cell)) continue;
			if (!door(level, cell) && !corridor(level, cell)) continue;
			if (!safe(hero, level, cell) || threatened(hero, level, cell)) continue;
			if (!chokeStance(level, cell, threat)) continue;
			int len = pathLength(level, hero.pos, cell);
			if (len <= 0 || len > RETREAT || len >= bestLen) continue;
			best = cell;
			bestLen = len;
		}
		return best;
	}

	/**
	 * 已知、看得清、当前无人无可见陷阱的通行格；门、楼梯、特殊地形和物品堆都不当路点。
	 * 视野外只认走过/测绘过的地面，但看不见的陷阱与物品仍不猜，照样跳过。
	 */
	private static boolean pathCell(Level level, int cell) {
		if (!known(level, cell) || !level.passable[cell] || level.avoid[cell] || level.pit[cell]) return false;
		if (level.getTransition(cell) != null || door(level, cell) || special(level.map[cell])) return false;
		if (occupied(Dungeon.hero, level, cell) || visibleTrap(level, cell) || visibleHeap(level, cell)) return false;
		//视野外只允许已走过/测绘过的干净地面：看不到的角色与堆不据此断言，按不可经过处理。
		return level.heroFOV[cell] || level.visited[cell];
	}

	private static boolean visibleTrap(Level level, int cell) {
		if (!level.heroFOV[cell]) return false;
		Trap trap = level.traps.get(cell);
		return trap != null && trap.visible && trap.active;
	}

	private static boolean visibleHeap(Level level, int cell) {
		if (!level.heroFOV[cell]) return false;
		Heap heap = level.heaps.get(cell);
		return heap != null && !heap.hidden && !heap.isEmpty();
	}

	private static int pathLength(Level level, int from, int to) {
		int[] seen = path(level, from);
		return seen == null ? -1 : seen[to];
	}

	private static int routeStep(Level level, int from, int to) {
		int[] path = path(level, from);
		if (path == null || from == to) return -1;
		int cur = to;
		while (cur != from && path[cur] > 1) cur = pathParent(level, path, cur);
		if (path[cur] != 1) return -1;
		return level.adjacent(from, cur) ? cur : -1;
	}

	private static int pathParent(Level level, int[] dist, int cell) {
		int width = level.width(), x = cell % width, y = cell / width;
		for (int i = 0; i < 4; i++) {
			int next = neighbor(level, cell, x, y, i);
			if (next >= 0 && dist[next] == dist[cell] - 1) return next;
		}
		return cell;
	}

	/** 从 from 出发沿已知、看得清、干净的地面做逐格最短路；每经过一格都按当前可见状态过滤。 */
	private static int[] path(Level level, int from) {
		int length = level.length();
		int[] dist = new int[length];
		Arrays.fill(dist, -1);
		int[] queue = new int[length];
		int head = 0, tail = 0;
		queue[tail++] = from;
		dist[from] = 0;
		while (head < tail) {
			int cell = queue[head++];
			int width = level.width(), x = cell % width, y = cell / width;
			for (int i = 0; i < 4; i++) {
				int next = neighbor(level, cell, x, y, i);
				if (next < 0 || dist[next] >= 0 || !pathCell(level, next)) continue;
				dist[next] = dist[cell] + 1;
				queue[tail++] = next;
			}
		}
		return dist;
	}

	/**
	 * 可卡位：站在开着的门或窄道里，只有唯一一个可走进来的入口，且最近的可见敌人就在那一侧。
	 * 关着的门是挡住的，不算入口；门边另有可绕行的缺口时也不算卡住。
	 */
	private static boolean chokeStance(Level level, int cell, int threat) {
		if (threat < 0 || !(openDoor(level, cell) || corridor(level, cell))) return false;
		int openings = 0, enemySide = 0;
		int width = level.width(), x = cell % width, y = cell / width;
		for (int i = 0; i < 4; i++) {
			int next = neighbor(level, cell, x, y, i);
			if (next < 0 || !walkable(level, next)) continue;
			openings++;
			if (level.distance(next, threat) < level.distance(cell, threat)) enemySide++;
		}
		return openings == 1 && enemySide == 1;
	}

	/** 门：玩家已知道的门。关着的门挡人，所以只把开着的门当卡位入口。 */
	private static boolean door(Level level, int cell) {
		return known(level, cell) && level.map[cell] == Terrain.DOOR;
	}

	private static boolean openDoor(Level level, int cell) {
		if (!known(level, cell)) return false;
		int terrain = level.map[cell];
		return terrain == Terrain.OPEN_DOOR || (terrain == Terrain.DOOR && level.passable[cell]);
	}

	/** 最近的可见敌人位置；没有则 -1。 */
	private static int nearestThreat(Hero hero, Level level) {
		int best = -1, gap = Integer.MAX_VALUE;
		for (Mob candidate : level.mobs) {
			if (candidate.alignment != Char.Alignment.ENEMY || !PlayerView.visibleEnemy(hero, level, candidate)) continue;
			int distance = level.distance(hero.pos, candidate.pos);
			if (distance < gap) {
				gap = distance;
				best = candidate.pos;
			}
		}
		return best;
	}

	private static int neighbor(Level level, int cell, int x, int y, int direction) {
		switch (direction) {
			case 0: return x > 0 ? cell - 1 : -1;
			case 1: return x + 1 < level.width() ? cell + 1 : -1;
			case 2: return y > 0 ? cell - level.width() : -1;
			default: return y + 1 < level.height() ? cell + level.width() : -1;
		}
	}

	/** 到最近可见敌人的距离；看不见敌人时按 0 处理。 */
	private static int gap(Hero hero, Level level, int cell) {
		int best = 0;
		for (Mob mob : level.mobs) {
			if (mob.alignment != Char.Alignment.ENEMY || !PlayerView.visibleEnemy(hero, level, mob)) continue;
			int distance = level.distance(cell, mob.pos);
			if (best == 0 || distance < best) best = distance;
		}
		return best;
	}

	/** 只认可走过、看得见是干净的地面；隐形角色与视野外的堆都不参与判断。 */
	private static boolean safe(Hero hero, Level level, int cell) {
		if (cell < 0 || cell >= level.length()) return false;
		if (!known(level, cell) || !level.passable[cell] || level.avoid[cell]) return false;
		if (occupied(hero, level, cell)) return false;
		if (TravelTacticsPath.visibleHeap(level, cell) != null) return false;
		Trap trap = level.traps.get(cell);
		if (trap != null && trap.visible && trap.active) return false;
		return !special(level.map[cell]);
	}

	private static boolean known(Level level, int cell) {
		return level.visited[cell] || level.mapped[cell];
	}

	/** 只把玩家看得见的角色当成占位。 */
	private static boolean occupied(Hero hero, Level level, int cell) {
		Char ch = Actor.findChar(cell);
		return ch instanceof Mob && PlayerView.visibleEnemy(hero, level, (Mob) ch);
	}

	/** 点这些地格不是单纯走路，界面会另起流程。 */
	private static boolean special(int terrain) {
		return terrain == Terrain.ALCHEMY || terrain == Terrain.WELL
				|| terrain == Terrain.STATUE || terrain == Terrain.STATUE_SP
				|| terrain == Terrain.EXIT || terrain == Terrain.UNLOCKED_EXIT || terrain == Terrain.LOCKED_EXIT
				|| terrain == Terrain.ENTRANCE || terrain == Terrain.ENTRANCE_SP;
	}

	/** 可见敌人贴着这一格，就不算退路。 */
	private static boolean threatened(Hero hero, Level level, int cell) {
		for (Mob mob : level.mobs) {
			if (mob.alignment != Char.Alignment.ENEMY || !PlayerView.visibleEnemy(hero, level, mob)) continue;
			if (level.adjacent(cell, mob.pos)) return true;
		}
		return false;
	}

	/** 窄道：已知地面里只有一条通道，两个可通过方向正对。 */
	private static boolean corridor(Level level, int cell) {
		int width = level.width(), x = cell % width, y = cell / width;
		boolean left = x > 0 && walkable(level, cell - 1);
		boolean right = x + 1 < width && walkable(level, cell + 1);
		boolean up = y > 0 && walkable(level, cell - width);
		boolean down = y + 1 < level.height() && walkable(level, cell + width);
		return (left ^ right) && (up ^ down);
	}

	private static boolean walkable(Level level, int cell) {
		return known(level, cell) && level.passable[cell] && !level.avoid[cell];
	}

	private static Mob nearest(Hero hero, Level level, List<Mob> mobs) {
		Mob best = null;
		for (Mob mob : mobs) {
			if (best == null || level.distance(hero.pos, mob.pos) < level.distance(hero.pos, best.pos)) best = mob;
		}
		return best;
	}

	private static String at(Level level, int cell) {
		return cell % level.width() + "," + cell / level.width();
	}
}
