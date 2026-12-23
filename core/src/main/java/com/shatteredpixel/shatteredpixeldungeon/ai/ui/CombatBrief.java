package com.shatteredpixel.shatteredpixeldungeon.ai.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.ai.PlayerView;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;

import java.util.Map;

final class CombatBrief {
	private CombatBrief() {}
	static final String CLEAR = "直射未见遮挡";

	static void options(UiFrame frame, Hero hero, int bag, Map<Item, Integer> shortcuts) {
		Level level = Dungeon.level;
		boolean encounter = false;
		for (Mob mob : level.mobs) {
			if (PlayerView.visibleEnemy(hero, level, mob) && mob.alignment == Char.Alignment.ENEMY) {
				encounter = true;
				break;
			}
		}
		if (!encounter) return;
		frame.line("战斗备选（非自动执行）");
		for (Item item : hero.belongings) {
			if (!InventoryBrief.accessible(hero, item)) continue;
			String kind;
			if (item instanceof SpiritBow) kind = "远程射击，不消耗箭矢";
			else if (item instanceof MissileWeapon) kind = "远程投掷";
			else if (item instanceof Wand || item instanceof MagesStaff) kind = "施法，核对效果和充能";
			else if (item instanceof Waterskin || (item instanceof PotionOfHealing && item.isIdentified())) kind = "补给";
			else continue;
			Integer button = shortcuts.get(item);
			String route = button == null ? "点 " + bag + " 打开背包再选" : "点 " + button + " 快捷栏";
			frame.line(kind + "：" + route + " " + item.title());
		}
	}

	// 只借用弹道的几何路径。实际碰撞检测会查到不可见角色。
	static String lineOfFire(Hero hero, Level level, Mob target) {
		Ballistica ray = new Ballistica(hero.pos, target.pos, Ballistica.STOP_TARGET);
		for (int i = 1; i < ray.dist; i++) {
			int cell = ray.path.get(i);
			if (!level.heroFOV[cell] || !(level.visited[cell] || level.mapped[cell])) return "射线未看清";
			if (level.solid[cell] || !(level.passable[cell] || level.avoid[cell])) return "直射有地形遮挡";
			for (Mob other : level.mobs) {
				if (other.pos == cell && PlayerView.visibleEnemy(hero, level, other)) return "直射前方有角色";
			}
		}
		return CLEAR;
	}
}
