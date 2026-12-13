package com.shatteredpixel.shatteredpixeldungeon.debug;

import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hacked;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BigFatFish;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Brute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.api.Access;
import com.shatteredpixel.shatteredpixeldungeon.api.Action;
import com.shatteredpixel.shatteredpixeldungeon.api.Api;
import com.shatteredpixel.shatteredpixeldungeon.api.Command;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.PortableTerminal;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.GnosisEye;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.vault.VaultFinalRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.ChangesScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.WallOcclusionTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoBuff;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.utils.PathFinder;
import com.watabou.utils.RectF;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/**
 * 调试级命令表：越过游戏规则的能力，只在调试构建中注册。
 *
 * 与传输层无关——命令在这里写一遍，游戏内部直接调 {@link Api#execute}，
 * 外部经 {@link DebugServer} 走同一张表。
 */
public final class DebugActions {

	private static final String NO_HERO = "no hero";

	private DebugActions() {
	}

	/** 需要英雄在场的命令。 */
	private interface HeroAction {
		Object run(Hero hero, Command command) throws Exception;
	}

	public static void register() {
		registerScene();
		registerHero();
		registerCombat();
		registerHacker();
		registerItems();
		registerMap();
	}

	// ── 场景、存档与跨层 ──────────────────────────────────────────────

	private static void registerScene() {
		debug("msg", command -> {
			Class<?> cls = Class.forName(command.arg(0).startsWith("com.") ? command.arg(0)
					: "com.shatteredpixel.shatteredpixeldungeon." + command.arg(0));
			return Messages.get(cls, command.arg(1));
		});

		debug("windows", command -> {
			StringBuilder sb = new StringBuilder();
			if (Game.scene() == null) return "no windows";
			try {
				Field f = Group.class.getDeclaredField("members");
				f.setAccessible(true);
				List<Gizmo> members = new ArrayList<>();
				for (Object o : (List<?>) f.get(Game.scene())) members.add((Gizmo) o);
				for (Gizmo g : members) sb.append(g.getClass().getSimpleName()).append('\n');
			} catch (Exception e) {
				return "windows failed: " + e;
			}
			return sb.length() == 0 ? "no windows" : sb.toString();
		});

		debug("loadslot", command -> {
			int slot = command.intArg(0);
			if (GamesInProgress.check(slot) == null) return "slot " + slot + " empty or invalid";
			GamesInProgress.curSlot = slot;
			Dungeon.hero = null;
			Dungeon.daily = Dungeon.dailyReplay = false;
			ActionIndicator.clearAction();
			InterlevelScene.mode = InterlevelScene.Mode.CONTINUE;
			ShatteredPixelDungeon.switchScene(InterlevelScene.class);
			return "loading slot " + slot;
		});

		debug("newgame", command -> {
			//开一局干净的新游戏并写进指定槽位，测试存档不该依赖手工打出来的那份
			int slot = command.intArg(0, 8);
			HeroClass cls;
			try {
				cls = HeroClass.valueOf(command.arg(1, "hacker").toUpperCase(Locale.ROOT));
			} catch (IllegalArgumentException e) {
				return "unknown class: " + command.arg(1, "");
			}
			GamesInProgress.selectedClass = cls;
			GamesInProgress.randomizedClass = false;
			GamesInProgress.curSlot = slot;
			Dungeon.hero = null;
			Dungeon.daily = Dungeon.dailyReplay = false;
			Dungeon.initSeed();
			ActionIndicator.clearAction();
			InterlevelScene.mode = InterlevelScene.Mode.DESCEND;
			com.watabou.noosa.Game.switchScene(InterlevelScene.class);
			return "new " + cls + " -> slot " + slot;
		});

		debug("scene", command -> {
			if (Game.scene() == null) return "no scene";
			String name = Game.scene().getClass().getName();
			if (Game.scene() instanceof ChangesScene) name += " tab=" + ChangesScene.changesSelected;
			return name;
		});

		debug("save", command -> {
			Dungeon.saveAll();
			return "saved";
		});

		debug("transition", command -> {
			Dungeon.depth = command.intArg(0);
			Dungeon.branch = command.intArg(1);
			Level level = Dungeon.newLevel();
			ShatteredPixelDungeon.switchNoFade(GameScene.class, new Game.SceneChangeCallback() {
				@Override
				public void beforeCreate() {
				}

				@Override
				public void afterCreate() {
					Dungeon.switchLevel(level, -1);
				}
			});
			return "depth=" + Dungeon.depth + " branch=" + Dungeon.branch
					+ " level=" + Dungeon.level.getClass().getSimpleName();
		});

		debug("trans", command -> {
			StringBuilder sb = new StringBuilder();
			for (LevelTransition t : Dungeon.level.transitions) {
				sb.append(t.type).append(" cell=").append(t.cell())
						.append(" ->depth=").append(t.destDepth)
						.append(" branch=").append(t.destBranch).append('\n');
			}
			return sb.toString();
		});

		debug("enter", command -> {
			LevelTransition t = Dungeon.level.getTransition(command.intArg(0));
			if (t == null) return "no transition at cell";
			Dungeon.level.activateTransition(Dungeon.hero, t);
			return "entering " + t.type + " -> " + t.destDepth + ":" + t.destBranch;
		});
	}

