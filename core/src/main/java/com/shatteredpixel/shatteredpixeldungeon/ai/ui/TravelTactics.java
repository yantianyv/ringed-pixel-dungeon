package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.ai.PlayerView;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 行走类短期战术：安全连续探索、方向探索、指点前往（拾取/开门/已知楼梯）与顺路低风险拾取。
 *
 * 每步只点相邻一格（绝不让引擎续走），点前逐格复核可通行、无遮挡、无可见陷阱。
 * 连续探索按已知可通行区域逐格推进；到达岔路，或新发现可见敌人/物品/NPC/门/房间/楼梯/陷阱
 * 都会立即交回决策。不自动开箱、不自动上下楼（楼梯走到旁边即交回）。
 */
final class TravelTactics {
	private TravelTactics() {}

	private static final int EXPLORE = 40; //连续探索：最多点出多少步，到点交回重新判断
	private static final int TRAVEL = 4;   //前往指定格：几步内到不了就交回，由模型重新看路

	static void offer(UiFrame frame) {
		Hero hero = Dungeon.hero;
		Level level = Dungeon.level;
		if (hero == null || level == null || !hero.ready || !hero.isAlive()) return;
		if (GameScene.targeting() != null || GameScene.interfaceBlockingHero()) return;

		List<Mob> enemies = new ArrayList<>();
		TravelTacticsPath.enemies(hero, level, enemies);

		if (enemies.isEmpty()) {
			//只有周围没敌人时才提供行走：有可见敌人就交给战斗战术。
			List<Integer> goals = goals(hero, level, enemies);
			if (hasFrontier(hero, level, enemies)) {
				frame.bind(hero);
				frame.button("连续探索", () -> Tactics.start("探索", EXPLORE, walk(hero, level)));
			}
			for (int dir = 0; dir < 4; dir++) {
				if (stepIn(hero, level, dir, enemies) < 0) continue;
				int d = dir;
				frame.bind(hero);
				frame.button("向" + dirName(d) + "走一格",
						() -> Tactics.start("向" + dirName(d), 1, look(hero, level, d)));
			}
			// 脚下有低风险物品：先原地拾取（不再被拒绝），同时把目标按钮让位给别处。
			int shown = 0;
			for (int cell : travelGoals(hero, level, goals)) {
				if (shown++ >= 4) break;
				int target = cell;
				String reason = why(level, target);
				frame.bind(TravelTacticsPath.visibleHeap(level, target));
				frame.button("前往" + reason + " " + at(level, target),
						() -> show(hero, level, target, reason));
			}
			TravelTacticsWait.offer(frame);
			return;
		}

		//有敌人但还没贴身：只提供「等它靠近」这类原地等待，不走动。
		TravelTacticsWait.offer(frame);
	}

	// ---------- 目标 ----------

	private static boolean hasFrontier(Hero hero, Level level, List<Mob> enemies) {
		Exploration.Result edges = Exploration.scan(level);
		for (int cell : edges.cells) {
			TravelTacticsPath.Route route = TravelTacticsPath.route(level, hero.pos, cell);
			if (route.size > 0 && !blocked(level, route, enemies)) return true;
		}
		return false;
	}

