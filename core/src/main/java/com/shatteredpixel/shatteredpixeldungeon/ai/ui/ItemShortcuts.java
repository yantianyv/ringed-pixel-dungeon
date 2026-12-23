package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventorySlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;

import java.util.ArrayList;
import java.util.List;

/**
 * 地牢界面的背包快捷：不用先点「背包」再逐帧找动作，一次回复就把常用物品操作走完。
 *
 * <p><b>只走真实界面：</b>依次打开真正的 {@link WndBag}（与该物品所在的背包页相同）、
 * 点它的 {@link InventorySlot#aiClick()} 打开 {@link WndUseItem}、再点其中由
 * {@code item.actions(hero)} 生成的那个按钮（按动作名取，{@link WndUseItem#actionButton(String)}）。
 * 需要选物时点选物背包里真正的目标槽；需要再选格时才调用 {@code GameScene.handleCell}。
 * 从不直接调用 {@code item.execute}，也不模拟指针。任何一步的窗口、物品、按钮或目标与预期
 * 不符就停在原处交回下一帧，不补点、不重放。</p>
 *
 * <p>四类入口：</p>
 * <ul>
 * <li>直接动作：食用、饮用、阅读、装备、卸下，以及其它常用默认动作（使用、点燃、施放……）。</li>
 * <li>远程一键瞄准：投掷、射击、施法类物品，对每个可见且直射无遮挡的敌人：
 * 点槽 → 点默认动作 → 瞄准器真的打开后才点该敌人所在格；若中途弹确认框则不点格子。</li>
 * <li>已鉴定的鉴定/升级卷轴：列出「卷轴 → 合适目标」组合：点槽 → 阅读 → 在选物背包里点目标。
 * 鉴定卷轴点完即生效；升级卷轴选完只会停在 {@link com.shatteredpixel.shatteredpixeldungeon.windows.WndUpgrade}
 * 确认窗，等下一步再确认。</li>
 * <li>组合数量有固定上限；排不下的卷轴目标仍可从「背包阅读」分步进入选物背包。</li>
 * </ul>
 */
final class ItemShortcuts {
	private ItemShortcuts() {}

	private static final int MAX_USABLE = 6;   //食用/饮用/阅读/使用等常用动作的按钮上限
	private static final int MAX_GEAR = 4;     //装备/卸下按钮上限（不与常用动作互相挤占）
	private static final int MAX_AIMED = 8;    //远程一键瞄准按钮总数
	private static final int MAX_COMBOS = 4;   //卷轴 × 目标组合总数
	private static final int PER_SCROLL = 3;   //同一个卷轴最多列几个目标
	private static final String HEAD = "背包快捷（真实的背包、物品与动作按钮；需选格或确认时先停在那里）";

