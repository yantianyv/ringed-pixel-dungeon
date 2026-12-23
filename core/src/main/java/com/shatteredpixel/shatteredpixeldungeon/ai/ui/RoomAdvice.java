package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.ai.PlayerView;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;


import java.util.ArrayList;

/**
 * 按「此刻看得见的地形与地标」补充攻略提示。
 *
 * 信息边界：不读 RegularLevel.rooms() 或任何 Room 实例，不按生成器/类名推断房间；
 * 只把 heroFOV 内、画面真的显示出来的地形、物品、NPC 与可见怪物当作证据。
 * 视野内的格子先按四连通归成片区：片区够大才归纳房间类型，否则只给条件式建议。
 */
final class RoomAdvice {
	private RoomAdvice() {}

	private static final int MAX_LINES = 8;   // 一帧最多写几条
	private static final int MAX_TEXT = 96;   // 单条攻略的长度上限
	private static final int RIPE = 30;       // 视野内连片这么多格才归纳房间类型

	private static int[] label = new int[0];
	private static int[] labelStamp = new int[0];
	private static int[] queue = new int[0];
	private static int stamp = 0;

	private static final class Patch {
		int label, size, center, minX, minY, maxX, maxY;
		final int[] paint = new int[Terrain.flags.length];
		boolean sell, chest, tomb, npc, enemy;
		String npcName = "";
	}

	private static final class Hint {
		final String text;
		final Patch anchor;
		Hint(String text, Patch anchor) {
			this.text = text;
			this.anchor = anchor;
		}
	}

	static void append(UiFrame frame) {
		if (frame == null) return;
		Hero hero = Dungeon.hero;
		Level level = Dungeon.level;
		if (hero == null || level == null || !hero.isAlive()) return;
		if (level.heroFOV == null || level.map == null) return;
		int w = level.width(), h = level.height(), length = level.length();
		if (length != w * h || length <= 0) return;
		ensure(length);

		// ① 只把 heroFOV 内看得见的格子按四连通分片。
		int regions = 0;
		for (int seed = 0; seed < length; seed++) {
			if (labelStamp[seed] == stamp || !visible(level, seed)) continue;
			regions++;
			int head = 0, tail = 0;
			label[seed] = regions;
			labelStamp[seed] = stamp;
			queue[tail++] = seed;
			while (head < tail) {
				int cell = queue[head++];
				int x = cell % w, y = cell / w;
				if (x > 0) tail = push(level, cell - 1, regions, tail);
				if (x + 1 < w) tail = push(level, cell + 1, regions, tail);
				if (y > 0) tail = push(level, cell - w, regions, tail);
				if (y + 1 < h) tail = push(level, cell + w, regions, tail);
			}
		}
		if (regions == 0) return;

		// ② 每个片区只统计这一帧看得见的内容。
		Patch[] patches = new Patch[regions + 1];
		for (int cell = 0; cell < length; cell++) {
			if (labelStamp[cell] != stamp) continue;
			int id = label[cell];
			Patch patch = patches[id];
			if (patch == null) {
				patch = new Patch();
				patch.label = id;
				patch.center = cell;
				patch.minX = patch.maxX = cell % w;
				patch.minY = patch.maxY = cell / w;
				patches[id] = patch;
			}
			patch.size++;
			int x = cell % w, y = cell / w;
			if (x < patch.minX) patch.minX = x;
			if (x > patch.maxX) patch.maxX = x;
			if (y < patch.minY) patch.minY = y;
			if (y > patch.maxY) patch.maxY = y;
			int t = level.map[cell];
			if (t >= 0 && t < patch.paint.length) patch.paint[t]++;
		}
		scan(level, patches);

		// ③ 产出提示：按可见地标分类，同文去重。
		ArrayList<Hint> hints = new ArrayList<>();
		for (int id = 1; id <= regions && hints.size() < MAX_LINES; id++) {
			Patch patch = patches[id];
			if (patch == null || patch.size < 3) continue;
			String body = text(advise(level, patch));
			if (body.isEmpty()) continue;
			boolean duplicate = false;
			for (Hint other : hints) {
				if (other.text.equals(body)) { duplicate = true; break; }
			}
			if (!duplicate) hints.add(new Hint(body, patch));
		}
		if (hints.isEmpty()) return;

		frame.line("房间提示（只按此刻看得见的地形与地标，看不准的只给条件）");
		for (Hint hint : hints) {
			frame.line("• " + where(hero, hint.anchor) + hint.text);
		}
	}

