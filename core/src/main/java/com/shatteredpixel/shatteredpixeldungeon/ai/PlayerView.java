package com.shatteredpixel.shatteredpixeldungeon.ai;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.badlogic.gdx.utils.IntMap;

/**
 * 玩家可见的局面快照。
 *
 * 与 {@code debug/DebugState} 的分界：这里不偷看。看不见的怪物、未探索的格子、
 * 未鉴定的物品都不写进来，因为它同时是托管模式喂给模型的输入。
 */
public final class PlayerView {

	private static final int MAX_MOBS = 12;
	private static final int MAX_HEAPS = 8;
	private static final int MAX_FRONTIER = 8;

	private PlayerView() {
	}

	public static String serialize() {
		Hero hero = Dungeon.hero;
		Level level = Dungeon.level;
		if (hero == null || level == null) return "";

		int width = level.width();
		StringBuilder sb = new StringBuilder(400);

		sb.append("深度=").append(Dungeon.depth)
				.append(" 生命=").append(hero.HP).append('/').append(hero.HT)
				.append(" 金币=").append(Dungeon.gold)
				.append(" 位置=(").append(hero.pos % width).append(',').append(hero.pos / width).append(')')
				.append(" 地图宽高=").append(width).append('x').append(level.height());

		String buffs = buffs(hero);
		if (!buffs.isEmpty()) sb.append("\n状态: ").append(buffs);

		sb.append("\n可见敌人: ").append(visibleMobs(hero, level, width));
		sb.append("\n地面物品: ").append(visibleHeaps(level, width));
		sb.append("\n出口: ").append(exits(level, width));
		sb.append("\n未探索边缘: ").append(frontier(level, width));
		sb.append("\n背包: ").append(inventory(hero));
		sb.append("\n地图（#墙 .地面 +门 >下楼 <上楼 ~水 \"草 @你 E敌人 !物品 ?已知未到）:");
		sb.append('\n').append(map(hero, level, width));
		return sb.toString();
	}

	/** 背包里第 index 件物品，顺序与 {@link #serialize()} 打印的一致。 */
	public static Item itemAt(Hero hero, int index) {
		if (hero == null || index < 0) return null;
		int i = 0;
		for (Item item : hero.belongings) {
			if (i == index) return item;
			i++;
		}
		return null;
	}

	/** 玩家真能看见的敌人：在视野内、未隐身；隐身/潜行敌人不会出现在快照里。 */
	public static boolean visibleEnemy(Hero hero, Level level, Mob mob) {
		if (mob == null || !mob.isAlive() || mob.pos < 0 || mob.pos >= level.length()
				|| !level.heroFOV[mob.pos] || mob.sprite == null || !mob.sprite.visible) return false;
		return mob.alignment == Char.Alignment.ALLY || (mob.invisible <= 0 && mob.buff(Invisibility.class) == null);
	}

	public static String buffs(Hero hero) {
		StringBuilder sb = new StringBuilder();
		for (Buff buff : hero.buffs()) {
			//没有状态栏图标的都是内部计时器，玩家看不见也不该让模型看见
			if (buff.icon() == BuffIndicator.NONE) continue;
			if (sb.length() > 0) sb.append(' ');
			sb.append(buff.name());
		}
		return sb.toString();
	}

	private static String visibleMobs(Hero hero, Level level, int width) {
		StringBuilder sb = new StringBuilder();
		int count = 0;
		for (Mob mob : level.mobs) {
			if (!visibleEnemy(hero, level, mob)) continue;
			if (count >= MAX_MOBS) break;
			count++;
			if (sb.length() > 0) sb.append(' ');
			// 玩家界面上看得到名字与血条，但看不到隐藏状态或精确数值
			sb.append(mob.name())
					.append('(').append(mob.pos % width).append(',').append(mob.pos / width).append(')');
			if (level.adjacent(hero.pos, mob.pos)) sb.append(" 邻接");
		}
		return count == 0 ? "无" : sb.toString();
	}

	public static String visibleHeaps(Level level, int width) {
		if (level.heaps == null) return "无";
		StringBuilder sb = new StringBuilder();
		int count = 0;
		for (IntMap.Entry<Heap> entry : level.heaps.entries()) {
			int cell = entry.key;
			Heap heap = entry.value;
			if (heap == null || (heap.hidden || heap.isEmpty()) || !level.heroFOV[cell]) continue;
			if (count++ >= MAX_HEAPS) break;
			if (sb.length() > 0) sb.append(' ');
			sb.append('(').append(cell % width).append(',').append(cell / width).append(')')
					.append(heap.title());
		}
		return count == 0 ? "无" : sb.toString();
	}