	static void offer(UiFrame frame) {
		Hero hero = Dungeon.hero;
		Level level = Dungeon.level;
		if (hero == null || level == null || !hero.isAlive() || !hero.ready) return;
		if (GameScene.targeting() != null || QuickSlotButton.targetingSlot != -1) return;
		if (GameScene.interfaceBlockingHero()) return;

		boolean header = false;
		int usable = 0, gear = 0, aimed = 0, combos = 0;
		for (Item item : hero.belongings) {
			if (item == null || item instanceof Bag || !InventoryBrief.accessible(hero, item)) continue;
			if (holder(hero, item) == null) continue;
			boolean quick = inQuickBar(item);

			// 直接从背包做：食用、饮用、阅读、装备、卸下及其它常用默认动作。
			for (Action act : directActions(item, hero)) {
				if (act.gear ? gear >= MAX_GEAR : usable >= MAX_USABLE) continue;
				if (act.gear) gear++; else usable++;
				header = head(frame, header);
				frame.bind(hero);
				frame.bind(item);
				frame.button("背包" + act.verb + " " + item.title(),
						() -> direct(hero, level, item, act.action));
			}

			// 背包远程一键瞄准：对每个可见敌人一键完成「点槽 → 默认动作 → 点目标格」。
			// 快捷栏里的物品已由 DungeonUi 列的快捷栏按钮与 AimedAction 覆盖，不重复。
			String aim = AimedAction.verb(item);
			if (aim != null && !quick) {
				for (Mob enemy : level.mobs) {
					if (aimed >= MAX_AIMED) break;
					int cell = enemy.pos;
					if (!AimedAction.valid(hero, level, enemy, cell)) continue;
					header = head(frame, header);
					frame.bind(hero);
					frame.bind(item);
					frame.bind(enemy);
					frame.button("背包一键" + aim + " " + item.title() + " → " + enemy.name() + " "
							+ cell % level.width() + "," + cell / level.width(),
							() -> fire(hero, level, item, enemy, cell));
					aimed++;
				}
			}

			// 已鉴定的鉴定/升级卷轴：与合适目标配对，数量固定上限。
			String comboVerb = combinationVerb(item);
			if (comboVerb != null) {
				int per = 0;
				for (Item target : hero.belongings) {
					if (combos >= MAX_COMBOS || per >= PER_SCROLL) break;
					if (target == null || target == item || target instanceof Bag) continue;
					if (!InventoryBrief.accessible(hero, target)) continue;
					if (!suitable(item, target) || holder(hero, target) == null) continue;
					header = head(frame, header);
					frame.bind(hero);
					frame.bind(item);
					frame.bind(target);
					frame.button("背包" + comboVerb + " " + item.title() + " → " + target.title(),
							() -> combine(hero, level, item, target));
					combos++;
					per++;
				}
			}
		}
	}

	private static boolean head(UiFrame frame, boolean header) {
		if (header) return true;
		frame.line(HEAD);
		return true;
	}

	// ---------- 直接动作 ----------

	/** 点开物品 → 点该动作的原生按钮；之后一律交回下一帧。 */
	private static void direct(Hero hero, Level level, Item item, String action) {
		WndUseItem use = openUse(hero, level, item);
		if (use == null) return;
		Button button = actionButton(use, item, action);
		if (button == null) return;
		button.aiClick();
	}

	// ---------- 远程一键瞄准 ----------

	/**
	 * 点槽 → 点默认动作 → 只有瞄准器真的打开（GameScene.targeting() != null）且目标仍有效时，
	 * 才点目标格。中途弹出确认框、选物窗或没有进入瞄准态，都不再继续。
	 */
	private static void fire(Hero hero, Level level, Item item, Mob enemy, int cell) {
		if (!AimedAction.valid(hero, level, enemy, cell)) return;
		String action = item.defaultAction();
		if (action == null || !item.actions(hero).contains(action)) return;
		WndUseItem use = openUse(hero, level, item);
		if (use == null) return;
		Button button = actionButton(use, item, action);
		if (button == null) return;
		if (!AimedAction.valid(hero, level, enemy, cell)) return;
		if (!button.aiClick()) return;
		// 默认选格会触发追击；只有刚打开的瞄准器可以接收第二次点击。
		if (GameScene.targeting() == null || GameScene.interfaceBlockingHero()
				|| QuickSlotButton.targetingSlot != -1) return;
		if (!AimedAction.valid(hero, level, enemy, cell)) return;
		GameScene.handleCell(cell);
	}

	// ---------- 卷轴 × 目标 ----------