	// ---------- 片区扫描 ----------

	/** BFS 入队一个可见格；返回新的队尾。 */
	private static int push(Level level, int cell, int id, int tail) {
		if (labelStamp[cell] == stamp || !visible(level, cell)) return tail;
		label[cell] = id;
		labelStamp[cell] = stamp;
		queue[tail] = cell;
		return tail + 1;
	}

	/** 区域内此刻看得见的物品堆、NPC 与可见怪物。 */
	private static void scan(Level level, Patch[] patches) {
		if (level.heaps != null) {
			for (Heap heap : level.heaps.valueList()) {
				if (heap == null || (heap.hidden || heap.isEmpty()) || !visible(level, heap.pos)) continue;
				Patch patch = patchOf(patches, heap.pos);
				if (patch == null) continue;
				if (heap.type == Heap.Type.FOR_SALE) patch.sell = true;
				if (heap.type == Heap.Type.CHEST || heap.type == Heap.Type.CRYSTAL_CHEST
						|| heap.type == Heap.Type.LOCKED_CHEST) patch.chest = true;
				if (heap.type == Heap.Type.TOMB || heap.type == Heap.Type.SKELETON) patch.tomb = true;
			}
		}
		if (level.mobs != null) {
			for (Mob mob : level.mobs) {
				if (mob == null || mob.pos < 0 || mob.pos >= level.length() || !visible(level, mob.pos)) continue;
				Patch patch = patchOf(patches, mob.pos);
				if (patch == null) continue;
				if (mob instanceof NPC) {
					patch.npc = true;
					String name = safeName(mob);
					if (!name.isEmpty() && patch.npcName.isEmpty()) patch.npcName = name;
				} else if (mob.alignment != Char.Alignment.NEUTRAL && mob.alignment != Char.Alignment.ALLY
						&& visibleEnemy(level, mob)) {
					patch.enemy = true;
				}
			}
		}
	}

	/** 只按当前帧的片区编号定位：不在可见连通块内的一律不算。 */
	private static Patch patchOf(Patch[] patches, int cell) {
		if (cell < 0 || cell >= labelStamp.length || labelStamp[cell] != stamp) return null;
		int id = label[cell];
		return id > 0 && id < patches.length ? patches[id] : null;
	}

	// ---------- 按可见证据给建议 ----------

