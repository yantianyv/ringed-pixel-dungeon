package com.shatteredpixel.shatteredpixeldungeon.api;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.ai.PlayerView;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;

/**
 * 玩家级命令：只做玩家做得到的事，只读玩家看得到的信息。
 *
 * 正式包与调试包都注册，托管模式和外部代理共用同一套；越过游戏规则的命令在
 * {@code debug/DebugActions} 里，权限上限由构建性质决定。
 *
 * 每条命令都调用 UI 本来就会走的那个入口（{@code Hero.handle} / {@code Item.execute}
 * / {@code Item.cast} / {@code Hero.search} / {@code Hero.resting}），所以升温、词元、
 * 冷却、天赋这些副作用自然发生。
 */
public final class PlayerActions {

	private PlayerActions() {
	}

	public static void register() {
		Api.register(Access.PLAYER, "state", command -> {
			if (Dungeon.hero == null) return "no hero";
			return PlayerView.serialize();
		});

		Api.register(Access.PLAYER, "go", command -> {
			Hero hero = requireReady();
			int cell = cell(command.intArg(0), command.intArg(1));
			if (!hero.handle(cell)) {
				throw new IllegalStateException("cannot go to " + command.intArg(0) + ',' + command.intArg(1));
			}
			hero.next();
			return "go " + command.intArg(0) + ',' + command.intArg(1);
		});

		Api.register(Access.PLAYER, "wait", command -> {
			requireReady().spendAndNext(1f);
			return "wait";
		});

		Api.register(Access.PLAYER, "rest", command -> {
			//和点「休息」一样：一直等到被打断或回满血
			Hero hero = requireReady();
			hero.resting = true;
			hero.next();
			return "rest";
		});

		Api.register(Access.PLAYER, "search", command -> {
			Hero hero = requireReady();
			boolean found = hero.search(true);
			hero.next();
			return found ? "search found something" : "search nothing";
		});

		Api.register(Access.PLAYER, "use", command -> {
			Hero hero = requireReady();
			Item item = item(hero, command.intArg(0));
			if (item.usesTargeting) {
				throw new IllegalStateException("needs a target, use throw " + command.intArg(0) + " x y");
			}
			String name = item.name();
			item.execute(hero);
			return "use " + name;
		});

		Api.register(Access.PLAYER, "throw", command -> {
			Hero hero = requireReady();
			Item item = item(hero, command.intArg(0));
			int cell = cell(command.intArg(1), command.intArg(2));
			String name = item.name();
			item.cast(hero, cell);
			return "throw " + name;
		});

		Api.register(Access.PLAYER, "drop", command -> {
			Hero hero = requireReady();
			Item item = item(hero, command.intArg(0));
			String name = item.name();
			item.execute(hero, Item.AC_DROP);
			return "drop " + name;
		});

		//下面这些与 go 共用 Hero.handle 的分发，但先校验语义：
		//攻击不会变成拾取，拾取不会变成开箱，模型不用猜这一格会发生什么。
		Api.register(Access.PLAYER, "attack", command -> {
			Hero hero = requireReady();
			int cell = cell(command.intArg(0), command.intArg(1));
			Char ch = com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(cell);
			if (!(ch instanceof Mob) || ch.alignment != Char.Alignment.ENEMY) {
				throw new IllegalStateException("这格没有敌人");
			}
			if (!Dungeon.level.heroFOV[cell]) {
				throw new IllegalStateException("看不到这格，先走近");
			}
			hero.handle(cell);
			hero.next();
			return "attack " + ch.name();
		});

		Api.register(Access.PLAYER, "pickup", command -> {
			Hero hero = requireReady();
			int cell = command.size() >= 2 ? cell(command.intArg(0), command.intArg(1)) : hero.pos;
			Heap heap = Dungeon.level.heaps.get(cell);
			if (heap == null || heap.isEmpty()) {
				throw new IllegalStateException("这格没有可拾取的物品");
			}
			if (heap.type != Heap.Type.HEAP && heap.type != Heap.Type.FOR_SALE) {
				throw new IllegalStateException("这是容器，用 open 打开");
			}
			hero.handle(cell);
			hero.next();
			return "pickup " + heap.peek().name();
		});

		Api.register(Access.PLAYER, "open", command -> {
			Hero hero = requireReady();
			int cell = cell(command.intArg(0), command.intArg(1));
			Heap heap = Dungeon.level.heaps.get(cell);
			boolean container = heap != null && !heap.isEmpty()
					&& heap.type != Heap.Type.HEAP && heap.type != Heap.Type.FOR_SALE;
			int terrain = Dungeon.level.map[cell];
			boolean door = terrain == Terrain.LOCKED_DOOR || terrain == Terrain.HERO_LKD_DR
					|| terrain == Terrain.CRYSTAL_DOOR || terrain == Terrain.LOCKED_EXIT;
			if (!container && !door) {
				throw new IllegalStateException("这格没有可打开的容器或门");
			}
			hero.handle(cell);
			hero.next();
			return "open";
		});

		Api.register(Access.PLAYER, "descend", command -> transition(command, false));
		Api.register(Access.PLAYER, "ascend", command -> transition(command, true));
	}

	private static String transition(Command command, boolean up) {
		Hero hero = requireReady();
		int cell = command.size() >= 2 ? cell(command.intArg(0), command.intArg(1)) : hero.pos;
		LevelTransition transition = Dungeon.level.getTransition(cell);
		if (transition == null) {
			throw new IllegalStateException("这格不是楼梯");
		}
		LevelTransition.Type type = transition.type;
		boolean isUp = type == LevelTransition.Type.REGULAR_ENTRANCE
				|| type == LevelTransition.Type.BRANCH_ENTRANCE
				|| type == LevelTransition.Type.SURFACE;
								
		if (isUp != up) {
			throw new IllegalStateException(up ? "这是下楼楼梯，用 descend" : "这是上楼楼梯，用 ascend");
		}
		hero.handle(cell);
		hero.next();
		return up ? "ascend" : "descend";
	}

	private static Hero requireReady() {
		Hero hero = Dungeon.hero;
		if (hero == null) throw new IllegalStateException("no hero");
		if (!hero.ready) throw new IllegalStateException("hero busy");
		return hero;
	}

	private static Item item(Hero hero, int index) {
		Item item = PlayerView.itemAt(hero, index);
		if (item == null) throw new IllegalArgumentException("no item " + index);
		return item;
	}

	private static int cell(int x, int y) {
		Level level = Dungeon.level;
		if (level == null) throw new IllegalStateException("no level");
		int width = level.width();
		if (x < 0 || y < 0 || x >= width || y >= level.height()) {
			throw new IllegalArgumentException("out of map");
		}
		return y * width + x;
	}

}