	/** 可达、没被敌人贴身、值得到的地面目标：看得见的物品堆、关着的门、已知的楼梯。 */
	private static List<Integer> goals(Hero hero, Level level, List<Mob> enemies) {
		List<Integer> out = new ArrayList<>();
		for (Heap heap : level.heaps.valueList()) {
			if (heap == null || heap.isEmpty() || heap.hidden) continue;
			int cell = heap.pos;
			if (cell < 0 || cell >= level.length() || !level.heroFOV[cell] || !heap.seen) continue;
			boolean plain = TravelTacticsPath.plainChest(level, cell, heap);
			boolean pickup = TravelTacticsPath.visibleHeap(level, cell) != null && heap.type == Heap.Type.HEAP;
			if (!plain && !pickup && !(heap.type == Heap.Type.CHEST && heap.pos == hero.pos)) continue;
			if (!plain && !TravelTacticsPath.knownSafe(level, cell)) continue;
			if (TravelTacticsPath.guarded(level, cell, enemies)) continue;
			if (TravelTacticsPath.occupied(level, cell)) continue;
			if (!plain && TravelTacticsPath.visibleTrap(level, cell)) continue;
			if (!out.contains(cell)) out.add(cell);
		}
		for (int cell : knownDoors(level)) {
			if (cell == hero.pos || out.contains(cell)) continue;
			if (level.map[cell] != Terrain.DOOR) continue; //开了的门只是通道，不主动去关
			if (TravelTacticsPath.guarded(level, cell, enemies)) continue;
			if (TravelTacticsPath.occupied(level, cell)) continue;
			out.add(cell);
		}
		for (int cell : stairs(level)) {
			if (cell == hero.pos || out.contains(cell)) continue;
			if (level.distance(hero.pos, cell) <= 1) continue; // 贴在楼梯旁不再重复列出
			if (TravelTacticsPath.guarded(level, cell, enemies)) continue;
			if (TravelTacticsPath.occupied(level, cell)) continue;
			out.add(cell);
		}
		return out;
	}

	/** 已知的关着的门。 */
	private static List<Integer> knownDoors(Level level) {
		List<Integer> out = new ArrayList<>();
		for (int i = 0; i < level.length(); i++) {
			if (TravelTacticsPath.known(level, i) && level.map[i] == Terrain.DOOR) out.add(i);
		}
		return out;
	}

	/** 已知的楼梯：只认走过的格，上楼优先列出（是否上下楼由模型决定）。 */
	private static List<Integer> stairs(Level level) {
		List<Integer> up = new ArrayList<>(), down = new ArrayList<>();
		if (level.transitions != null) {
			for (LevelTransition t : level.transitions) {
				int cell = t.cell();
				if (!level.visited[cell]) continue;
				if (t.type == LevelTransition.Type.REGULAR_ENTRANCE
						|| t.type == LevelTransition.Type.BRANCH_ENTRANCE) up.add(cell);
				else if (t.type == LevelTransition.Type.REGULAR_EXIT
						|| t.type == LevelTransition.Type.BRANCH_EXIT) down.add(cell);
			}
		}
		if (up.isEmpty() && down.isEmpty()) {
			for (int i = 0; i < level.length(); i++) {
				if (!level.visited[i]) continue;
				int terrain = level.map[i];
				if (terrain == Terrain.ENTRANCE || terrain == Terrain.ENTRANCE_SP) up.add(i);
				else if (terrain == Terrain.EXIT || terrain == Terrain.UNLOCKED_EXIT) down.add(i);
			}
		}
		List<Integer> out = new ArrayList<>(up);
		for (int cell : down) if (!out.contains(cell)) out.add(cell);
		return out;
	}

	/** 点「前往」时再核对一次目标身份：是普通可见箱子才带开箱契约，否则只走到格。 */
	private static void show(Hero hero, Level level, int target, String reason) {
		if (!TravelTacticsPath.usable(hero, level)) return;
		String kind = reason;
		if (!stillThere(hero, level, target, reason)) return;
		if (target == hero.pos && !isStair(level, target)) {
			GameScene.handleCell(target);
			return;
		}
		Tactics.start("前往" + kind, TRAVEL, goTo(hero, level, target, kind));
	}

	/** 可行目标：脚下低风险拾取前置，其余目标最多四个。 */
	private static List<Integer> travelGoals(Hero hero, Level level, List<Integer> goals) {
		List<Integer> out = new ArrayList<>();
		if (TravelTacticsPath.underway(hero, level, new ArrayList<>())) out.add(hero.pos);
		for (int cell : goals) {
			if (cell == hero.pos || out.contains(cell)) continue;
			out.add(cell);
		}
		return out;
	}

