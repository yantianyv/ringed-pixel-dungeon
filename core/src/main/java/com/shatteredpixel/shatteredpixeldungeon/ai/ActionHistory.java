package com.shatteredpixel.shatteredpixeldungeon.ai;

import com.shatteredpixel.shatteredpixeldungeon.ai.Autoplay.Snapshot;
import com.shatteredpixel.shatteredpixeldungeon.ai.ui.UiFrame;
import com.watabou.utils.Signal;

import java.util.ArrayDeque;

/** 游戏事件可能来自角色线程；在下一次可输入时才结算上次操作。 */
final class ActionHistory implements Signal.Listener<String> {
	private final ArrayDeque<String> events = new ArrayDeque<>(), recent = new ArrayDeque<>();
	private final ArrayDeque<String> navigation = new ArrayDeque<>();
	private Snapshot before;
	private String action;
	private int stalls;

	@Override public synchronized boolean onSignal(String text) {
		if (text != null && !text.trim().isEmpty()) {
			events.addLast(text.length() > 160 ? text.substring(0, 160) + "…" : text);
			while (events.size() > 3) events.removeFirst();
		}
		return false;
	}

	void begin(Snapshot snapshot, String label) {
		before = snapshot;
		action = label;
	}

	String lastAction() { return action; }

	/** 战术执行器追加一行已发生的可见结果；与拟真动作的结算相互独立。 */
	synchronized void record(String line) {
		if (line == null || line.trim().isEmpty()) return;
		String text = line.trim();
		recent.addLast(text.length() > 160 ? text.substring(0, 160) + "…" : text);
		while (recent.size() > 4) recent.removeFirst();
	}

	/** 放弃未结算的拟真动作：战术接管后，局面已不是那条命令的直接结果。 */
	synchronized void cancel() {
		before = null;
		action = null;
	}

	synchronized boolean settle(Snapshot now) {
		if (before == null) return false;
		StringBuilder result = new StringBuilder(action).append(" → ");
		if (before.depth != now.depth) {
			recent.clear();
			result.append("到达").append(now.depth).append("层 ");
		}
		if (before.pos != now.pos) result.append("位置改变 ");
		if (before.hp != now.hp) result.append("生命").append(before.hp).append("→").append(now.hp).append(' ');
		if (before.turn != now.turn) result.append("时间推进 ");
		boolean unchanged = before.matches(now);
		if (before.turn == now.turn && before.depth == now.depth && before.pos == now.pos && before.hp == now.hp) {
			result.append(unchanged ? "未见变化，尝试其他操作" : "界面变化");
			navigation.addLast(now.frame.description());
			if (navigation.size() > 6) navigation.removeFirst();
		} else navigation.clear();
		stalls = unchanged ? stalls + 1 : 0;
		for (String event : events) result.append(' ').append(event);
		events.clear();
		recent.addLast(result.toString());
		while (recent.size() > 4) recent.removeFirst();
		before = null;
		if (stalls >= 3) return true;
		if (navigation.size() < 6) return false;
		String[] views = navigation.toArray(new String[0]);
		for (int i = 2; i < views.length; i++) if (!views[i].equals(views[i-2])) return false;
		return true;
	}

	// 先发可复用的界面前缀。纠错只追加在末尾，不改变上一次的局面。
	synchronized String prompt(UiFrame frame, String correction) {
		StringBuilder text = new StringBuilder(frame.description());
		if (!recent.isEmpty() || !events.isEmpty()) text.append("近期记录（旧→新）\n");
		for (String line : recent) {
			if (line != recent.peekLast() && line.length() > 96) text.append(line, 0, 96).append('…');
			else text.append(line);
			text.append('\n');
		}
		for (String line : events) text.append(line).append('\n');
		return text.append(correction).toString();
	}
}