	private static String advise(Level level, Patch patch) {
		int[] p = patch.paint;

		// 地标类：看见什么就说什么，不猜房间名。
		if (p[Terrain.ALCHEMY] > 0) return brief("levels.rooms.special.laboratoryroom",
				"可见炼金釜；先想好要炼什么再投料，配方不对会白费材料。");
		if (patch.sell) return brief("levels.rooms.special.shoproom",
				"可见出售中的货堆；先看价格与金币再决定买什么。");
		if (hasNpc(level, patch, "野心勃勃的小恶魔")) return brief("levels.rooms.quest.ambitiousimproom",
				"小恶魔在旁；交易要消耗物品，先看清它要什么再换。");
		if (hasNpc(level, patch, "巨魔铁匠")) return brief("levels.rooms.quest.blacksmithroom",
				"铁匠在旁；重铸与加固要消耗矿石与强化点，先备好再谈。");
		if (hasMob(level, patch, "demon spawner")) return brief("levels.rooms.special.demonspawnerroom",
				"可见召唤装置；它不停刷怪，先贴近打掉装置再清剩余怪。");
		if (hasMob(level, patch, "扫描哨卫")) return brief("levels.rooms.quest.vault.vaultcircleroom",
				"可见扫描哨卫；只按固定模式扫射，看清光束间隙再穿，躲在遮挡物后不会被扫到。");
		if (hasMob(level, patch, "解离哨卫")) return brief("levels.rooms.quest.vault.treasure.vaulthardlasertreasureroom",
				"可见解离哨卫；光束伤害极高、难硬抗，看清发射周期，只在它没扫到时过。");
		if (p[Terrain.STATUE_SP] > 0) return brief("levels.rooms.special.sentryroom",
				"可见红色哨卫与石像隔断；踩上花纹地砖它就会蓄力射击，躲到石像后等它复位，或看准空隙冲到宝物台再退。");

		// 地形类：依据只在铺装与看得见的格子。
		if (p[Terrain.WELL] > 0) {
			// 以「深渊 + 井 + 有落脚点」判密室井；弱地板房是暗井，井口贴图看不到，不加井的条件。
			if (p[Terrain.CHASM] > 0 && p[Terrain.EMPTY_SP] == 0)
				return brief("levels.rooms.secret.secretwellroom",
						"深渊围着魔法井；取水前先备好浮空或飞行，别直接往井里走。");
			return brief("levels.rooms.special.magicwellroom",
					"可见魔法井；先用井水恢复状态或识破物品，别把水浪费在没用的东西上。");
		}
		if (p[Terrain.EMBERS] > 0 && p[Terrain.PEDESTAL] > 0 && p[Terrain.CHASM] > 0) {
			return brief("levels.rooms.special.sacrificeroom",
					"火里的石台是祭坛；靠近会被灼烧，把可牺牲的祭品放上去换戒指。");
		}
		if (p[Terrain.PEDESTAL] > 0 && p[Terrain.WATER] > 0 && p[Terrain.EMPTY] == 0) {
			return brief("levels.rooms.special.poolroom",
					"水里有台子、多半有食人鱼；先隔水远程清鱼，或喝隐形药剂走到台前取东西再撤。");
		}
		if (p[Terrain.STATUE_SP] > 0 && p[Terrain.PEDESTAL] > 0) {
			return brief("levels.rooms.special.sentryroom",
					"可见红色哨卫、石像隔断与宝物台；踩上花纹地砖它就会蓄力射击，躲到石像后等它复位，或看准空隙冲到宝物台再退。");
		}
		if (patch.size >= RIPE && p[Terrain.EMPTY] < patch.size / 4) {
			if (p[Terrain.CHASM] > 0 && p[Terrain.EMPTY_SP] > 0 && p[Terrain.PEDESTAL] > 0)
				return brief("levels.rooms.special.runestoneroom",
						"深渊上只有铺装小径与台子；沿小径走别踩空，地上散落的符石可先捡走。");
			if (p[Terrain.CHASM] == 0 && p[Terrain.HIGH_GRASS] > 0)
				return brief(p[Terrain.PEDESTAL] > 0 ? "levels.rooms.special.gardenroom" : "levels.rooms.secret.secretgardenroom",
						"高草铺满地面；可在草里采种子与露水，草丛遮挡视野也可用来甩开追兵。");
		}

		// 认不准：不说这是哪类房间，只提条件。太小、太平淡的片区不占版面。
		if (p[Terrain.CHASM] > 0 && patch.size >= RIPE) {
			if (p[Terrain.WATER] > 0) return "深渊与水并见（多是水池或窄桥）；先看清落脚点再迈步，退回时留意退路。";
			if (p[Terrain.EMPTY_SP] > 0) return "深渊夹着铺装小径；沿小径走别踩空，也别被追兵堵在窄处。";
			if (p[Terrain.EMPTY] > 0) return "深渊边有可走的实地；先看清能落脚的边沿，别直接往深渊里走。";
		}
		if (p[Terrain.STATUE] > 0 && patch.size >= RIPE) return "可见石像与空地；进房后先看出哪尊石像是活的，别让守卫贴脸。";
		if (p[Terrain.EMBERS] > 0 && patch.size >= RIPE) return "可见焦痕与余烬；地面可能有燃烧陷阱，留意脚下再走。";
		if (patch.size < RIPE && !patch.chest && !patch.tomb && !patch.npc && !patch.enemy && !patch.sell) return null;
		if (patch.tomb) return "可见石棺；开棺前先确认周围没有守卫，棺里可能带诅咒。";
		if (patch.chest) return "可见上锁或带锁扣的箱子；先处理周围危险，再决定开或搜。";
		if (patch.npc) return "可见可对话的角色" + (patch.npcName.isEmpty() ? "" : "（" + patch.npcName + "）")
				+ "；先看清是谁与要什么，再决定回应。";
		if (patch.enemy) return "可见敌人把守；先解决守卫再动里面的东西。";
		if (p[Terrain.TRAP] > 0 || p[Terrain.INACTIVE_TRAP] > 0)
			return "可见陷阱地格；绕开走，或先用远程/投掷试探。";
		if (p[Terrain.PEDESTAL] > 0) return "可见石台；先确认台上有没有东西、周围有没有危险再过去。";
		return null;
	}

