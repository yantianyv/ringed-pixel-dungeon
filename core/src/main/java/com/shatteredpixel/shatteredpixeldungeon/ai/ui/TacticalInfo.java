package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Overclock;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.ai.PlayerView;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.badlogic.gdx.utils.IntMap;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 补充说明：不加按钮、不派发输入，只把玩家此刻真正查得到的信息写进本帧描述。
 *
 * 写入内容：可见怪物的说明与特殊能力、英雄状态剩余时间与说明、可升级天赋、日志里的任务线索、
 * 已知陷阱与特殊地形点一下会做什么、玩家可知的攻击范围与攻速档位，外加正在跑的战术状态。
 * 所有内容只取自玩家界面（血条、状态图标、图鉴、日志、已显形的陷阱、已看见的地形），
 * 同类信息合并去重，每段都有条数上限，避免把画面淹掉。这里不调用任何会改状态的方法。
 */
final class TacticalInfo {
	private TacticalInfo() {}

	private static final int MAX_MOBS = 4;      //同时列出的怪物
	private static final int MAX_MOB_SPECIES = 3; //同一场战斗里最多列几种怪的说明
	private static final int MAX_BUFFS = 5;
	private static final int MAX_TALENTS = 4;
	private static final int MAX_QUESTS = 3;
	private static final int MAX_TRAPS = 6;
	private static final int MAX_TERRAIN = 4;
	private static final int MAX_TEXT = 96;     //单条说明的长度上限，超出截断

	static void append(UiFrame frame) {
		if (frame == null) return;
		Hero hero = Dungeon.hero;
		Level level = Dungeon.level;
		if (hero == null || level == null || !hero.isAlive()) return;

		//正在跑的战术：玩家点开状态栏也能看到进度，这里跟着描述。
		String running = Tactics.line();
		if (!running.isEmpty()) frame.line(running);

		//只在真的能操作地牢时补充「点一下会怎样」；瞄准、弹窗期间点格的含义已经变了。
		boolean actionable = hero.ready && GameScene.targeting() == null && !GameScene.interfaceBlockingHero();
		Set<String> seen = new HashSet<>();

		enemies(frame, hero, level, seen);
		buffs(frame, hero, seen);
		talents(frame, hero, seen);
		quests(frame, seen);
		traps(frame, level, actionable, seen);
		terrain(frame, hero, level, actionable, seen);
		attack(frame, hero, seen);
	}

	/** 可见怪物的说明与额外能力（冠军词条等）。血条只写满/未满，不给精确数值。 */
	private static void enemies(UiFrame frame, Hero hero, Level level, Set<String> seen) {
		List<Mob> near = new ArrayList<>(), far = new ArrayList<>();
		for (Mob mob : level.mobs) {
			if (mob == null || mob.alignment != Char.Alignment.ENEMY) continue;
			if (!PlayerView.visibleEnemy(hero, level, mob)) continue;
			if (level.adjacent(hero.pos, mob.pos)) near.add(mob);
			else far.add(mob);
		}
		List<Mob> shown = new ArrayList<>();
		for (Mob mob : near) {
			if (shown.size() >= MAX_MOBS) break;
			shown.add(mob);
		}
		for (Mob mob : far) {
			if (shown.size() >= MAX_MOBS) break;
			shown.add(mob);
		}
		if (shown.isEmpty()) return;

		//同一种怪只写一次说明，其余只列位置与血条状态。
		Set<Class<?>> named = new LinkedHashSet<>();
		List<String> brief = new ArrayList<>();
		List<String> lines = new ArrayList<>();
		for (Mob mob : shown) {
			StringBuilder line = new StringBuilder("• ").append(mob.name())
					.append(' ').append(at(level, mob.pos));
			String health = health(mob);
			if (!health.isEmpty()) line.append(' ').append(health);
			String extra = abilities(mob);
			if (!extra.isEmpty()) line.append(" ｜ ").append(extra);
			boolean first = named.add(mob.getClass());
			if (first && named.size() <= MAX_MOB_SPECIES) {
				String desc = text(mob.description());
				if (!desc.isEmpty()) line.append("：").append(desc);
				lines.add(line.toString());
			} else {
				brief.add(line.toString());
			}
		}
		frame.line("怪物说明（血条、图鉴与额外能力）");
		for (String line : lines) if (seen.add(line)) frame.line(line);
		for (String line : brief) if (seen.add(line)) frame.line(line);
	}

