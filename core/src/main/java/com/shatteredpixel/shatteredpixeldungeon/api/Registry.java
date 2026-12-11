package com.shatteredpixel.shatteredpixeldungeon.api;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 命令表：注册时按权限上限把关，派发时是唯一的执行入口。
 *
 * 超出上限的命令不会被登记——正式包里调试级命令不是「调用时被拒绝」，而是根本不存在。
 */
public final class Registry {

	private static final class Entry {

		private final Access access;
		private final Action action;

		private Entry(Access access, Action action) {
			this.access = access;
			this.action = action;
		}
	}

	private final Access ceiling;
	private final Map<String, Entry> entries = new LinkedHashMap<>();

	public Registry(Access ceiling) {
		this.ceiling = ceiling;
	}

	public Access ceiling() {
		return ceiling;
	}

	public void register(Access access, String name, Action action) {
		if (access.compareTo(ceiling) > 0) return;
		entries.put(name.toLowerCase(Locale.ROOT), new Entry(access, action));
	}

	public boolean knows(String name) {
		return entries.containsKey(name.toLowerCase(Locale.ROOT));
	}

	public Set<String> names() {
		return Collections.unmodifiableSet(entries.keySet());
	}

	public Result dispatch(Command command) {
		Entry entry = entries.get(command.name());
		if (entry == null) return Result.fail("unknown command: " + command.name());
		try {
			return Result.ok(entry.action.run(command));
		} catch (Exception e) {
			return Result.fail(e.getClass().getSimpleName() + ": " + e.getMessage());
		}
	}

}