	/** 目标格是什么：拾取、开箱、开门、上楼还是下楼。只看玩家可见的堆。 */
	private static String why(Level level, int cell) {
		Heap heap = TravelTacticsPath.visibleHeap(level, cell);
		if (heap != null && heap.type == Heap.Type.HEAP) return "拾取";
		if (heap != null && TravelTacticsPath.plainChest(level, cell, heap)) return "开箱";
		int terrain = level.map[cell];
		if (terrain == Terrain.DOOR || terrain == Terrain.OPEN_DOOR) return "开门";
		if (terrain == Terrain.ENTRANCE || terrain == Terrain.ENTRANCE_SP) return "上楼";
		return "下楼";
	}

	// ---------- 战术 ----------

	/** 连续探索：每步只点相邻一格；岔路、新发现或探明时交回。 */
	private static Tactics.Step walk(Hero hero, Level level) {
		return new Tactics.Step() {
			private int lastFrom = -1;
			private int stuck = 0;
			private Set<String> seen = snapshot(hero, level);

			@Override public String run(int done) {
				if (!TravelTacticsPath.usable(hero, level)) return "当前不可行动";
				if (hero.pos == lastFrom) {
					if (++stuck >= 2) return "上一步移动没有生效";
				} else {
					stuck = 0;
					if (done > 0 && isBranch(hero, level)) return "这里是岔路，改由决策";
				}
				Set<String> now = snapshot(hero, level);
				String found = discover(seen, now);
				if (found != null) return found;
				List<Mob> enemies = new ArrayList<>();
				TravelTacticsPath.enemies(hero, level, enemies);
				if (!enemies.isEmpty()) return "视野里出现了敌人，改由战斗处理";
				if (TravelTacticsPath.underway(hero, level, enemies) && !isStair(level, hero.pos)) {
					GameScene.handleCell(hero.pos);
					return null;
				}
				int target = next(hero, level, enemies);
				if (target < 0) return "当前区域已探明，可以另选方向或下楼";
				lastFrom = hero.pos;
				String stop = click(hero, level, target);
				if (stop != null) return stop;
				seen = now;
				return null;
			}
		};
	}

	/** 朝一个方向走恰好一格（点相邻格本身，不由引擎续走）。 */
	private static Tactics.Step look(Hero hero, Level level, int dir) {
		return new Tactics.Step() {
			private int lastFrom = -1;

			@Override public String run(int done) {
				if (!TravelTacticsPath.usable(hero, level)) return "当前不可行动";
				if (hero.pos == lastFrom) return "上一步移动没有生效";
				List<Mob> enemies = new ArrayList<>();
				TravelTacticsPath.enemies(hero, level, enemies);
				if (!enemies.isEmpty()) return "视野里出现了敌人，改由战斗处理";
				int at = stepIn(hero, level, dir, enemies);
				if (at < 0) return "那个方向走不了";
				lastFrom = hero.pos;
				return click(hero, level, at);
			}
		};
	}

	/**
	 * 前往指定格：最多走几步，到了、没路或目标已经变了就交回；每步只点相邻一格。
	 * reason 是点按钮时的目标身份，到达时用它复核（只有显式点「开箱」才开普通可见箱子）。
	 */
	private static Tactics.Step goTo(Hero hero, Level level, int cell, String reason) {
		return new Tactics.Step() {
			private int lastFrom = -1;
			private final Heap original = TravelTacticsPath.visibleHeap(level, cell);
			@Override public String run(int done) {
				if (!TravelTacticsPath.usable(hero, level)) return "当前不可行动";
				if (original != TravelTacticsPath.visibleHeap(level, cell)) return "目标变化";
				List<Mob> enemies = new ArrayList<>();
				TravelTacticsPath.enemies(hero, level, enemies);
				if (!enemies.isEmpty()) return "发现敌人";
				if (hero.pos == cell) return "已到达";
				if (hero.pos == lastFrom) return "上一步移动没有生效";
				if (!stillThere(hero, level, cell, reason)) return "目标已变化，重新判断";
				//楼梯只走到旁边（相邻格），下一步交回决策，不自动上楼/下楼。
				if (isStair(level, cell) && level.distance(hero.pos, cell) <= 1) {
					return "已走到楼梯旁，上下楼由决策决定";
				}
				TravelTacticsPath.Route route = TravelTacticsPath.route(level, hero.pos, cell);
				if (route.size == 0) return "没有走得到那里的路";
				if (blocked(level, route, enemies)) return "路上有敌人守着";
				int step = route.step();
				if (isStair(level, step)) {
					//下一步就是楼梯：停在它前一格，不踩上去
					return route.size == 1 ? "已走到楼梯旁，上下楼由决策决定" : "楼梯就在前方，留给决策";
				}
				lastFrom = hero.pos;
				return click(hero, level, step);
			}
		};
	}

