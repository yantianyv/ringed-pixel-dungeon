package com.shatteredpixel.shatteredpixeldungeon.items.rings;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TrueShield;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 血魔之戒：血量高于三分之一时，持续把生命凝成真实护盾。
 * 停手线压在所有低血量判据之下，让受伤增益、战技门槛、缺失血量倍率同时成立。
 */
public class RingOfBloodmagic extends Ring {

	{
		icon = ItemSpriteSheet.Icons.RING_CLOTTING;
		buffClass = Bloodmagic.class;
	}

	/** 真实护盾上限：以最大生命为基准。诅咒把它压到三分之一。 */
	public static int shieldCap(Char target) {
		int bonus = getBuffedBonus(target, Bloodmagic.class);
		if (bonus < 0) bonus = Math.max(1, -bonus / 3);
		if (bonus <= 0) return 0;
		return Math.round(target.HT * (0.5f + (0.5f / 6f) * (bonus - 1)));
	}

	/** 两次凝结之间的回合数。诅咒按 +0 的速度算。 */
	public static float interval(Char target) {
		int bonus = getBuffedBonus(target, Bloodmagic.class);
		if (bonus == 0) return Float.MAX_VALUE;
		if (bonus < 0) bonus = 1;
		return Math.max(0.2f, 4f / (1f + 0.5f * (bonus - 1)));
	}

	/** 凝结到此为止。诅咒把线抬到一半生命。 */
	public static boolean canClot(Char target) {
		int bonus = getBuffedBonus(target, Bloodmagic.class);
		if (bonus == 0) return false;
		if (bonus < 0) return target.HP * 2 > target.HT;
		return target.HP * 3 > target.HT;
	}

	@Override
	protected RingBuff buff() {
		return new Bloodmagic();
	}

	@Override
	protected float tick(Char target) {
		if (canClot(target) && TrueShield.amount(target) < shieldCap(target)) {
			//直接扣血而不走 damage()：走伤害管线会被刚凝出的护盾吸掉，生命永远降不下来
			target.HP -= 1;
			Buff.affect(target, TrueShield.class).incShield(1);
		}
		return interval(target);
	}

	@Override
	public String statsInfo() {
		if (isIdentified()) {
			String info = Messages.get(this, "stats",
					Messages.decimalFormat("#%", capPercent(soloBuffedBonus())),
					Messages.decimalFormat("#.#", intervalFor(soloBuffedBonus())));
			if (cursed) info += "\n\n" + Messages.get(this, "cursed_stats");
			if (isEquipped(Dungeon.hero)
					&& soloBuffedBonus() != combinedBuffedBonus(Dungeon.hero)) {
				info += "\n\n" + Messages.get(this, "combined_stats",
						Messages.decimalFormat("#%", capPercent(combinedBuffedBonus(Dungeon.hero))),
						Messages.decimalFormat("#.#", intervalFor(combinedBuffedBonus(Dungeon.hero))));
			}
			return info;
		} else {
			return Messages.get(this, "typical_stats", Messages.decimalFormat("#%", 0.67f),
					Messages.decimalFormat("#.#", 3f));
		}
	}

	@Override
	public String upgradeStat1(int level) {
		if (cursed && cursedKnown) {
			level = Math.min(-1, level - 3);
		}
		return Messages.decimalFormat("#%", capPercent(level + 1));
	}

	private static float capPercent(int bonus) {
		if (bonus < 0) bonus = Math.max(1, -bonus / 3);
		return bonus <= 0 ? 0f : 0.5f + (0.5f / 6f) * (bonus - 1);
	}

	private static float intervalFor(int bonus) {
		if (bonus == 0) return 0f;
		if (bonus < 0) bonus = 1;
		return Math.max(0.2f, 4f / (1f + 0.5f * (bonus - 1)));
	}

	public class Bloodmagic extends RingBuff {
		@Override
		public void detach() {
			Buff.detach(target, TrueShield.class);
			super.detach();
		}
	}
}
