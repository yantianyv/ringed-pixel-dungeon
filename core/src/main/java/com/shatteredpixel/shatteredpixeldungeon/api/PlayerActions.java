package com.shatteredpixel.shatteredpixeldungeon.api;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ai.PlayerView;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;

/**
 * 玩家级命令：只做玩家做得到的事，只读玩家看得到的信息。
 *
 * 正式包与调试包都注册，托管模式和外部代理共用同一套；越过游戏规则的命令在
 * {@code debug/DebugActions} 里，权限上限由构建性质决定。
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
			int width = Dungeon.level.width();
			int x = command.intArg(0);
			int y = command.intArg(1);
			if (x < 0 || y < 0 || x >= width || y >= Dungeon.level.height()) {
				throw new IllegalArgumentException("out of map");
			}
			int cell = y * width + x;
			if (!hero.handle(cell)) {
				throw new IllegalStateException("cannot go to " + x + ',' + y);
			}
			hero.next();
			return "go " + x + ',' + y;
		});

		Api.register(Access.PLAYER, "wait", command -> {
			Hero hero = requireReady();
			hero.spendAndNext(1f);
			return "wait";
		});

		Api.register(Access.PLAYER, "use", command -> {
			Hero hero = requireReady();
			int index = command.intArg(0);
			Item item = PlayerView.itemAt(hero, index);
			if (item == null) throw new IllegalArgumentException("no item " + index);
			if (item.usesTargeting) throw new IllegalStateException("needs a target: " + item.name());
			String name = item.name();
			item.defaultAction();
			return "use " + name;
		});
	}

	private static Hero requireReady() {
		Hero hero = Dungeon.hero;
		if (hero == null) throw new IllegalStateException("no hero");
		if (!hero.ready) throw new IllegalStateException("hero busy");
		return hero;
	}

}
