package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 一帧内的描述与操作一同生成，编号不可跨帧复用。 */
public final class UiFrame {
	public interface Grid { void accept(int cell); }

	private static final Pattern ACTION = Pattern.compile("点 +([1-9][0-9]{0,5})|格子 +([0-9]{1,5}) +([0-9]{1,5})");
	private final int width, height;
	private final StringBuilder text = new StringBuilder();
	private final ArrayList<String> labels = new ArrayList<>();
	private final ArrayList<Runnable> actions = new ArrayList<>();
	private final ArrayList<Object> subjects = new ArrayList<>();
	private Object owner;
	private Grid grid;
	private String reason;

	public UiFrame(int width, int height) {
		this.width = width;
		this.height = height;
	}

	public void owner(Object value) { owner = value; }
	public void bind(Object target) { subjects.add(target); }
	public void blocked(String message) { reason = message; }
	void prepend(String message) { text.insert(0, message); }
	public void line(String message) { text.append(message).append('\n'); }
	public void grid(Grid target) {
		grid = target;
		line("可选格子 x y");
	}

	public int button(String label, Runnable action) {
		actions.add(action);
		labels.add(label);
		line(actions.size() + " " + label);
		return actions.size();
	}

	public String description() { return text.toString(); }
	public String reason() { return reason; }
	public boolean enabled() { return reason == null && (grid != null || !actions.isEmpty()); }

	public boolean sameAs(UiFrame other) {
		if (owner != other.owner || width != other.width || height != other.height
				|| (grid == null) != (other.grid == null) || subjects.size() != other.subjects.size()
				|| !labels.equals(other.labels) || !description().equals(other.description())) return false;
		for (int i = 0; i < subjects.size(); i++) {
			if (subjects.get(i) != other.subjects.get(i)) return false;
		}
		return enabled() && other.enabled();
	}

	public static final class Action {
		public final String label;
		public final Runnable run;
		private Action(String label, Runnable run) {
			this.label = label;
			this.run = run;
		}
	}

	public Action parse(String reply) {
		if (!enabled() || reply == null) return null;
		Matcher match = ACTION.matcher(reply.trim());
		if (!match.matches()) return null;
		if (match.group(1) != null) {
			int i = Integer.parseInt(match.group(1)) - 1;
			return i >= actions.size() ? null : new Action(labels.get(i), actions.get(i));
		}
		if (grid == null) return null;
		int x = Integer.parseInt(match.group(2)), y = Integer.parseInt(match.group(3));
		if (x >= width || y >= height) return null;
		return new Action("格子 " + x + " " + y, () -> grid.accept(y * width + x));
	}
}
