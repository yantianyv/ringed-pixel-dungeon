package com.shatteredpixel.shatteredpixeldungeon.api;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ai.PlayerView;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;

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
