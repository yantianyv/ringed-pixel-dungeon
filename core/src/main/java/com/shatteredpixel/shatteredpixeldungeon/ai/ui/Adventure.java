package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.ai.PlayerView;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** 已探索地形沿用游戏的楼层记录。视野外只保留最后看见的物品，不跟踪其现状。 */
public final class Adventure {
	private final Map<Integer, String> remembered = new LinkedHashMap<>();
	private Level floor;

	public String observe(boolean modal, UiFrame frame) {
		Hero hero = Dungeon.hero;
		InventoryBrief.prepend(frame, hero);
		Level level = Dungeon.level;
		if (floor != level) {
			remembered.clear();
			floor = level;
		}
		int width = level.width();
		int x = hero.pos % width, y = hero.pos / width;
		StringBuilder out = new StringBuilder(384);
		if (!modal) appendMap(out, frame, hero, level, width);
		out.append(Dungeon.depth).append("层 HP ").append(hero.HP).append('/').append(hero.HT)
				.append(" 金币").append(Dungeon.gold).append(" 位置").append(x).append(',').append(y)
				.append(' ').append(PlayerView.buffs(hero));
		for (Mob mob : level.mobs) {
			if (!PlayerView.visibleEnemy(hero, level, mob)) continue;
			frame.bind(mob);
			out.append('\n').append(mob.name()).append(' ').append(mob.pos % width).append(',').append(mob.pos / width);
			if (mob.alignment == Char.Alignment.ALLY) out.append(" 友方");
			if (level.adjacent(hero.pos, mob.pos)) out.append(" 邻接");
			if (mob.alignment == Char.Alignment.ENEMY) {
				int distance = level.distance(hero.pos, mob.pos);
				out.append(" 敌对 距离").append(distance).append("格");
				if (distance > 1) out.append(' ').append(CombatBrief.lineOfFire(hero, level, mob));
			}
			if (mob.HP < mob.HT && mob.HT > 0 && mob.isActive()) {
				out.append(" 血条约").append(Math.round(10f * mob.HP / mob.HT) * 10).append('%');
			}
		}
		return out.toString();
	}

	private void appendMap(StringBuilder out, UiFrame frame, Hero hero, Level level, int width) {
		out.append("探索要求 ").append(Exploration.status(level));
		out.append("\n出口 ").append(PlayerView.exits(level, width));
		out.append("\n可达探索边缘 ").append(Exploration.frontier(level));
		out.append("\n地图图例 @你 E角色 !物品或中立 +门 #墙 .地 ^陷阱 _深渊 ~水 \"草 >下 <上 ?测绘 空白未知");
		for (Heap heap : level.heaps.valueList()) {
			if (!level.heroFOV[heap.pos] || (heap.hidden || heap.isEmpty())) continue;
			frame.bind(heap);
			remembered.put(heap.pos, heap.title());
		}
		out.append('\n').append(FloorMap.describe(hero, level, remembered));
		String heaps = PlayerView.visibleHeaps(level, width);
		if (!"无".equals(heaps)) out.append("\n地面 ").append(heaps);
		Iterator<Integer> positions = remembered.keySet().iterator();
		while (positions.hasNext()) if (level.heroFOV[positions.next()]) positions.remove();
		while (remembered.size() > 24) remembered.remove(remembered.keySet().iterator().next());
		int shown = 0;
		for (Map.Entry<Integer, String> entry : remembered.entrySet()) {
			int cell = entry.getKey();
			if (level.heroFOV[cell]) continue;
			if (shown++ == 0) out.append("\n曾见");
			out.append(' ').append(entry.getValue()).append('(').append(cell % width).append(',').append(cell / width).append(')');
			if (shown == 12) break;
		}
		out.append('\n');
	}
}