	// ── 角色状态 ─────────────────────────────────────────────────────

	private static void registerHero() {
		debug("state", command -> DebugState.serialize());

		debug("caps", command -> "access=" + Api.ceiling()
				+ " commands=" + Api.commands().size()
				+ " [" + String.join(" ", Api.commands()) + "]");

		hero("hp", (hero, command) -> {
			hero.HP = command.intArg(0);
			return "hero hp=" + hero.HP + " ht=" + hero.HT;
		});

		hero("pos", (hero, command) -> {
			hero.pos = command.intArg(0);
			Dungeon.observe();
			//补上移动结算，让金库 processHeroStep 等步进逻辑随传送触发
			Dungeon.level.occupyCell(hero);
			return "hero pos=" + hero.pos;
		});

		hero("wait", (hero, command) -> {
			int turns = command.intArg(0);
			for (int i = 0; i < turns; i++) hero.spendAndNext(1f);
			return "waited=" + turns;
		});

		hero("step", (hero, command) -> {
			//走一格并把 previousPos 报出来：验证 Char.move 里那半行赋值没再丢
			int dir = command.intArg(0, 2);
			int before = hero.pos;
			if (dir >= 0 && dir < PathFinder.NEIGHBOURS8.length) {
				hero.move(before + PathFinder.NEIGHBOURS8[dir], true);
			}
			return "moved=" + (hero.pos != before) + " pos=" + hero.pos
					+ " previousPos=" + hero.previousPos();
		});

		hero("satiety", (hero, command) -> {
			Hunger hunger = hero.buff(Hunger.class);
			if (hunger == null) return "no hunger buff";
			hunger.setHunger(Hunger.STARVING - command.floatArg(0));
			return "satiety=" + hunger.full();
		});

		hero("talent", (hero, command) -> {
			Talent talent = Talent.valueOf(command.arg(0));
			int points = command.intArg(1);
			boolean found = false;
			for (int i = 0; i < hero.talents.size(); i++) {
				if (hero.talents.get(i).containsKey(talent)) {
					hero.talents.get(i).put(talent, points);
					found = true;
				}
			}
			//别的职业的天赋本不在表里，测试时插到 T1，好验证依赖它的逻辑
			if (!found && !hero.talents.isEmpty()) {
				hero.talents.get(0).put(talent, points);
			}
			return "talent " + command.arg(0) + "=" + hero.pointsInTalent(talent);
		});

		hero("install", (hero, command) -> {
			int points = command.intArg(0);
			LinkedHashMap<Talent, Integer> tier = hero.talents.get(2);
			if (points == 0) tier.remove(Talent.SKILL_INSTALL);
			else tier.put(Talent.SKILL_INSTALL, points);
			return "install=" + hero.pointsInTalent(Talent.SKILL_INSTALL);
		});

		hero("shield", (hero, command) -> {
			Buff.affect(hero, Barrier.class).setShield(command.intArg(0));
			return "shield=" + hero.shielding();
		});

		hero("takehit", (hero, command) -> {
			//走完整的伤害管线（含护盾吸收），用来验证 ShieldBuff 里的天赋钩子
			hero.damage(command.intArg(0), new Object());
			return "hp=" + hero.HP + " shield=" + hero.shielding()
					+ " provoked=" + (hero.buff(Talent.ProvokedAngerTracker.class) != null);
		});

		hero("shieldhit", (hero, command) -> {
			//直接走护盾吸收，绕开减伤/戒指上限，用来稳定验证护盾破时的钩子
			int left = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff
					.processDamage(hero, command.intArg(0), new Object());
			return "left=" + left + " shield=" + hero.shielding()
					+ " provoked=" + (hero.buff(Talent.ProvokedAngerTracker.class) != null);
		});

		hero("buffs", (hero, command) -> {
			StringBuilder sb = new StringBuilder();
			for (Buff b : hero.buffs()) {
				String desc = b.desc().replace('\n', ' ');
				if (desc.length() > 40) desc = desc.substring(0, 40);
				sb.append(b.getClass().getSimpleName()).append(" icon=").append(b.icon())
						.append(" name=").append(b.name())
						.append(" desc=").append(desc).append('\n');
			}
			return sb.toString();
		});

		hero("buff", (hero, command) -> {
			Class<?> cls = Class.forName("com.shatteredpixel.shatteredpixeldungeon.actors.buffs."
					+ command.arg(0));
			Buff.affect(hero, cls.asSubclass(Buff.class));
			return "buff " + command.arg(0) + " attached";
		});

		hero("clearbuffs", (hero, command) -> {
			for (Buff b : hero.buffs().toArray(new Buff[0])) b.detach();
			return "buffs cleared";
		});

		hero("infobuff", (hero, command) -> {
			for (Buff b : hero.buffs()) {
				if (b.getClass().getSimpleName().equalsIgnoreCase(command.arg(0))) {
					GameScene.show(new WndInfoBuff(b));
					return "opened " + b.getClass().getSimpleName() + " icon=" + b.icon();
				}
			}
			return "no such buff";
		});

		hero("bufficon", (hero, command) -> {
			for (Buff b : hero.buffs()) {
				if (b.getClass().getSimpleName().equalsIgnoreCase(command.arg(0))) {
					BuffIcon icon = new BuffIcon(b, true);
					RectF frame = icon.frame();
					return "icon=" + b.icon()
							+ " rect=" + (frame == null ? "null"
									: (frame.left + "," + frame.top + "," + frame.width() + "x" + frame.height()))
							+ " texture=" + icon.texture.width + "x" + icon.texture.height
							+ " size=" + icon.width() + "x" + icon.height();
				}
			}
			return "no such buff";
		});

		hero("qs", (hero, command) -> {
			Field slotField = QuickSlotButton.class.getDeclaredField("targetingSlot");
			slotField.setAccessible(true);
			Field targetField = QuickSlotButton.class.getDeclaredField("lastTarget");
			targetField.setAccessible(true);
			Object last = targetField.get(null);
			return "targetingSlot=" + slotField.get(null) + " lastTarget=" + (last == null ? "null" : "set");
		});
	}

