package com.shatteredpixel.shatteredpixeldungeon.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 一条命令：名字 + 空白分隔的参数。纯数据，可记录、可回放、可序列化成任何传输格式。
 */
public final class Command {

	private final String name;
	private final List<String> args;

	public Command(String name, String... args) {
		this.name = name.toLowerCase(Locale.ROOT);
		List<String> list = new ArrayList<>(args.length);
		Collections.addAll(list, args);
		this.args = Collections.unmodifiableList(list);
	}

	/** 把一行文本解析成命令；空行返回 null。 */
	public static Command parse(String line) {
		String trimmed = line == null ? "" : line.trim();
		if (trimmed.isEmpty()) return null;
		return new Command(first(trimmed), rest(trimmed));
	}

	private static String first(String trimmed) {
		int space = indexOfSpace(trimmed);
		return space < 0 ? trimmed : trimmed.substring(0, space);
	}

	private static String[] rest(String trimmed) {
		int space = indexOfSpace(trimmed);
		if (space < 0) return new String[0];
		return trimmed.substring(space).trim().split("\\s+");
	}

	private static int indexOfSpace(String text) {
		for (int i = 0; i < text.length(); i++) {
			if (Character.isWhitespace(text.charAt(i))) return i;
		}
		return -1;
	}

	public String name() {
		return name;
	}

	public List<String> args() {
		return args;
	}

	public int size() {
		return args.size();
	}

	public boolean has(int index) {
		return index < args.size();
	}

	public String arg(int index) {
		if (!has(index)) throw new IllegalArgumentException(name + ": 缺少第 " + (index + 1) + " 个参数");
		return args.get(index);
	}

	public String arg(int index, String fallback) {
		return has(index) ? args.get(index) : fallback;
	}

	public int intArg(int index) {
		return Integer.parseInt(arg(index));
	}

	public int intArg(int index, int fallback) {
		return has(index) ? Integer.parseInt(args.get(index)) : fallback;
	}

	public float floatArg(int index) {
		return Float.parseFloat(arg(index));
	}

	@Override
	public String toString() {
		return args.isEmpty() ? name : name + " " + String.join(" ", args);
	}

}