	private static String health(Mob mob) {
		if (mob.HT <= 0) return "";
		return mob.HP < mob.HT ? "受伤（血条未满）" : "血条满";
	}

	/** 额外能力只列玩家在图鉴/状态栏里看得到的：冠军词条的名称与说明。 */
	private static String abilities(Mob mob) {
		StringBuilder out = new StringBuilder();
		for (Buff buff : mob.buffs(ChampionEnemy.class)) {
			if (out.length() > 0) out.append("；");
			out.append(buff.name());
			String desc = text(buff.desc());
			if (!desc.isEmpty()) out.append("（").append(desc).append("）");
		}
		return out.toString();
	}

	/** 英雄身上有图标的状态：剩余时间（状态自己显示的那段文字）与说明。 */
	private static void buffs(UiFrame frame, Hero hero, Set<String> seen) {
		List<String> lines = new ArrayList<>();
		Set<String> names = new HashSet<>();
		for (Buff buff : hero.buffs()) {
			//没有图标的是内部计时器，玩家看不见，也不该出现在描述里。
			if (buff.icon() == BuffIndicator.NONE) continue;
			if (lines.size() >= MAX_BUFFS) break;
			String name = buff.name();
			if (!names.add(name)) continue;
			StringBuilder line = new StringBuilder("• ").append(name);
			String time = buffTime(buff);
			if (!time.isEmpty()) line.append(" 剩 ").append(time);
			String desc = text(buff.desc());
			if (!desc.isEmpty()) line.append("：").append(desc);
			String text = line.toString();
			if (seen.add(text)) lines.add(text);
		}
		if (lines.isEmpty()) return;
		frame.line("状态说明（图标、剩余时间与说明）");
		for (String line : lines) frame.line(line);
	}

	/** 剩余时间只认状态自己显示的那段文字；不显示的状态不猜。 */
	private static String buffTime(Buff buff) {
		String shown = buff.iconTextDisplay();
		if (shown == null) return "";
		String text = shown.trim();
		return text.isEmpty() ? "" : text;
	}

	/** 还有可分配点数的天赋：说明玩家现在能选什么。 */
	private static void talents(UiFrame frame, Hero hero, Set<String> seen) {
		Map<String, String> lines = new LinkedHashMap<>();
		for (int tier = 1; tier <= hero.talents.size(); tier++) {
			int points = hero.talentPointsAvailable(tier);
			if (points <= 0) continue;
			for (Map.Entry<Talent, Integer> entry : hero.talents.get(tier - 1).entrySet()) {
				if (lines.size() >= MAX_TALENTS) break;
				Talent talent = entry.getKey();
				int have = entry.getValue() == null ? 0 : entry.getValue();
				int max = talent.maxPoints();
				if (have >= max) continue;
				String title = talent.title();
				if (lines.containsKey(title)) continue;
				StringBuilder line = new StringBuilder("• 第").append(tier).append("层 ").append(title)
						.append("（").append(have).append('/').append(max).append("，可加 ")
						.append(Math.min(points, max - have)).append(" 点）");
				String desc = text(talent.desc());
				if (!desc.isEmpty()) line.append("：").append(desc);
				lines.put(title, line.toString());
			}
		}
		if (lines.isEmpty()) return;
		frame.line("可升级天赋（在天赋界面分配）");
		for (String line : lines.values()) if (seen.add(line)) frame.line(line);
	}