	// ── 战斗与怪物 ───────────────────────────────────────────────────

	private static void registerCombat() {
		hero("spawn", (hero, command) -> {
			Mob mob = spawnMob(command.arg(0, "bat"));
			mob.pos = command.has(1) ? command.intArg(1) : spawnCell(hero.pos);
			GameScene.add(mob, 1f);
			Dungeon.level.occupyCell(mob);
			return mob.getClass().getSimpleName() + " id=" + mob.id() + " pos=" + mob.pos;
		});

		hero("fish", (hero, command) -> {
			BigFatFish fish = new BigFatFish();
			fish.setupFor(hero);
			fish.pos = command.has(0) ? command.intArg(0) : spawnCell(hero.pos);
			GameScene.add(fish, 1f);
			Dungeon.level.occupyCell(fish);
			return "fish id=" + fish.id() + " pos=" + fish.pos + " hp=" + fish.HP;
		});

		debug("ghouls", command -> {
			if (Dungeon.level == null) return "no level";
			StringBuilder sb = new StringBuilder();
			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (!(mob instanceof Ghoul)) continue;
				Ghoul g = (Ghoul) mob;
				sb.append("id=").append(g.id())
						.append(" pos=").append(g.pos)
						.append(" hp=").append(g.HP).append("/").append(g.HT)
						.append(" state=").append(g.state)
						.append(" downed=").append(g.downedTimes())
						.append(" esc=").append(escapesLeft(g))
						.append(" partner=").append(g.partnerId())
						.append(" canPair=").append(g.canPair());
				for (Ghoul.GhoulLifeLink link : g.buffs(Ghoul.GhoulLifeLink.class)) {
					sb.append(" link[pos=").append(link.targetPos())
							.append(",left=").append(link.turnsLeft())
							.append(",downed=").append(link.downedTimes())
							.append(",esc=").append(link.escapesLeft())
							.append(",st=").append(link.stateName()).append("]");
				}
				sb.append('|');
			}
			return sb.length() == 0 ? "no ghoul" : sb.toString();
		});