	/**
	 * 点卷轴槽 → 点「阅读」→ 在刚打开的选物背包里点这个目标的槽（必要时先点背包页签切页）。
	 * 鉴定卷轴到此生效；升级卷轴只会停在它自己的确认窗，等玩家/模型下一步点确认。
	 */
	private static void combine(Hero hero, Level level, Item scroll, Item target) {
		WndUseItem use = openUse(hero, level, scroll);
		if (use == null) return;
		Button read = actionButton(use, scroll, Scroll.AC_READ);
		if (read == null) return;
		if (!read.aiClick()) return;

		// 这一步之后应该出现卷轴自己的选物背包；否则（确认框、意外窗口等）不继续。
		WndBag picker = openBag();
		if (picker == null || picker.getSelector() == null) return;
		if (!InventoryBrief.accessible(hero, target)) return;
		if (!picker.getSelector().itemSelectable(target)) return;

		// 选物背包可以先切到目标所在的背包页；切页本身也是点真实的页签按钮。
		Bag home = holder(hero, target);
		if (home != null && picker.getBag() != home) {
			Button tab = tabFor(picker, home);
			if (tab == null || !tab.aiClick()) return;
			picker = openBag();
			if (picker == null || picker.getSelector() == null || picker.getBag() != home) return;
			if (!picker.getSelector().itemSelectable(target) || !InventoryBrief.accessible(hero, target)) return;
		}

		InventorySlot slot = findSlot(picker, target);
		if (slot == null || !slot.active) return;
		slot.aiClick();
	}

	private static String combinationVerb(Item item) {
		if (!item.isIdentified()) return null;
		if (item instanceof ScrollOfIdentify) return "鉴定";
		if (item instanceof ScrollOfUpgrade) return "升级";
		return null;
	}

	private static boolean suitable(Item scroll, Item target) {
		if (scroll instanceof ScrollOfIdentify) return !target.isIdentified();
		if (scroll instanceof ScrollOfUpgrade) return target.isUpgradable();
		return false;
	}

	// ---------- 公共路径 ----------

	/**
	 * 打开装着该物品的背包窗口、点它的槽位，返回刚打开的物品详情窗。
	 * 任何一步身份对不上、窗口变了都返回 null，不补点。
	 */
	private static WndUseItem openUse(Hero hero, Level level, Item item) {
		if (Dungeon.hero != hero || Dungeon.level != level || !hero.isAlive() || !hero.ready) return null;
		if (GameScene.targeting() != null || GameScene.interfaceBlockingHero()) return null;
		if (!InventoryBrief.accessible(hero, item)) return null;
		Bag home = holder(hero, item);
		if (home == null) return null;
		if (GameScene.cancel()) return null;
		GameScene.show(new WndBag(home));
		WndBag bag = openBag();
		if (bag == null || bag.getSelector() != null || bag.getBag() != home) return null;
		InventorySlot slot = findSlot(bag, item);
		if (slot == null || !slot.active) return null;
		if (!slot.aiClick()) return null;
		Window front = frontWindow();
		if (!(front instanceof WndUseItem)) return null;
		WndUseItem use = (WndUseItem) front;
		if (use.item != item || !use.active || !use.visible) return null;
		return use;
	}