	// ---------- 可见性 ----------

	/** 走过/测绘过还不够：这一格此刻必须在视野里，才是玩家真的看得见的。 */
	private static boolean visible(Level level, int cell) {
		return cell >= 0 && cell < level.length() && level.heroFOV[cell]
				&& (level.visited[cell] || level.mapped[cell]);
	}

	private static boolean inPatch(Level level, Patch patch, int cell) {
		if (!visible(level, cell) || cell < 0 || cell >= labelStamp.length || labelStamp[cell] != stamp) return false;
		int x = cell % level.width(), y = cell / level.width();
		return x >= patch.minX && x <= patch.maxX && y >= patch.minY && y <= patch.maxY;
	}

	private static boolean hasNpc(Level level, Patch patch, String name) {
		if (!patch.npc || level.mobs == null) return false;
		for (Mob mob : level.mobs) {
			if (mob == null || !(mob instanceof NPC)) continue;
			if (!inPatch(level, patch, mob.pos) || !visibleEnemy(level, mob)) continue;
			if (name.equals(safeName(mob))) return true;
		}
		return false;
	}

	private static boolean hasMob(Level level, Patch patch, String name) {
		if (!patch.enemy || level.mobs == null) return false;
		for (Mob mob : level.mobs) {
			if (mob == null || mob.pos < 0 || mob.pos >= level.length()) continue;
			if (mob.alignment == Char.Alignment.NEUTRAL || mob.alignment == Char.Alignment.ALLY) continue;
			if (!inPatch(level, patch, mob.pos) || !visibleEnemy(level, mob)) continue;
			if (name.equals(safeName(mob))) return true;
		}
		return false;
	}

	private static boolean visibleEnemy(Level level, Mob mob) {
		Hero hero = Dungeon.hero;
		if (hero == null || mob == null || !mob.isAlive()) return false;
		return PlayerView.visibleEnemy(hero, level, mob);
	}

	private static String safeName(Mob mob) {
		try {
			return mob.name();
		} catch (Throwable t) {
			return "";
		}
	}

	private static void ensure(int length) {
		stamp++;
		if (stamp == Integer.MAX_VALUE) {
			stamp = 1;
			for (int i = 0; i < labelStamp.length; i++) labelStamp[i] = 0;
		}
		if (label.length < length) {
			label = new int[length];
			labelStamp = new int[length];
			queue = new int[length];
		}
	}

	private static String where(Hero hero, Patch patch) {
		if (patch == null) return "";
		if (hero.pos >= 0 && patch.label == labelOf(hero.pos)) return "所在区域：";
		return "邻近区域（" + (patch.minX + patch.maxX) / 2 + "," + (patch.minY + patch.maxY) / 2 + "）：";
	}

	private static int labelOf(int cell) {
		return cell >= 0 && cell < labelStamp.length && labelStamp[cell] == stamp ? label[cell] : 0;
	}

	private static String brief(String key, String fallback) {
		String desc = AiBriefs.get(key + ".desc");
		return desc == null ? fallback : desc;
	}

	private static String text(String raw) {
		if (raw == null) return "";
		String text = raw.replaceAll("\\s+", " ").trim();
		if (text.length() > MAX_TEXT) text = text.substring(0, MAX_TEXT) + "…";
		return text;
	}
}