	/** 到达后要做的事还在不在：按点按钮时的身份复核（可见堆、普通箱子、门、楼梯）。 */
	private static boolean stillThere(Hero hero, Level level, int cell, String reason) {
		if (cell < 0 || cell >= level.length()) return false;
		if ("开箱".equals(reason)) {
			Heap chest = TravelTacticsPath.visibleHeap(level, cell);
			if (!TravelTacticsPath.plainChest(level, cell, chest)) return false;
			if (cell == hero.pos) return !TravelTacticsPath.occupied(level, cell);
			return TravelTacticsPath.knownSafe(level, cell) && !TravelTacticsPath.occupied(level, cell);
		}
		if ("拾取".equals(reason)) {
			if (cell == hero.pos) return "拾取".equals(why(level, cell));
			if (!TravelTacticsPath.known(level, cell)) return false;
			return TravelTacticsPath.visibleHeap(level, cell) != null;
		}
		if (!TravelTacticsPath.known(level, cell)) return false;
		int terrain = level.map[cell];
		if ("开门".equals(reason)) return terrain == Terrain.DOOR;
		if (terrain == Terrain.DOOR) return true;
		return isStair(level, cell);
	}

	/** 点出去之前的最后一次核对：这一格现在还能当一步走。 */
	private static String click(Hero hero, Level level, int target) {
		if (target < 0 || target >= level.length()) return "没有可走的格子";
		if (hero.pos == target) return "已经在这一格";
		if (level.distance(hero.pos, target) > 1) return "只点相邻一格";
		if (!TravelTacticsPath.knownSafe(level, target)) return "下一格已经不可走";
		if (TravelTacticsPath.occupied(level, target)) return "下一格已经有人";
		if (TravelTacticsPath.visibleTrap(level, target)) return "下一格有看得见的陷阱";
		if (level.map[target] == Terrain.ALCHEMY || level.map[target] == Terrain.WELL) return "下一格会另起交互";
		if (level.getTransition(target) != null) return "下一格是楼梯，交给决策";
		GameScene.handleCell(target);
		return null;
	}

	/** 朝 direction 相邻的那一格能不能当步走；能走返回该格，否则 -1。 */
	private static int stepIn(Hero hero, Level level, int direction, List<Mob> enemies) {
		int cell = TravelTacticsPath.neighbor(level, hero.pos, hero.pos % level.width(), hero.pos / level.width(), direction);
		if (cell < 0 || level.distance(hero.pos, cell) > 1) return -1;
		if (!TravelTacticsPath.step(level, cell, false)) return -1;
		if (TravelTacticsPath.guarded(level, cell, enemies)) return -1;
		if (level.getTransition(cell) != null) return -1;
		if (TravelTacticsPath.pickup(level, cell) != null) return -1;
		return cell;
	}

	/** 挑下一步要点的格：最近的探索边缘或顺路低风险物品；没有就返回 -1。 */
	private static int next(Hero hero, Level level, List<Mob> enemies) {
		int from = hero.pos;
		int best = -1, price = Integer.MAX_VALUE;
		Exploration.Result edges = Exploration.scan(level);
		for (int cell : edges.cells) {
			TravelTacticsPath.Route route = TravelTacticsPath.route(level, from, cell);
			if (route.size == 0 || route.size >= price) continue;
			if (blocked(level, route, enemies)) continue;
			price = route.size;
			best = cell;
		}
		if (best < 0) return -1;
		TravelTacticsPath.Route route = TravelTacticsPath.route(level, from, best);
		if (TravelTacticsPath.visibleHeap(level, route.step()) != null
				&& TravelTacticsPath.pickup(level, route.step()) == null) return -1;
		return route.step();
	}