	public static String exits(Level level, int width) {
		if (level.transitions == null) return "无";
		StringBuilder sb = new StringBuilder();
		for (LevelTransition transition : level.transitions) {
			//玩家只认得走过的楼梯
			int cell = transition.cell();
			if (!level.visited[cell]) continue;
			String label;
			switch (transition.type) {
				case REGULAR_EXIT:
				case BRANCH_EXIT:
					label = "下楼";
					break;
				case REGULAR_ENTRANCE:
				case BRANCH_ENTRANCE:
					label = "上楼";
					break;
				default:
					continue;
			}
			if (sb.length() > 0) sb.append(' ');
			sb.append(label).append('(').append(cell % width).append(',')
					.append(cell / width).append(')');
		}
		return sb.length() == 0 ? "无" : sb.toString();
	}

	public static String frontier(Level level, int width) {
		StringBuilder sb = new StringBuilder();
		int count = 0;
		for (int cell = 0; cell < level.length() && count < MAX_FRONTIER; cell++) {
			if (!known(level, cell) || !level.passable[cell]) continue;
			int x = cell % width, y = cell / width;
			if ((x == 0 || known(level, cell - 1)) && (x == width - 1 || known(level, cell + 1))
					&& (y == 0 || known(level, cell - width)) && (y == level.height() - 1 || known(level, cell + width))) continue;
			if (sb.length() > 0) sb.append(' ');
			sb.append('(').append(cell % width).append(',').append(cell / width).append(')');
			count++;
		}
		return count == 0 ? "无" : sb.toString();
	}

	/** 玩家视角的地图：只画走过或被测绘出来的格子，按已知边界裁掉空白。 */
	private static String map(Hero hero, Level level, int width) {
		int height = level.height();
		int minX = width, maxX = -1, minY = height, maxY = -1;
		for (int cell = 0; cell < level.length(); cell++) {
			if (!known(level, cell)) continue;
			int x = cell % width, y = cell / width;
			if (x < minX) minX = x;
			if (x > maxX) maxX = x;
			if (y < minY) minY = y;
			if (y > maxY) maxY = y;
		}
		if (maxX < 0) return "还没有探索过任何地方";

		StringBuilder sb = new StringBuilder();
		sb.append("纵\\横 ");
		for (int x = minX; x <= maxX; x++) sb.append(x % 10);
		for (int y = minY; y <= maxY; y++) {
			sb.append('\n');
			String label = String.valueOf(y);
			for (int pad = label.length(); pad < 4; pad++) sb.append(' ');
			sb.append(label).append(' ');
			for (int x = minX; x <= maxX; x++) {
				sb.append(tile(hero, level, y * width + x));
			}
		}
		return sb.toString();
	}

	private static boolean known(Level level, int cell) {
		return level.visited[cell] || level.mapped[cell];
	}

	public static char tile(Hero hero, Level level, int cell) {
		if (cell == hero.pos) return '@';
		if (!known(level, cell) && !level.heroFOV[cell]) return ' ';
		if (level.heroFOV[cell]) {
			if (level.heaps != null && level.heaps.get(cell) != null && !level.heaps.get(cell).isEmpty()) {
				return '!';
			}
			for (Mob mob : level.mobs) {
				if (mob.pos == cell && visibleEnemy(hero, level, mob)) {
					return mob.alignment == Char.Alignment.NEUTRAL ? '!' : 'E';
				}
			}
		}
		int terrain = level.map[cell];
		switch (terrain) {
			case Terrain.TRAP: return '^';
			case Terrain.CHASM: return '_';
			case Terrain.DOOR:
			case Terrain.OPEN_DOOR:
			case Terrain.LOCKED_DOOR:
				return '+';
			case Terrain.EXIT:
			case Terrain.UNLOCKED_EXIT:
			case Terrain.LOCKED_EXIT:
				return '>';
			case Terrain.ENTRANCE:
			case Terrain.ENTRANCE_SP:
				return '<';
			case Terrain.WATER:
				return '~';
			case Terrain.GRASS:
			case Terrain.HIGH_GRASS:
			case Terrain.FURROWED_GRASS:
				return '"';
			default:
				break;
		}
		if (!level.passable[cell]) return '#';
		if (!level.visited[cell]) return '?';
		return '.';
	}

	private static String inventory(Hero hero) {
		StringBuilder sb = new StringBuilder();
		int index = 0;
		for (Item item : hero.belongings) {
			sb.append(index++).append('=').append(item.name());
			if (item.quantity() > 1) sb.append('×').append(item.quantity());
			if (item.isEquipped(hero)) sb.append("(已装备)");
			if (item.visiblyCursed()) sb.append("(诅咒)");
			if (item.isIdentified()) sb.append("：").append(shortDesc(item.desc()));
			sb.append('\n');
		}
		return sb.length() == 0 ? "空" : sb.toString().trim();
	}

	/** 物品说明压成一段：去掉占位符，限长，避免长文本把局面淹掉。 */
	private static String shortDesc(String desc) {
		if (desc == null) return "";
		String text = desc.replaceAll("\\s+", " ").trim();
		if (text.length() > 240) text = text.substring(0, 240) + "…";
		return text;
	}

}
