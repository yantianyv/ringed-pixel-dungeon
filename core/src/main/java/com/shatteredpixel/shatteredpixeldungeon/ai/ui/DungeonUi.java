package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHero;
import com.watabou.noosa.Game;

import java.util.IdentityHashMap;

public final class DungeonUi {
	private DungeonUi() {}

	public static boolean describe(UiFrame f) {
		Hero hero = Dungeon.hero;
		// CellSelector.select 只在英雄就绪时接受输入。
		if (!hero.ready || GameScene.interfaceBlockingHero()) return false;
		CellSelector.Listener aim = GameScene.targeting();
		f.bind(hero);
		if (aim != null) {
			f.owner(aim);
			String prompt = aim.prompt();
			f.line(prompt == null ? "选择目标" : prompt);
			f.grid(GameScene::handleCell);
			f.button("取消", GameScene::cancelCellSelector);
			return true;
		}
		f.owner(Game.scene());
		f.line("地牢");
		f.grid(GameScene::handleCell);
		int bag = f.button("背包", () -> {
			if (!GameScene.cancel()) GameScene.show(new WndBag(hero.belongings.backpack));
		});
		f.button("查看天赋", () -> {
			WndHero window = new WndHero();
			window.select(1);
			GameScene.show(window);
		});
		Button wait = Toolbar.waitButton(), examine = Toolbar.examineButton();
		if (wait.active) {
			f.button("等待", wait::aiClick);
			f.button("休息", Toolbar::rest);
		}
		if (examine.active) {
			f.button("搜索", Toolbar::search);
			f.button("查看地格", examine::aiClick);
		}
		IdentityHashMap<Item, Integer> shortcuts = new IdentityHashMap<>();
		for (int i = 0; i < QuickSlot.SIZE; i++) {
			Button slot = QuickSlotButton.quickAction(i);
			Item item = Dungeon.quickslot.getItem(i);
			if (slot == null || !slot.active || !slot.visible || item == null
					|| !Dungeon.quickslot.isNonePlaceholder(i) || !hero.belongings.contains(item)) continue;
			f.bind(item);
			f.bind(slot);
			shortcuts.put(item, f.button("快捷栏 " + item.title(), slot::aiClick));
			if (QuickSlotButton.targetingSlot == -1) AimedAction.offer(f, item, slot);
		}
		CombatBrief.options(f, hero, bag, shortcuts);
		if (QuickSlotButton.targetingSlot == -1) {
			CombatTactics.offer(f);
			TravelTactics.offer(f);
			ItemShortcuts.offer(f);
		}
		TacticalInfo.append(f);
		RoomAdvice.append(f);
		return true;
	}
}