	/** 日志里的任务线索：本层未完成的地标，以及身上还揣着的钥匙。 */
	private static void quests(UiFrame frame, Set<String> seen) {
		List<String> lines = new ArrayList<>();
		for (Notes.Record record : Notes.getRecords(Dungeon.depth)) {
			if (lines.size() >= MAX_QUESTS) break;
			if (!(record instanceof Notes.LandmarkRecord)) continue;
			String title = text(record.title());
			if (title.isEmpty()) continue;
			String desc = text(record.desc());
			String line = "• " + title + (desc.isEmpty() ? "" : "：" + desc);
			if (seen.add(line)) lines.add(line);
		}
		for (Notes.KeyRecord record : Notes.getRecords(Notes.KeyRecord.class)) {
			if (lines.size() >= MAX_QUESTS) break;
			String title = text(record.title());
			if (title.isEmpty()) continue;
			String line = "• " + title + "（钥匙）";
			if (seen.add(line)) lines.add(line);
		}
		if (lines.isEmpty()) return;
		frame.line("日志任务（本层线索）");
		for (String line : lines) frame.line(line);
	}

	/** 玩家已知的陷阱：走过或测绘过的格子上已经显形的陷阱，说明点一下会踩到它。 */
	private static void traps(UiFrame frame, Level level, boolean actionable, Set<String> seen) {
		if (level.traps == null) return;
		List<String> lines = new ArrayList<>();
		for (IntMap.Entry<Trap> entry : level.traps.entries()) {
			if (lines.size() >= MAX_TRAPS) break;
			int cell = entry.key;
			Trap trap = entry.value;
			if (trap == null || cell < 0 || cell >= level.length()) continue;
			//只认走过/测绘过、且已经显形的陷阱；没踩过的隐藏陷阱不写。
			if (!level.visited[cell] && !level.mapped[cell]) continue;
			if (!trap.visible) continue;
			StringBuilder line = new StringBuilder("• ").append(at(level, cell))
					.append(' ').append(text(trap.name()));
			if (!trap.active) line.append("（已失效）");
			else if (actionable) line.append("：点这格会踩到它");
			String desc = text(trap.desc());
			if (!desc.isEmpty()) line.append("；").append(desc);
			String text = line.toString();
			if (seen.add(text)) lines.add(text);
		}
		if (lines.isEmpty()) return;
		frame.line("已知陷阱（走过或测绘过的格子）");
		for (String line : lines) frame.line(line);
	}

	/** 特殊地形与地面物品：只写玩家看得见、且点一下有明确后果的几类。 */
	private static void terrain(UiFrame frame, Hero hero, Level level, boolean actionable, Set<String> seen) {
		List<String> lines = new ArrayList<>();
		Set<String> kinds = new LinkedHashSet<>();
		for (int cell = 0; cell < level.length() && lines.size() < MAX_TERRAIN; cell++) {
			if (!level.heroFOV[cell]) continue;
			switch (level.map[cell]) {
				case Terrain.ALCHEMY:
					//锁层或有人看着时走过去不会打开炼金界面，只写位置。
					if (actionable && !level.locked) {
						once(lines, kinds, seen, "炼金台", "• " + at(level, cell) + " 炼金台：走到旁边会打开炼金界面");
					} else {
						once(lines, kinds, seen, "炼金台", "• " + at(level, cell) + " 炼金台（现在暂时不响应）");
					}
					break;
				case Terrain.WELL:
					once(lines, kinds, seen, "井", "• " + at(level, cell) + " 井：走过去会得到井水的效果");
					break;
				case Terrain.EMPTY_WELL:
					once(lines, kinds, seen, "空井", "• " + at(level, cell) + " 空井：井水已经用完");
					break;
				case Terrain.DOOR:
					if (actionable) once(lines, kinds, seen, "门", "• " + at(level, cell) + " 关着的门：点它先开门再过");
					break;
				case Terrain.LOCKED_DOOR:
				case Terrain.HERO_LKD_DR:
					once(lines, kinds, seen, "锁着的门", "• " + at(level, cell) + " 锁着的门：需要钥匙");
					break;
				case Terrain.CRYSTAL_DOOR:
					once(lines, kinds, seen, "水晶门", "• " + at(level, cell) + " 水晶门：需要水晶钥匙");
					break;
				case Terrain.LOCKED_EXIT:
					once(lines, kinds, seen, "锁着的出口", "• " + at(level, cell) + " 锁着的出口：先解开本层");
					break;
				case Terrain.EXIT:
				case Terrain.UNLOCKED_EXIT:
					once(lines, kinds, seen, "出口", "• " + at(level, cell) + " 出口：有人看着时点它不会下楼");
					break;
				case Terrain.CHASM:
					once(lines, kinds, seen, "深坑", "• " + at(level, cell) + " 深坑：掉下去会摔伤");
					break;
				default:
					break;
			}
		}
		if (actionable && level.heaps != null && lines.size() < MAX_TERRAIN) {
			for (IntMap.Entry<Heap> entry : level.heaps.entries()) {
				if (lines.size() >= MAX_TERRAIN) break;
				int cell = entry.key;
				Heap heap = entry.value;
				if (heap == null || (heap.hidden || heap.isEmpty()) || !level.heroFOV[cell] || cell == hero.pos) continue;
				String what;
				if (heap.type == Heap.Type.FOR_SALE) {
					Item peek = heap.peek();
					what = "待售物品" + (peek == null ? "" : "：" + peek.title() + " 标价 " + peek.value());
				} else if (heap.type == Heap.Type.HEAP) {
					what = "地面物品：" + text(heap.title());
				} else {
					what = text(heap.title());
				}
				once(lines, kinds, seen, what, "• " + at(level, cell) + " " + what + "：点它去拾取/开箱");
			}
		}
		if (lines.isEmpty()) return;
		frame.line("特殊地形与地面物品（点格的后果）");
		for (String line : lines) frame.line(line);
	}

