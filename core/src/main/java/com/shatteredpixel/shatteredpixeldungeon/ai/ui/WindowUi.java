package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventorySlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBlacksmith;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndImpOld;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSadGhost;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndWandmaker;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHero;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoTalent;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoCell;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoBuff;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseAbility;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseSubclass;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndClericSpells;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;

/** 只读取最前面的窗口。控件按场景树顺序编号，不靠坐标或反射定位。 */
public final class WindowUi {
	private WindowUi() {}

	public static boolean describe(UiFrame frame) {
		Gizmo[] children = Game.scene().childrenSnapshot();
		for (int i = children.length - 1; i >= 0; i--) {
			if (!(children[i] instanceof Window)) continue;
			Window window = (Window) children[i];
			frame.owner(window);
			if (!window.visible || !window.active || !(window instanceof WndBag
					|| window instanceof WndInfoItem || window instanceof WndOptions
					|| window instanceof WndSadGhost || window instanceof WndWandmaker || window instanceof WndImpOld
					|| window instanceof WndBlacksmith || window instanceof WndBlacksmith.WndReforge
					|| window instanceof WndBlacksmith.WndSmith
					|| window instanceof WndHero || window instanceof WndInfoTalent
					|| window instanceof WndInfoCell || window instanceof WndInfoBuff
					|| window instanceof WndChooseAbility || window instanceof WndChooseSubclass
					|| window instanceof WndClericSpells || window instanceof WndUpgrade
					|| window instanceof WndMessage || window instanceof WndTitledMessage)) {
				frame.blocked(window.getClass().getName());
				return true;
			}
			boolean bag = window instanceof WndBag;
			frame.line(bag ? "背包" : window instanceof WndHero ? "天赋" : "窗口");
			read(frame, window, bag, true);
			if (!(window instanceof WndBlacksmith.WndSmith)) {
				frame.button(bag && ((WndBag) window).getSelector() != null ? "取消选择" : "返回", window::onBackPressed);
			}
			return true;
		}
		return false;
	}

	private static void read(UiFrame frame, Group parent, boolean bag, boolean enabled) {
		for (Gizmo child : parent.childrenSnapshot()) {
			if (child == null || !child.visible || !child.exists) continue;
			boolean active = enabled && child.active;
			if (child instanceof RenderedTextBlock) {
				String text = ((RenderedTextBlock) child).text();
				if (text != null && !text.trim().isEmpty()) frame.line(text);
			} else if (child instanceof Button) {
				Button button = (Button) child;
				String label = null;
				if (bag && button instanceof InventorySlot) {
					Item item = ((InventorySlot) button).item();
					if (item == null || item instanceof WndBag.Placeholder) continue;
					frame.bind(item);
					label = (item.isEquipped(Dungeon.hero) ? "已装备 " : "")
							+ (item.visiblyCursed() ? "诅咒 " : "") + item.title();
				} else if (parent instanceof ItemButton && button == ((ItemButton) parent).slot()) {
					Item item = ((ItemButton) parent).item();
					frame.bind(item);
					label = item == null ? "选择物品" : item.title();
				} else if (button instanceof TalentButton) {
					label = button.aiTooltip();
				} else if (button instanceof WndClericSpells.SpellButton) {
					WndClericSpells.SpellButton spell = (WndClericSpells.SpellButton) button;
					label = spell.spellName();
					active &= spell.selectable();
				} else if (button instanceof IconButton && parent instanceof WndClericSpells) {
					label = "切换施法与说明";
				} else if (button instanceof IconButton
						&& (parent instanceof WndChooseAbility || parent instanceof WndChooseSubclass)) {
					label = button.aiTooltip();
					if (label == null) label = "上一项详情";
				} else if (button instanceof StyledButton) {
					label = ((StyledButton) button).text();
				} else if (bag) {
					Bag tab = WndBag.tabBag(button);
					if (tab != null) label = "切换到" + tab.name();
				}
				if (label == null || label.trim().isEmpty()) continue;
				if (active) {
					frame.bind(button);
					frame.button(label, button::aiClick);
					if (parent instanceof WndUseItem && button == ((WndUseItem) parent).primaryAction) {
						AimedAction.offer(frame, ((WndUseItem) parent).item, button);
					}
				} else frame.line(label + "（不可用）");
			} else if (child instanceof Group) {
				read(frame, (Group) child, bag, active);
			}
		}
	}
}