		hero("rings", (hero, command) -> {
			StringBuilder sb = new StringBuilder();
			for (com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring r
					: hero.belongings.getEquippedRings()) {
				sb.append(r.getClass().getSimpleName())
						.append(" lvl=").append(r.buffedLvl())
						.append(" eff=").append(r.efficiency())
						.append('|');
			}
			sb.append("defenderMul=")
					.append(com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfDefender.damageMultiplier(hero));
			return sb.toString();
		});

		hero("mobhp", (hero, command) -> {
			Char mob = charById(command.intArg(0));
			mob.HP = command.intArg(1);
			return "hp=" + mob.HP + " ht=" + mob.HT;
		});

		hero("mobpos", (hero, command) -> {
			Char mob = charById(command.intArg(0));
			mob.pos = command.intArg(1);
			return "pos=" + mob.pos;
		});

		hero("damage", (hero, command) -> {
			Char mob = charById(command.intArg(0));
			if (mob == null) {
				return "no actor id=" + command.intArg(0);
			}
			mob.damage(command.intArg(1), hero);
			return "hp=" + mob.HP + " alive=" + mob.isAlive();
		});

		hero("hacked", (hero, command) -> {
			Char mob = charById(command.intArg(0));
			Hacked hacked = mob.buff(Hacked.class);
			if (hacked == null) hacked = new Hacked();
			hacked.attachTo(mob);
			hacked.addLayers(command.intArg(1));
			return "layers=" + hacked.layers + " hp=" + mob.HP + " ht=" + mob.HT;
		});

		hero("attack", (hero, command) -> {
			Char mob = charById(command.intArg(0));
			hero.attack(mob);
			return "target hp=" + mob.HP + " alive=" + mob.isAlive();
		});

		hero("notice", (hero, command) -> {
			Mob mob = (Mob) charById(command.intArg(0));
			mob.notice();
			return "noticed=" + mob.id();
		});

