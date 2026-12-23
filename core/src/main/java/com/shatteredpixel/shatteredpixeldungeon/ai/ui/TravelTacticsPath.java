package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.ai.PlayerView;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;

import java.util.Arrays;
import java.util.List;

/**
 * 行走用的地图知识：只用走过或测绘过的格子、玩家看得见的敌人/陷阱/地面物品，以及玩家认得的楼梯。
 *
 * 与 {@link Exploration} 分开：那边找探索边缘，这里找路和判断沿途是否安全。
 * 不读未探索地形、暗门、隐藏陷阱、未见物品和敌人的行动队列。
 */
final class TravelTacticsPath {
	private TravelTacticsPath() {}

	/** 路径；size == 0 表示没有路，cells 从第一步排到目标格。 */
	static final class Route {
		final int[] cells;
		final int size;

		Route(int[] cells, int size) {
			this.cells = cells;
			this.size = size;
		}

		int step() { return size == 0 ? -1 : cells[0]; }
	}

	private static final Route NONE = new Route(new int[0], 0);

	/** 用栅格距离做最短路；只走已知、可站人、无可见角色、不是深渊的格子。 */
	static Route route(Level level, int from, int to) {
		if (level == null || from < 0 || to < 0 || from >= level.length() || to >= level.length()) return NONE;
		if (from == to) return new Route(new int[0], 0);
		int length = level.length();
		int[] dist = new int[length];
		Arrays.fill(dist, -1);
		int[] queue = new int[length];
		int head = 0, tail = 0;
		queue[tail++] = from;
		dist[from] = 0;
		while (head < tail) {
			int cell = queue[head++];
			if (cell == to) break;
			int width = level.width(), x = cell % width, y = cell / width;
			for (int i = 0; i < 4; i++) {
				int next = neighbor(level, cell, x, y, i);
				if (next < 0 || dist[next] >= 0) continue;
				if (!step(level, next, next == to)) continue;
				dist[next] = dist[cell] + 1;
				queue[tail++] = next;
			}
		}
		if (dist[to] < 0) return NONE;
		int[] cells = new int[dist[to]];
		int cur = to;
		for (int i = dist[to] - 1; i >= 0; i--) {
			cells[i] = cur;
			cur = parent(level, dist, cur);
		}
		return new Route(cells, cells.length);
	}

	private static int parent(Level level, int[] dist, int cell) {
		int width = level.width(), x = cell % width, y = cell / width;
		for (int i = 0; i < 4; i++) {
			int next = neighbor(level, cell, x, y, i);
			if (next >= 0 && dist[next] == dist[cell] - 1) return next;
		}
		return cell;
	}

	/**
	 * 能否把这一格当作路点：已知、有人能站、没有可见角色、不是深渊、不踩可见陷阱。
	 * 点一下格会触发的东西（物品堆、暗门/门、炼金台）只允许作为目标本身。
	 */
	static boolean step(Level level, int cell, boolean goal) {
		if (cell < 0 || cell >= level.length()) return false;
		if (!knownSafe(level, cell)) return false;
		if (occupied(level, cell)) return false;
		if (visibleTrap(level, cell)) return false;
		if (!goal) {
			int terrain = level.map[cell];
			if (terrain == Terrain.DOOR || terrain == Terrain.ALCHEMY || terrain == Terrain.WELL
					|| terrain == Terrain.LOCKED_DOOR || terrain == Terrain.CRYSTAL_DOOR) return false;
			if (heapAt(level, cell) != null && pickup(level, cell) == null) return false;
		}
		return true;
	}

	static boolean known(Level level, int cell) {
		return level.visited[cell] || level.mapped[cell];
	}

	/** 已知且能站人的格子：可通行、不是强行绕避的格、不是深渊。 */
	static boolean knownSafe(Level level, int cell) {
		return cell >= 0 && cell < level.length() && known(level, cell)
				&& level.passable[cell] && !level.avoid[cell] && !level.pit[cell];
	}

	static int neighbor(Level level, int cell, int x, int y, int direction) {
		switch (direction) {
			case 0: return x > 0 ? cell - 1 : -1;
			case 1: return x + 1 < level.width() ? cell + 1 : -1;
			case 2: return y > 0 ? cell - level.width() : -1;
			default: return y + 1 < level.height() ? cell + level.width() : -1;
		}
	}

