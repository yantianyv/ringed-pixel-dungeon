package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;
import java.util.List;

/** 只根据已知、可安全通行的格子寻找探索边缘，不检查未探索地形。 */
public final class Exploration {
	private Exploration() {}

	public static String status(Level level) {
		Result result = scan(level);
		return result.remaining == 0 ? "可达区域已探明，可以下楼" : "先探完本层再下楼，剩余边缘 " + result.remaining + " 处，就近 " + result.targets(level.width());
	}

	public static String frontier(Level level) {
		return scan(level).targets(level.width());
	}

	public static boolean blockDescent(int cell) {
		Level level = Dungeon.level;
		if (level == null || level.transitions == null) return false;
		for (LevelTransition transition : level.transitions) {
			if (!transition.inside(cell) || transition.destDepth <= Dungeon.depth
					|| (!level.visited[cell] && !level.mapped[cell])) continue;
			Result result = scan(level);
			if (result.remaining == 0) return false;
			GLog.w("请先探索当前层。还有 " + result.remaining + " 处可达探索边缘，就近 " + result.targets(level.width()) + "。");
			return true;
		}
		return false;
	}

	static Result scan(Level level) {
		Result result = new Result();
		if (level == null || Dungeon.hero == null) return result;
		int length = level.length(), width = level.width(), start = Dungeon.hero.pos;
		boolean[] reached = new boolean[length];
		int[] queue = new int[length];
		int head = 0, tail = 0;
		queue[tail++] = start;
		reached[start] = true;
		while (head < tail) {
			int cell = queue[head++];
			if (known(level, cell) && level.passable[cell] && !level.avoid[cell] && frontier(level, cell)) {
				result.remaining++;
				if (result.cells.size() < 8) result.cells.add(cell);
			}
			int x = cell % width, y = cell / width;
			if (x > 0) tail = enqueue(level, cell - 1, reached, queue, tail);
			if (x + 1 < width) tail = enqueue(level, cell + 1, reached, queue, tail);
			if (y > 0) tail = enqueue(level, cell - width, reached, queue, tail);
			if (y + 1 < level.height()) tail = enqueue(level, cell + width, reached, queue, tail);
		}
		return result;
	}

	private static int enqueue(Level level, int cell, boolean[] reached, int[] queue, int tail) {
		if (reached[cell] || !known(level, cell) || !level.passable[cell] || level.avoid[cell]) return tail;
		reached[cell] = true;
		queue[tail] = cell;
		return tail + 1;
	}

	private static boolean known(Level level, int cell) {
		return level.visited[cell] || level.mapped[cell];
	}

	private static boolean frontier(Level level, int cell) {
		int width = level.width(), x = cell % width, y = cell / width;
		return (x > 0 && !known(level, cell - 1))
				|| (x + 1 < width && !known(level, cell + 1))
				|| (y > 0 && !known(level, cell - width))
				|| (y + 1 < level.height() && !known(level, cell + width));
	}

	static final class Result {
		int remaining;
		final List<Integer> cells = new ArrayList<>();
		String targets(int width) {
			if (cells.isEmpty()) return "无";
			StringBuilder out = new StringBuilder();
			for (int cell : cells) out.append(out.length() == 0 ? "" : " ").append('(')
					.append(cell % width).append(',').append(cell / width).append(')');
			return out.toString();
		}
	}
}