		hero("interact", (hero, command) -> {
			Char ch = charById(command.intArg(0));
			if (ch instanceof Mob) ((Mob) ch).interact(hero);
			return "interact " + ch.id();
		});
	}

	// ── 骇客与便携终端 ───────────────────────────────────────────────

	private static void registerHacker() {
		hero("tokens", (hero, command) -> {
			PortableTerminal terminal = terminal(hero);
			int value = command.intArg(0);
			terminal.addTokens(value - terminal.tokens());
			return "tokens=" + terminal.tokens();
		});

		hero("heat", (hero, command) -> {
			setField(terminal(hero), "temperature", command.floatArg(0));
			return "heat=" + getField(terminal(hero), "temperature");
		});

		hero("cd", (hero, command) -> {
			setField(terminal(hero), "fishRespawnCd", command.intArg(0));
			return "cd=" + getField(terminal(hero), "fishRespawnCd");
		});

		hero("eye", (hero, command) -> {
			GnosisEye eye = hero.belongings.getItem(GnosisEye.class);
			if (eye == null) return "no gnosis eye";
			eye.setEnergy(command.floatArg(0));
			return "energy=" + eye.energy() + " full=" + eye.isFull();
		});
	}

	// ── 物品与背包 ───────────────────────────────────────────────────

	private static void registerItems() {
		hero("bag", (hero, command) -> {
			//每件物品的贴图索引与角标索引，用于核对图集帧是否对得上
			StringBuilder sb = new StringBuilder();
			for (Item item : hero.belongings) {
				if (sb.length() > 0) sb.append('\n');
				sb.append(item.getClass().getSimpleName())
						.append(" image=").append(item.image)
						.append(" icon=").append(item.icon)
						.append(" known=").append(item.isIdentified())
						.append(" name=").append(item.name());
			}
			return sb.length() == 0 ? "empty" : sb.toString();
		});

		hero("give", (hero, command) -> {
			Item item = newItem(command.arg(0));
			int quantity = command.intArg(1, 1);
			if (quantity > 1) item.quantity(quantity);
			if (!item.collect(hero.belongings.backpack)) return "collect failed";
			return "gave " + item.name() + " x" + item.quantity();
		});

		hero("idall", (hero, command) -> {
			//鉴定背包里的一切，方便看图标角标
			int n = 0;
			for (Item item : hero.belongings) {
				if (!item.isIdentified()) {
					item.identify();
					n++;
				}
			}
			return "identified " + n;
		});

		hero("use", (hero, command) -> {
			Item proto = newItem(command.arg(0));
			Item item = hero.belongings.getItem(proto.getClass());
			if (item == null) return "not in inventory";
			item.execute(hero, item.defaultAction());
			return "used " + command.arg(0);
		});

		hero("ringlevel", (hero, command) -> {
			Item proto = newItem(command.arg(0));
			Item item = hero.belongings.getItem(proto.getClass());
			if (item == null) return "not in inventory";
			item.level(command.intArg(1, 0));
			if (command.has(2)) item.cursed = command.intArg(2) == 1;
			item.levelKnown = true;
			item.identify();
			return "level=" + item.level() + " cursed=" + item.cursed;
		});

		hero("info", (hero, command) -> {
			Item proto = newItem(command.arg(0));
			Item item = hero.belongings.getItem(proto.getClass());
			if (item == null) return "not in inventory";
			String extra = "";
			if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring) {
				com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring r =
						(com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring) item;
				extra = " | cursed=" + r.cursed + " level=" + r.level() + " buffedLvl=" + r.buffedLvl()
						+ " soloBonus=" + r.soloBonus() + " soloBuffedBonus=" + r.soloBuffedBonus();
			}
			return "name=" + item.name() + extra + " | info=" + item.info();
		});

		hero("clotting", (hero, command) -> {
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TrueShield s =
					hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TrueShield.class);
			return "hp=" + hero.HP + "/" + hero.HT
					+ " shield=" + (s == null ? 0 : s.shielding())
					+ " cap=" + com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfBloodmagic.shieldCap(hero)
					+ " interval=" + com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfBloodmagic.interval(hero)
					+ " shielding=" + hero.shielding();
		});

		hero("equip", (hero, command) -> {
			Item proto = newItem(command.arg(0));
			Item item = hero.belongings.getItem(proto.getClass());
			if (item == null) return "not in inventory";
			item.execute(hero, item.isEquipped(hero)
					? com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem.AC_UNEQUIP
					: com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem.AC_EQUIP);
			return "equip -> " + item.name();
		});
	}

	// ── 地图、图层与任务 ─────────────────────────────────────────────

	private static void registerMap() {
		debug("occ", command -> {
			GameScene.setOcclusionVisible(!"0".equals(command.arg(0, "1")));
			return "occlusion 图层 " + (GameScene.isOcclusionVisible() ? "on" : "off");
		});

		debug("occscan", command -> {
			WallOcclusionTilemap.clampedCells = 0;
			GameScene.updateMap();
			return "occ 无阴影格(越界兜底)=" + WallOcclusionTilemap.clampedCells;
		});

		debug("cellmark", command -> {
			int cell = command.intArg(0, Dungeon.hero.pos);
			GameScene.targetedCell(cell, 10f);
			return "targeted cell at " + cell + ", total=" + TargetedCell.cells.valueList().size();
		});

		debug("cells", command -> {
			StringBuilder sb = new StringBuilder("count=" + TargetedCell.cells.valueList().size());
			for (TargetedCell cell : TargetedCell.cells.valueList()) {
				sb.append(" pos=").append(cell.pos);
			}
			return sb.toString();
		});

		debug("layers", command -> {
			GameScene scene = (GameScene) Game.scene();
			return "level: tiles=" + Dungeon.level.customTiles.size()
					+ " terrain=" + Dungeon.level.customTerrain.size()
					+ " walls=" + Dungeon.level.customWalls.size()
					+ " | scene: tiles=" + scene.customTilesCount()
					+ " terrain=" + scene.customTerrainCount()
					+ " walls=" + scene.customWallsCount();
		});

		debug("rooms", command -> {
			StringBuilder sb = new StringBuilder();
			int width = Dungeon.level.width();
			sb.append("width=").append(width).append('\n');
			if (Dungeon.level instanceof RegularLevel) {
				for (Room r : ((RegularLevel) Dungeon.level).rooms()) {
					if (!(r instanceof VaultFinalRoom)) continue;
					VaultFinalRoom finalRoom = (VaultFinalRoom) r;
					sb.append("FINAL rect=").append(r.left).append(',').append(r.top)
							.append('-').append(r.right).append(',').append(r.bottom).append('\n');
					if (finalRoom.entryDoor != null) {
						sb.append("entryDoor=").append(finalRoom.entryDoor.x).append(',').append(finalRoom.entryDoor.y)
								.append(" cell=").append(finalRoom.entryDoor.x + finalRoom.entryDoor.y * width).append('\n');
					}
					if (finalRoom.lockedDoor != null) {
						sb.append("lockedDoor=").append(finalRoom.lockedDoor.x).append(',').append(finalRoom.lockedDoor.y)
								.append(" cell=").append(finalRoom.lockedDoor.x + finalRoom.lockedDoor.y * width).append('\n');
					}
					for (Room neighbour : r.connected.keySet()) {
						Room.Door door = r.connected.get(neighbour);
						sb.append("conn ").append(neighbour.getClass().getSimpleName())
								.append(" door=").append(door.x).append(',').append(door.y)
								.append(" cell=").append(door.x + door.y * width).append('\n');
					}
				}
			}
			if (!sb.toString().contains("FINAL")) sb.append("no final room");
			return sb.toString();
		});

		debug("imp", command -> {
			Class<?> quest = Class.forName("com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp$Quest");
			switch (command.arg(0, "given").toLowerCase(Locale.ROOT)) {
				case "given":
					setStatic(quest, "given", true);
					setStatic(quest, "completed", false);
					setStatic(quest, "oldQuest", false);
					return "imp quest given";
				case "complete":
					setStatic(quest, "completed", true);
					return "imp quest completed";
				default:
					return "usage: imp given|complete";
			}
		});

		hero("vaultenter", (hero, command) -> {
			//与 CityLevel 进入金库弹窗确认后的代码路径一致
			LevelTransition transition = Dungeon.level.getTransition(LevelTransition.Type.BRANCH_EXIT);
			if (transition == null) return "no BRANCH_EXIT transition";
			hero.live();
			hero.HP = hero.HT;
			Item crystal = hero.belongings.getItem(EscapeCrystal.class);
			if (crystal == null) crystal = new EscapeCrystal();
			else crystal.detachAll(hero.belongings.backpack);
			Field stored = crystal.getClass().getField("storedItems");
			if (stored.get(crystal) == null) {
				crystal.getClass().getMethod("storeHeroBelongings", Hero.class).invoke(crystal, hero);
			}
			crystal.collect();
			hero.belongings.armor = new ClothArmor();
			hero.belongings.armor.identify();
			hero.updateHT(false);
			//跳过 CityLevel 的确认弹窗，直接走 Level.activateTransition 的转场
			Dungeon.level.beforeTransition();
			InterlevelScene.curTransition = transition;
			InterlevelScene.mode = InterlevelScene.Mode.DESCEND;
			Game.switchScene(InterlevelScene.class);
			return "vault entering";
		});

		hero("leavevault", (hero, command) -> {
			//与 EscapeCrystal 离场确认后的代码路径一致（保留物为空，分数走满档）
			Item crystal = null;
			for (Item item : hero.belongings.backpack.items) {
				if (item instanceof EscapeCrystal) {
					crystal = item;
					break;
				}
			}
			if (crystal == null) return "no escape crystal";
			Method leave = crystal.getClass().getDeclaredMethod("leaveVault", Item.class, int.class);
			leave.setAccessible(true);
			leave.invoke(crystal, (Object) null, 2000);
			return "leaving vault";
		});

		hero("dooropen", (hero, command) -> {
			//与 VaultTokenDoor 打开确认后的代码路径一致
			Char door = charById(command.intArg(0));
			if (!(door instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultTokenDoor)) {
				return "not a token door";
			}
			DwarfToken tokens = hero.belongings.getItem(DwarfToken.class);
			if (tokens == null) return "no tokens";
			door.sprite.operate(door.pos);
			GLog.p("token door unlocked (debug)");
			door.destroy();
			Level.set(door.pos, Terrain.DOOR);
			GameScene.updateMap(door.pos);
			ScrollOfMagicMapping.discover(door.pos);
			door.sprite.killAndErase();
			tokens.detachAll(hero.belongings.backpack);
			DwarfToken left = hero.belongings.getItem(DwarfToken.class);
			return "door open, tokens left=" + (left == null ? 0 : left.quantity());
		});
	}

	// ── 注册与通用助手 ───────────────────────────────────────────────

	private static void debug(String name, Action action) {
		Api.register(Access.DEBUG, name, action);
	}

	private static void hero(String name, HeroAction action) {
		Api.register(Access.DEBUG, name, command -> {
			Hero hero = Dungeon.hero;
			if (hero == null) return NO_HERO;
			return action.run(hero, command);
		});
	}

	private static void setStatic(Class<?> owner, String name, boolean value) throws Exception {
		Field field = owner.getDeclaredField(name);
		field.setAccessible(true);
		field.setBoolean(null, value);
	}

	private static Item newItem(String name) throws Exception {
		String[] prefixes = {"", "quest.", "keys.", "scrolls.", "potions.", "rings.",
				"rings.specialrings.", "artifacts.", "weapon.", "weapon.melee.", "weapon.missiles.",
				"armor.", "armor.glyphs.", "food.", "wands.", "stones.", "spells.",
				"trinkets.", "jewels.", "bags."};
		for (String prefix : prefixes) {
			try {
				return (Item) Class.forName("com.shatteredpixel.shatteredpixeldungeon.items." + prefix + name)
						.getDeclaredConstructor().newInstance();
			} catch (ClassNotFoundException ignored) {
			}
		}
		throw new IllegalArgumentException("unknown item: " + name);
	}

	private static Mob spawnMob(String name) {
		switch (name.toLowerCase(Locale.ROOT)) {
			case "rat": return new Rat();
			case "brute": return new Brute();
			case "goo": return new Goo();
			case "tengu": return new Tengu();
			case "dm300": return new DM300();
			case "king": return new DwarfKing();
			case "yog": return new YogDzewa();
			case "elemental": return new Elemental.FireElemental();
			case "vaultboss": return new VaultBossElemental();
			case "ghoul": return new Ghoul();
			case "dkghoul": return new DwarfKing.DKGhoul();
			default: return new Bat();
		}
	}

	private static int spawnCell(int near) {
		for (int offset : PathFinder.NEIGHBOURS8) {
			int cell = near + offset;
			if (cell >= 0 && cell < Dungeon.level.length()
					&& Dungeon.level.passable[cell] && Actor.findChar(cell) == null) {
				return cell;
			}
		}
		return near;
	}

	private static Char charById(int id) {
		return (Char) Actor.findById(id);
	}

	private static PortableTerminal terminal(Hero hero) {
		return hero.belongings.getItem(PortableTerminal.class);
	}

	private static void setField(Object target, String name, Object value) throws Exception {
		Field field = target.getClass().getDeclaredField(name);
		field.setAccessible(true);
		field.set(target, value);
	}

	/** 残血逃跑还剩几次（字段在 Mob 里，调试侧只读）。 */
	private static int escapesLeft(Mob mob) {
		Class<?> type = mob.getClass();
		while (type != null) {
			try {
				Field field = type.getDeclaredField("num_of_escape");
				field.setAccessible(true);
				return (int) field.get(mob);
			} catch (NoSuchFieldException ignored) {
				type = type.getSuperclass();
			} catch (Exception e) {
				return -1;
			}
		}
		return -1;
	}

	private static Object getField(Object target, String name) throws Exception {
		Field field = target.getClass().getDeclaredField(name);
		field.setAccessible(true);
		return field.get(target);
	}

}
