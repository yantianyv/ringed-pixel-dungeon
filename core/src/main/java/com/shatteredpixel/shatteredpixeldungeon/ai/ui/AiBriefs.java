package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;

import java.lang.reflect.Field;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * AI 速查短说明：读 assets/ai/*.properties（UTF-8），整包缓存，缺键或读取失败一律返回 null，由调用方走原生文本。
 * 与语言设置无关：只服务于托管提示词，不参与游戏本地化。
 */
public final class AiBriefs {
	private static final String DIR = "ai/";
	private static final String[] FILES = {
			"weapons", "consumables", "equipment", "misc", "rooms"
	};
	private static final String DESC = ".desc";

	/** null 表示还没读；读失败时是空表，后续缺键直接回退原生文本。 */
	private static Map<String, String> briefs;

	private AiBriefs() {}

	/** 完整小写键查找（如 items.potions.potionofhealing.desc），没有则返回 null，不沿父类回退。 */
	public static synchronized String get(String key) {
		if (key == null) return null;
		if (briefs == null) briefs = load();
		String brief = briefs.get(key);
		return brief == null || brief.isEmpty() ? null : brief;
	}

	private static Map<String, String> load() {
		Map<String, String> map = new HashMap<>(640);
		for (String name : FILES) {
			try {
				FileHandle file = Gdx.files.internal(DIR + name + ".properties");
				if (file == null || !file.exists()) continue;
				parse(file.readString("UTF-8"), map);
			} catch (RuntimeException ignored) {
				// 资源不可用时保留原生物品说明。
			}
		}
		return map;
	}

	/** .properties 风格：# 或 ! 开头为注释；键取等号左侧，值去首尾空白，键统一小写。 */
	private static void parse(String text, Map<String, String> map) {
		if (text == null) return;
		String[] lines = text.split("\r?\n", -1);
		for (String raw : lines) {
			String line = raw.trim();
			if (line.isEmpty() || line.startsWith("#") || line.startsWith("!")) continue;
			if (line.startsWith("\uFEFF")) line = line.substring(1);
			int split = line.indexOf('=');
			if (split <= 0) continue;
			String key = line.substring(0, split).trim().toLowerCase(Locale.ROOT);
			String value = line.substring(split + 1).trim();
			if (key.isEmpty() || value.isEmpty() || map.containsKey(key)) continue;
			map.put(key, value);
		}
	}

	static String item(Item item) {
		if (item == null || !item.isIdentified()) return null;
		if (item instanceof Ring && !((Ring) item).isKnown()
				|| item instanceof Potion && !((Potion) item).isKnown()
				|| item instanceof Scroll && !((Scroll) item).isKnown()) return null;
		if ((item instanceof Ring || item instanceof Potion || item instanceof Scroll)
				&& booleanField(item, "anonymous")) return null;
		return get(keyOf(item.getClass()) + DESC);
	}

	private static boolean booleanField(Object target, String name) {
		for (Class<?> c = target.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
			try {
				Field f = c.getDeclaredField(name);
				f.setAccessible(true);
				return f.getBoolean(target);
			} catch (NoSuchFieldException e) {
				// 继续向父类找
			} catch (Throwable t) {
				return true;
			}
		}
		return false;
	}

	/** 与 messages 同一口径：类全限定名去掉游戏包前缀后小写，嵌套类用 $。 */
	static String keyOf(Class<?> cls) {
		String pkg = "com.shatteredpixel.shatteredpixeldungeon.";
		String name = cls.getName();
		if (name.startsWith(pkg)) name = name.substring(pkg.length());
		return name.toLowerCase(Locale.ROOT);
	}
}
