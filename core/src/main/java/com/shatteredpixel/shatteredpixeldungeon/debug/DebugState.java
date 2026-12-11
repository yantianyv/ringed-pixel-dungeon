package com.shatteredpixel.shatteredpixeldungeon.debug;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hacked;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BigFatFish;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.PortableTerminal;

/**
 * 调试级世界快照：整层怪物、水下的鱼、终端温度，一律不过滤。
 *
 * 玩家可见的那份视图（视野、已探索、已鉴定）是另一套序列化，不在这里加开关。
 */
public final class DebugState {

	private DebugState() {
	}

	public static String serialize() {
		StringBuilder root = new StringBuilder("{");
		Hero hero = Dungeon.hero;
		root.append("\"depth\":").append(Dungeon.depth)
				.append(",\"branch\":").append(Dungeon.branch)
				.append(",\"level\":").append(quote(Dungeon.level == null ? "none" : Dungeon.level.getClass().getSimpleName()));
		if (hero != null) {
			root.append(",\"class\":").append(quote(hero.heroClass.name()))
					.append(",\"subclass\":").append(quote(hero.subClass.name()))
					.append(",\"pos\":").append(hero.pos)
					.append(",\"hp\":").append(hero.HP)
					.append(",\"ht\":").append(hero.HT)
					.append(",\"str\":").append(hero.STR)
					.append(",\"install\":").append(hero.pointsInTalent(Talent.SKILL_INSTALL))
					.append(",\"gold\":").append(Dungeon.gold);
			PortableTerminal terminal = hero.belongings.getItem(PortableTerminal.class);
			if (terminal != null) {
				root.append(",\"tokens\":").append(terminal.tokens())
						.append(",\"respawnCd\":").append(terminal.fishRespawnCd());
				try {
					java.lang.reflect.Field heat = terminal.getClass().getDeclaredField("temperature");
					heat.setAccessible(true);
					root.append(",\"heat\":").append(heat.get(terminal));
				} catch (Exception ignored) {
				}
			}
		}
		BigFatFish fish = BigFatFish.findFish();
		if (fish != null) {
			root.append(",\"fish\":{")
					.append("\"id\":").append(fish.id())
					.append(",\"pos\":").append(fish.pos)
					.append(",\"hp\":").append(fish.HP)
					.append(",\"ht\":").append(fish.HT)
					.append(",\"buffs\":[");
			boolean firstBuff = true;
			for (Buff buff : fish.buffs()) {
				if (!firstBuff) root.append(',');
				root.append(quote(buff.getClass().getSimpleName()));
				firstBuff = false;
			}
			root.append("]}");
		}

		root.append(",\"mobs\":[");
		boolean first = true;
		if (Dungeon.level != null) {
			for (Mob mob : Dungeon.level.mobs) {
				if (!first) root.append(',');
				root.append("{\"id\":").append(mob.id())
						.append(",\"class\":").append(quote(mob.getClass().getSimpleName()))
						.append(",\"pos\":").append(mob.pos)
						.append(",\"hp\":").append(mob.HP)
						.append(",\"ht\":").append(mob.HT);
				Hacked hacked = mob.buff(Hacked.class);
				if (hacked != null) root.append(",\"layers\":").append(hacked.layers);
				root.append('}');
				first = false;
			}
		}
		root.append("]}");
		return root.toString();
	}

	private static String quote(String value) {
		return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
	}

}
