package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ai.PlayerView;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.connection.ConnectionRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 房间类型必须见过内部才揭示；仅见门的房间只保留未知节点。 */
public final class FloorMap {
	private FloorMap() {}

	public static String describe(Hero hero, Level level, Map<Integer, String> remembered) {
		StringBuilder out = new StringBuilder(2048);
		out.append("全局已探明图（空白未知，?已测绘未踏足，!当前或曾见物品）");
		int width = level.width(), height = level.height();
		int minX = width, maxX = -1, minY = height, maxY = -1;
		for (int cell = 0; cell < level.length(); cell++) {
			if (!known(level, cell)) continue;
			int x = cell % width, y = cell / width;
			minX = Math.min(minX, x); maxX = Math.max(maxX, x);
			minY = Math.min(minY, y); maxY = Math.max(maxY, y);
		}
		if (maxX < 0) return "全局已探明图\n尚无";
		out.append(" 左上").append(minX).append(',').append(minY);
		out.append("\n纵\\横 ");
		for (int x = minX; x <= maxX; x++) out.append(x % 10);
		for (int y = minY; y <= maxY; y++) {
			out.append('\n').append(y).append(' ');
			for (int x = minX; x <= maxX; x++) {
				int cell = y * width + x;
				out.append(cell != hero.pos && remembered.containsKey(cell) ? '!' : PlayerView.tile(hero, level, cell));
			}
		}
		out.append('\n').append(rooms(level, remembered));
		return out.toString();
	}

	private static String rooms(Level level, Map<Integer, String> remembered) {
		if (!(level instanceof RegularLevel)) return "Mermaid 房间图\n本层无可用房间结构";
		List<Room> rooms = ((RegularLevel) level).rooms();
		IdentityHashMap<Room, String> ids = new IdentityHashMap<>();
		IdentityHashMap<Room, Boolean> knownRooms = new IdentityHashMap<>();
		for (Room room : rooms) {
			if (interiorKnown(level, room)) {
				knownRooms.put(room, true);
				ids.put(room, "R" + (ids.size() + 1));
			}
		}
		for (int cell = 0; cell < level.length(); cell++) {
			if (!known(level, cell) || !door(level.map[cell])) continue;
			for (Room room : touching(rooms, level, cell)) {
				if (!ids.containsKey(room)) ids.put(room, "U" + (ids.size() + 1));
			}
		}
		if (ids.isEmpty()) return "Mermaid 房间图\n尚无已探明房间";
		StringBuilder out = new StringBuilder("Mermaid 房间图（仅表示已知连通，不含未探明结构）\n```mermaid\ngraph LR\n");
		for (Map.Entry<Room, String> entry : ids.entrySet()) {
			Room room = entry.getKey();
			out.append(entry.getValue()).append("[\"");
			if (knownRooms.containsKey(room)) {
				out.append(type(room)).append(' ').append(center(room));
				String contents = contents(level, room, remembered);
				if (!contents.isEmpty()) out.append("<br/>曾见 ").append(contents);
			} else out.append("未知房间");
			out.append("\"]\n");
		}
		Set<String> edges = new LinkedHashSet<>();
		for (int cell = 0; cell < level.length(); cell++) {
			if (!known(level, cell) || !door(level.map[cell])) continue;
			link(touching(rooms, level, cell), ids, edges);
		}
		passages(level, rooms, ids, knownRooms, edges);
		for (String edge : edges) out.append(edge).append('\n');
		return out.append("```").toString();
	}

	private static boolean interiorKnown(Level level, Room room) {
		int width = level.width();
		for (int y = room.top + 1; y < room.bottom; y++) {
			for (int x = room.left + 1; x < room.right; x++) {
				if (known(level, y * width + x)) return true;
			}
		}
		return false;
	}

	private static List<Room> touching(List<Room> rooms, Level level, int cell) {
		List<Room> found = new ArrayList<>();
		int x = cell % level.width(), y = cell / level.width();
		for (Room room : rooms) {
			boolean vertical = y >= room.top && y <= room.bottom
					&& (x == room.left - 1 || x == room.left || x == room.right || x == room.right + 1);
			boolean horizontal = x >= room.left && x <= room.right
					&& (y == room.top - 1 || y == room.top || y == room.bottom || y == room.bottom + 1);
			if (vertical || horizontal) found.add(room);
		}
		return found;
	}

	private static void passages(Level level, List<Room> rooms, IdentityHashMap<Room, String> ids,
			IdentityHashMap<Room, Boolean> knownRooms, Set<String> edges) {
		for (int cell = 0; cell < level.length(); cell++) {
			if (!known(level, cell) || !level.passable[cell]) continue;
			Room from = inside(rooms, level, cell);
			if (from == null || !knownRooms.containsKey(from)) continue;
			int x = cell % level.width(), y = cell / level.width();
			if (x + 1 < level.width()) linkAdjacent(level, rooms, ids, knownRooms, edges, from, cell + 1);
			if (y + 1 < level.height()) linkAdjacent(level, rooms, ids, knownRooms, edges, from, cell + level.width());
		}
	}

	private static void linkAdjacent(Level level, List<Room> rooms, IdentityHashMap<Room, String> ids,
			IdentityHashMap<Room, Boolean> knownRooms, Set<String> edges, Room from, int cell) {
		if (!known(level, cell) || !level.passable[cell]) return;
		Room to = inside(rooms, level, cell);
		if (to == null || to == from || !knownRooms.containsKey(to)) return;
		List<Room> pair = new ArrayList<>();
		pair.add(from); pair.add(to);
		link(pair, ids, edges);
	}

	private static Room inside(List<Room> rooms, Level level, int cell) {
		int x = cell % level.width(), y = cell / level.width();
		for (Room room : rooms) if (x > room.left && x < room.right && y > room.top && y < room.bottom) return room;
		return null;
	}

	private static void link(List<Room> component, IdentityHashMap<Room, String> ids, Set<String> edges) {
		for (int i = 0; i < component.size(); i++) {
			for (int j = i + 1; j < component.size(); j++) {
				String a = ids.get(component.get(i)), b = ids.get(component.get(j));
				if (a == null || b == null || a.equals(b)) continue;
				edges.add(a.compareTo(b) < 0 ? a + " --- " + b : b + " --- " + a);
			}
		}
	}

	private static String type(Room room) {
		if (room.isEntrance()) return "入口房";
		if (room.isExit()) return "出口房";
		if (room instanceof ConnectionRoom) return "通道";
		if (room instanceof StandardRoom) return "普通房";
		return room.getClass().getSimpleName().replace("Room", "");
	}

	private static String center(Room room) {
		return "(" + ((room.left + room.right) / 2) + "," + ((room.top + room.bottom) / 2) + ")";
	}

	private static String contents(Level level, Room room, Map<Integer, String> remembered) {
		StringBuilder out = new StringBuilder();
		for (Map.Entry<Integer, String> entry : remembered.entrySet()) {
			int x = entry.getKey() % level.width(), y = entry.getKey() / level.width();
			if (x <= room.left || x >= room.right || y <= room.top || y >= room.bottom) continue;
			if (out.length() > 0) out.append('、');
			out.append(entry.getValue());
			if (out.length() > 60) { out.append('…'); break; }
		}
		return out.toString();
	}

	private static boolean door(int terrain) {
		return terrain == Terrain.DOOR || terrain == Terrain.OPEN_DOOR
				|| terrain == Terrain.LOCKED_DOOR || terrain == Terrain.CRYSTAL_DOOR;
	}

	private static boolean known(Level level, int cell) {
		return level.visited[cell] || level.mapped[cell];
	}
}
