package com.shatteredpixel.shatteredpixeldungeon.items.rings.specialrings;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TrueShield;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

/**
 * 凝血戒指：血量高于最大生命值一半时，持续把多余的生命凝成凝血护盾。
 * 停手线就是一半生命，正好压住以一半生命为界的那些低血量效果。
 */
public class ClottingRing extends SpecialRing {

	{
		buffClass = Clotting.class;
	}

	/** 凝血护盾上限：以最大生命为基准，随戒指等级加厚。 */
	public static int shieldCap(Char target) {
		int bonus = getBuffedBonus(target, Clotting.class);
		if (bonus <= 0) return 0;
		return Math.round(target.HT * (0.5f + 0.05f * (bonus - 1)));
	}

	/**
	 * 两次凝结之间的回合数。必须短于自然回复的 10 回合/点，
	 * 否则生命被回复抵消，永远降不到停手线，低血量效果也就无从触发。
	 */
	public static float interval(Char target) {
		int bonus = getBuffedBonus(target, Clotting.class);
		if (bonus <= 0) return Float.MAX_VALUE;
		return 5f / (1f + 0.06f * (bonus - 1));
	}

	@Override
	protected RingBuff buff() {
		return new Clotting();
	}

	@Override
	public String statsInfo() {
		if (!isIdentified()) {
			return Messages.get(this, "typical_stats", Messages.decimalFormat("#%", 0.6f),
					Messages.decimalFormat("#.#", 5f / (1f + 0.06f * 2)));
		}
		int bonus = soloBuffedBonus();
		float capPercent = bonus <= 0 ? 0f : 0.5f + 0.05f * (bonus - 1);
		float wait = bonus <= 0 ? 0f : 5f / (1f + 0.06f * (bonus - 1));
		return Messages.get(this, "stats", Messages.decimalFormat("#%", capPercent),
				Messages.decimalFormat("#.#", wait));
	}

	@Override
	protected float tick(Char target) {
		if (target.HP * 2 > target.HT) {
			TrueShield shield = Buff.affect(target, TrueShield.class);
			if (shield.shielding() < shieldCap(target)) {
				//直接扣血而不走 damage()：走伤害管线会被刚凝出的护盾吸掉，生命永远降不下来
				target.HP -= 1;
				shield.incShield(1);
			}
		}
		return interval(target);
	}

	public class Clotting extends RingBuff {
		@Override
		public void detach() {
			Buff.detach(target, TrueShield.class);
			super.detach();
		}
	}
}