	/** 详情窗里该动作的原生按钮；该动作此刻必须真在 {@code item.actions(hero)} 里且按钮可用。 */
	private static Button actionButton(WndUseItem use, Item item, String action) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || !hero.ready) return null;
		if (action == null || !item.actions(hero).contains(action)) return null;
		Button button = use.actionButton(action);
		if (button == null || !button.visible || !button.active) return null;
		return button;
	}

	/** 现在从背包里直接点一下能做的动作，最多两个：装备/卸下，和物品自己的默认动作。 */
	private static List<Action> directActions(Item item, Hero hero) {
		ArrayList<String> actions = item.actions(hero);
		List<Action> out = new ArrayList<>();
		// 物品自己的默认动作：食用、饮用、阅读、使用、点燃、施放……用原生的动作名做标签。
		String def = item.defaultAction();
		if (def != null && actions.contains(def)
				&& !EquipableItem.AC_EQUIP.equals(def) && !EquipableItem.AC_UNEQUIP.equals(def)
				&& !Item.AC_THROW.equals(def) && !Item.AC_DROP.equals(def)
				&& AimedAction.verb(item) == null) {             //远程瞄准类走「一键瞄准」
			out.add(new Action(item.actionName(def, hero), def, false));
		} else if (item instanceof Potion && actions.contains(Potion.AC_DRINK)) {
			//可投掷的药水默认动作是「选择」，这里直接给出它的原生「饮用」按钮。
			out.add(new Action(item.actionName(Potion.AC_DRINK, hero), Potion.AC_DRINK, false));
		}
		// 装备 / 卸下：EquipableItem 的原生动作，不看 defaultAction（不同职业/状态会变）。
		if (item instanceof EquipableItem) {
			if (item.isEquipped(hero) && actions.contains(EquipableItem.AC_UNEQUIP)) {
				out.add(new Action("卸下", EquipableItem.AC_UNEQUIP, true));
			} else if (!item.isEquipped(hero) && actions.contains(EquipableItem.AC_EQUIP)) {
				out.add(new Action("装备", EquipableItem.AC_EQUIP, true));
			}
		}
		return out;
	}

	/** 物品现在在哪个背包页：已装备的在任意页都看得到，其余必须找它真正的那个容器。 */
	private static Bag holder(Hero hero, Item item) {
		if (item == null) return null;
		if (item.isEquipped(hero)) return hero.belongings.backpack;
		if (item == hero.belongings.secondWep) return hero.belongings.backpack;
		for (Bag bag : hero.belongings.getBags()) {
			if (bag == item) continue;
			if (bag.items.contains(item)) return bag;
		}
		return null;
	}

	/** 快捷栏已经给出入口的物品（DungeonUi 会列快捷栏按钮与 AimedAction 一键瞄准）。 */
	private static boolean inQuickBar(Item item) {
		for (int i = 0; i < QuickSlot.SIZE; i++) {
			if (Dungeon.quickslot.getItem(i) != item || !Dungeon.quickslot.isNonePlaceholder(i)) continue;
			Button slot = QuickSlotButton.quickAction(i);
			if (slot != null && slot.active && slot.visible) return true;
		}
		return false;
	}

	/** 在背包窗口里找该背包页的未选页签按钮（真实的 BagTab）。 */
	private static Button tabFor(Group parent, Bag target) {
		for (Gizmo child : parent.childrenSnapshot()) {
			if (child == null || !child.visible || !child.exists) continue;
			if (child instanceof Button) {
				if (WndBag.tabBag((Button) child) == target && child.active) return (Button) child;
			} else if (child instanceof Group) {
				Button found = tabFor((Group) child, target);
				if (found != null) return found;
			}
		}
		return null;
	}

	private static WndBag openBag() {
		Gizmo[] children = Game.scene().childrenSnapshot();
		for (int i = children.length - 1; i >= 0; i--) {
			if (!(children[i] instanceof Window)) continue;
			Window window = (Window) children[i];
			if (!window.visible || !window.active) return null;
			return window instanceof WndBag ? (WndBag) window : null;
		}
		return null;
	}

	private static Window frontWindow() {
		Gizmo[] children = Game.scene().childrenSnapshot();
		for (int i = children.length - 1; i >= 0; i--) {
			if (!(children[i] instanceof Window)) continue;
			Window window = (Window) children[i];
			if (window.visible && window.active) return window;
		}
		return null;
	}

	/** 按界面上的真实顺序收集背包物品槽（槽位身份供点击时重认）。 */
	private static List<InventorySlot> slots(WndBag bag) {
		List<InventorySlot> out = new ArrayList<>();
		collect(bag, out);
		return out;
	}

	private static void collect(Group parent, List<InventorySlot> out) {
		for (Gizmo child : parent.childrenSnapshot()) {
			if (child == null || !child.visible || !child.exists) continue;
			if (child instanceof InventorySlot) {
				if (((InventorySlot) child).item() != null) out.add((InventorySlot) child);
			} else if (child instanceof Group) {
				collect((Group) child, out);
			}
		}
	}

	private static InventorySlot findSlot(WndBag bag, Item item) {
		for (InventorySlot slot : slots(bag)) {
			if (slot.item() == item && slot.active) return slot;
		}
		return null;
	}

	private static final class Action {
		final String verb, action;
		final boolean gear;

		Action(String verb, String action, boolean gear) {
			this.verb = verb;
			this.action = action;
			this.gear = gear;
		}
	}
}