	static Heap visibleHeap(Level level, int cell) {
		if (cell < 0 || cell >= level.length() || !level.heroFOV[cell] || !known(level, cell)) return null;
		Heap heap = level.heaps.get(cell);
		return heap == null || heap.isEmpty() || heap.hidden ? null : heap;
	}

	static Heap heapAt(Level level, int cell) {
		return visibleHeap(level, cell);
	}

	/** 玩家可见的关着的普通箱子（仅限当前视野、已见过、未隐藏）。 */
	static boolean plainChest(Level level, int cell, Heap heap) {
		return heap != null && heap.type == Heap.Type.CHEST && heap.seen && level.heroFOV[cell];
	}

	/**
	 * 这一格有没有玩家看得见的陷阱：只认视野内且已显现的陷阱（visible），
	 * 不摸隐藏格，也不从地形反推未走查的陷阱。
	 */
	static boolean visibleTrap(Level level, int cell) {
		if (!level.heroFOV[cell]) return false;
		Trap trap = level.traps.get(cell);
		return trap != null && trap.visible;
	}

	/** 看得见的敌对角色。 */
	static void enemies(Hero hero, Level level, List<Mob> out) {
		out.clear();
		for (Mob mob : level.mobs) {
			if (mob.alignment != Char.Alignment.ENEMY || !PlayerView.visibleEnemy(hero, level, mob)) continue;
			out.add(mob);
		}
	}

	/**
	 * 这一格被谁挡着：玩家看得见的角色或玩家知道的东西（陌生人、NPC、未见的敌人）。
	 * 只认视野内的角色与玩家已认识的对象，不读隐藏怪物。
	 */
	static boolean occupied(Level level, int cell) {
		if (!level.heroFOV[cell]) return false;
		Char ch = Actor.findChar(cell);
		return ch instanceof Mob && PlayerView.visibleEnemy(Dungeon.hero, level, (Mob) ch);
	}

	static boolean guarded(Level level, int cell, List<Mob> enemies) {
		for (Mob mob : enemies) if (level.adjacent(cell, mob.pos)) return true;
		return false;
	}

	/** 这一格是否值得顺路拿：裸金币/钥匙，或玩家已知的食物与投掷武器（只认当前视野内的物品堆）。 */
	static Item pickup(Level level, int cell) {
		if (level == null || cell < 0 || cell >= level.length() || !level.heroFOV[cell]) return null;
		Heap heap = visibleHeap(level, cell);
		if (heap == null) return null;
		if (heap.type != Heap.Type.HEAP) return null;
		Item item = heap.peek();
		if (item == null) return null;
		return wanted(item) ? item : null;
	}

	/** 低风险拾取：金币、钥匙、玩家认得的食物、投具。 */
	static boolean wanted(Item item) {
		if (item instanceof Gold || item instanceof Key) return true;
		if (item instanceof MissileWeapon) return true;
		if (item instanceof Food) return item.isIdentified();
		return false;
	}

	/**
	 * 顺路低风险拾取：只拿英雄脚下一格，绝不偏航、不额外点格；
	 * 不贴敌、无可见陷阱、物品属于低风险类别。
	 */
	static boolean underway(Hero hero, Level level, List<Mob> enemies) {
		if (hero == null || level == null) return false;
		if (occupied(level, hero.pos) || visibleTrap(level, hero.pos)) return false;
		if (guarded(level, hero.pos, enemies)) return false;
		return pickup(level, hero.pos) != null;
	}

	/** 当前是否处在「点一下格或工具栏就算一步」的地牢界面。 */
	static boolean usable(Hero hero, Level level) {
		return hero != null && level != null && Dungeon.hero == hero && Dungeon.level == level
				&& hero.isAlive() && hero.ready
				&& GameScene.targeting() == null && !GameScene.interfaceBlockingHero();
	}

	static Button waitButton() {
		Button wait = Toolbar.waitButton();
		return wait == null || !wait.visible || !wait.active ? null : wait;
	}

	/** 远处是否有人正对着英雄：用来判断原地等待会不会白挨打。 */
	static boolean aimed(Level level, int from, List<Mob> enemies) {
		for (Mob mob : enemies) {
			Ballistica ray = new Ballistica(mob.pos, from, Ballistica.STOP_TARGET);
			if (ray.collisionPos != null && ray.collisionPos == from) return true;
		}
		return false;
	}

	static float turn() {
		return Statistics.duration + Actor.now();
	}
}