	/** 同一种地形只留离英雄最近的一处（扫描顺序即格子顺序），避免长走廊占满描述。 */
	private static void once(List<String> lines, Set<String> kinds, Set<String> seen, String kind, String line) {
		if (!kinds.add(kind)) return;
		if (seen.add(line)) lines.add(line);
	}

	/** 玩家可知的攻击范围与攻速档位：只读已装备武器与可见状态，不预测伤害。 */
	private static void attack(UiFrame frame, Hero hero, Set<String> seen) {
		KindOfWeapon equipped = hero.belongings.weapon();
		Weapon weapon = equipped instanceof Weapon ? (Weapon) equipped : null;
		int reach = weapon == null ? 1 : Math.max(1, weapon.RCH);
		StringBuilder range = new StringBuilder("• 基础近战范围 ").append(reach).append(" 格");
		if (equipped != null) range.append("（").append(equipped.title()).append("）");
		StringBuilder speed = new StringBuilder("• 基础攻速 ");
		if (weapon == null) speed.append("常规");
		else {
			speed.append(weapon.DLY < 1 ? "较快" : weapon.DLY > 1 ? "较慢" : "常规");
			if (weapon.augment == Weapon.Augment.SPEED) speed.append("；攻速强化");
			if (weapon.augment == Weapon.Augment.DAMAGE) speed.append("；伤害强化，出手较慢");
		}
		if (hero.buff(Overclock.class) != null) speed.append("；超频中，出手更快");
		if (weapon != null && weapon.isIdentified() && weapon.STRReq() > hero.STR()) {
			speed.append("；力量不足，出手变慢且命中下降");
		}

		frame.line("攻击参考（不预测行动顺序）");
		for (String line : new String[]{range.toString(), speed.toString()}) {
			if (seen.add(line)) frame.line(line);
		}
	}

	private static String at(Level level, int cell) {
		return cell % level.width() + "," + cell / level.width();
	}

	/** 说明压成一行：去掉换行与标记符号，限长。 */
	private static String text(String raw) {
		if (raw == null) return "";
		String text = raw.replaceAll("\\s+", " ").replace("_", "").trim();
		if (text.length() > MAX_TEXT) text = text.substring(0, MAX_TEXT) + "…";
		return text;
	}
}