	/** 这条路会不会踩进可见敌人的邻格；会就换。 */
	private static boolean blocked(Level level, TravelTacticsPath.Route route, List<Mob> enemies) {
		for (int i = 0; i < route.size; i++) {
			if (TravelTacticsPath.guarded(level, route.cells[i], enemies)) return true;
		}
		return false;
	}

	// ---------- 岔路 / 新发现 ----------

	/**
	 * 这一格是不是岔路：看得见的可走邻格里有 >= 2 个不在 FOV 内 / 或已知方向分叉。
	 * 走廊岔路就停：避免在没看过的路口自行选边。
	 */
	private static boolean isBranch(Hero hero, Level level) {
		int exits = 0;
		for (int d = 0; d < 4; d++) {
			int cell = TravelTacticsPath.neighbor(level, hero.pos, hero.pos % level.width(), hero.pos / level.width(), d);
			if (cell < 0) continue;
			if (TravelTacticsPath.step(level, cell, false)) exits++;
		}
		return exits >= 3 && !insideRoom(level, hero.pos);
	}

	private static boolean insideRoom(Level level, int cell) {
		int w = level.width();
		for (int dx : new int[]{-1, 1}) for (int dy : new int[]{-w, w}) {
			if (TravelTacticsPath.knownSafe(level, cell + dx) && TravelTacticsPath.knownSafe(level, cell + dy)
					&& TravelTacticsPath.knownSafe(level, cell + dx + dy)) return true;
		}
		return false;
	}

	/**
	 * 当前局面的可见快照：看得见的物品堆、NPC、门、楼梯、陷阱、已揭示内部的房间。
	 * 连续探索每步对比一次，新增任何一样就交回决策。
	 */
	private static Set<String> snapshot(Hero hero, Level level) {
		Set<String> out = new HashSet<>();
		for (Heap heap : level.heaps.valueList()) {
			if (heap == null || heap.isEmpty() || heap.hidden || !level.heroFOV[heap.pos]) continue;
			out.add("h" + heap.pos);
		}
		for (Mob mob : level.mobs) {
			if (mob instanceof NPC && PlayerView.visibleEnemy(hero, level, mob)) out.add("n" + mob.pos);
		}
		for (int i = 0; i < level.length(); i++) {
			if (!TravelTacticsPath.known(level, i)) continue;
			int t = level.map[i];
			if (t == Terrain.DOOR || t == Terrain.LOCKED_DOOR || t == Terrain.CRYSTAL_DOOR) out.add("d" + i);
		}
		for (int cell : stairs(level)) out.add("s" + cell);
		for (Trap trap : level.traps.values()) {
			if (trap != null && trap.visible && level.heroFOV[trap.pos]) out.add("t" + trap.pos);
		}
		if (insideRoom(level, hero.pos)) out.add("r");
		return out;
	}

	private static String discover(Set<String> before, Set<String> now) {
		for (String key : now) {
			if (before.contains(key)) continue;
			switch (key.charAt(0)) {
				case 'h': return "发现新物品，改由决策";
				case 'n': return "发现 NPC，改由决策";
				case 'd': return "发现门，改由决策";
				case 's': return "发现楼梯，改由决策";
				case 't': return "发现陷阱，改由决策";
				case 'r': return "发现房间，改由决策";
				default: break;
			}
		}
		return null;
	}

	private static boolean isStair(Level level, int cell) {
		return level.getTransition(cell) != null
				|| level.map[cell] == Terrain.ENTRANCE || level.map[cell] == Terrain.ENTRANCE_SP
				|| level.map[cell] == Terrain.EXIT || level.map[cell] == Terrain.UNLOCKED_EXIT;
	}

	private static String dirName(int direction) {
		switch (direction) {
			case 0: return "左";
			case 1: return "右";
			case 2: return "上";
			default: return "下";
		}
	}

	private static String at(Level level, int cell) {
		return cell % level.width() + "," + cell / level.width();
	}
}
