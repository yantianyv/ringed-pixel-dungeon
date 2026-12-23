package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;

/** 与背包格和物品详情窗共用展示文本，不通过物品类型推断未鉴定属性。 */
final class InventoryBrief {
	private InventoryBrief() {}

	static boolean accessible(Hero hero, Item item) {
		return item != null && item.quantity() > 0
				&& (!hero.belongings.lostInventory() || item.keptThroughLostInventory());
	}

	static void prepend(UiFrame frame, Hero hero) {
		StringBuilder list = new StringBuilder("随身物品（仅供参考，不是按钮）\n");
		for (Item item : hero.belongings) {
			if (!accessible(hero, item)) continue;
			frame.bind(item);
			list.append("• ");
			if (item.isEquipped(hero)) list.append("已装备 ");
			if (item.visiblyCursed()) list.append("诅咒 ");
			list.append(item.title());
			String status = item.status();
			if (status != null && !status.isEmpty()) list.append(" [").append(status).append(']');
			list.append('：').append(describe(item)).append('\n');
		}
		frame.prepend(list.append("当前界面\n").toString());
	}

	/**
	 * 已鉴定且身份公开的物品用 assets/ai 的短说明；未鉴定、伪装或缺键时原样走原生 info()。
	 * 短说明只替代描述正文，标题、状态、装备与诅咒标记仍由上面的行提供，避免整段重复。
	 */
	private static String describe(Item item) {
		String brief = AiBriefs.item(item);
		return brief != null ? brief : paper(item);
	}

	/** 原生物品说明（含自定义备注、诅咒/附魔等动态段落），文盲挑战由 Item.info() 自己处理。 */
	private static String paper(Item item) {
		String info = item.info();
		return info != null ? info : "";
	}
}
