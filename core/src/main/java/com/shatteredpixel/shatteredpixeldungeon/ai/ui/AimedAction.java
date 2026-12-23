package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.ai.PlayerView;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;

/** 同一次输入内点击物品动作和可见目标。需要确认或另选落点时仍由玩家界面接管。 */
final class AimedAction {
	private AimedAction() {}

	static void offer(UiFrame frame, Item item, Button button) {
		Hero hero = Dungeon.hero;
		Level level = Dungeon.level;
		String verb = verb(item);
		if (verb == null || hero == null || level == null || !hero.ready
				|| GameScene.targeting() != null || !InventoryBrief.accessible(hero, item)) return;
		for (Mob enemy : level.mobs) {
			int cell = enemy.pos;
			if (!valid(hero, level, enemy, cell)) continue;
			frame.bind(enemy);
			frame.button("一键" + verb + " " + item.title() + " → " + enemy.name() + " "
					+ cell % level.width() + "," + cell / level.width(),
					() -> fire(hero, level, item, button, enemy, cell));
		}
	}

	/** 物品能一键瞄准时的动词；null 表示此刻没有可用的远程动作。 */
	static String verb(Item item) {
		if (item == null) return null;
		String action = item.defaultAction();
		if (item instanceof SpiritBow && SpiritBow.AC_SHOOT.equals(action)) return "射击";
		if (item instanceof MissileWeapon && Item.AC_THROW.equals(action)) return "投掷";
		if (Wand.AC_ZAP.equals(action) && (item instanceof Wand || item instanceof MagesStaff)) {
			Wand wand = item instanceof Wand ? (Wand) item : ((MagesStaff) item).wand();
			if (wand == null || wand instanceof WandOfWarding) return null;
			String status = item.status();
			if (status != null && status.startsWith("0/")) return null;
			return "施法";
		}
		return null;
	}

	/**
	 * 依次点击物品动作与目标格：第一次打开瞄准器，第二次才落在目标格上。
	 * 两次输入都提交成功才返回 true；任一步失效都由调用方交回决策权，不重放。
	 */
	static boolean fire(Hero hero, Level level, Item item, Button button, Mob enemy, int cell) {
		if (button == null || GameScene.targeting() != null || QuickSlotButton.targetingSlot != -1
				|| !valid(hero, level, enemy, cell) || !button.aiClick()) return false;
		// 默认选格会触发追击，只有刚打开的瞄准器可以接收第二次点击。
		if (GameScene.targeting() == null || GameScene.interfaceBlockingHero()
				|| !valid(hero, level, enemy, cell)) return false;
		GameScene.handleCell(cell);
		return true;
	}

	/** 目标身份、可见性、邻接与射线都按当前局面重算，不沿用旧快照。 */
	static boolean valid(Hero hero, Level level, Mob enemy, int cell) {
		return Dungeon.hero == hero && Dungeon.level == level && hero.ready && hero.isAlive()
				&& enemy.pos == cell && hero.pos != cell && enemy.alignment == Char.Alignment.ENEMY
				&& PlayerView.visibleEnemy(hero, level, enemy)
				&& CombatBrief.CLEAR.equals(CombatBrief.lineOfFire(hero, level, enemy));
	}
}
