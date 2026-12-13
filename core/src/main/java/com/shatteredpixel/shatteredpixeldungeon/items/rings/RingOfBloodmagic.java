package com.shatteredpixel.shatteredpixeldungeon.items.rings;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TrueShield;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 血魔之戒：血量高于三分之一时，持续把生命凝成真实护盾。
 * 诅咒时效果反转：只抽血，凝不出护盾。
 */
public class RingOfBloodmagic extends Ring {

	{
		icon = ItemSpriteSheet.Icons.RING_CLOTTING;
		buffClass = Bloodmagic.class;
	}

	/** 真实护盾上限：以最大生命为基准。诅咒时为零。 */
	public static int shieldCap(Char target) {
		int bonus = getBuffedBonus(target, Bloodmagic.class);
		if (bonus <= 0) return 0;
		return Math.round(target.HT * (0.5f + (0.5f / 6f) * (bonus - 1)));
	}

	/** 两次凝结之间的回合数。诅咒按加成绝对值算，抽得一样快。 */
	public static float interval(Char target) {
		int bonus = Math.abs(getBuffedBonus(target, Bloodmagic.class));
		if (bonus == 0) return Float.MAX_VALUE;
		return Math.max(0.1f, (float) Math.pow(4f, 1f - (bonus - 1) / 6f));
	}

	@Override
	protected RingBuff buff() {
		return new Bloodmagic();
	}

	@Override
	protected float tick(Char target) {
		int bonus = getBuffedBonus(target, Bloodmagic.class);
		if (bonus == 0) return interval(target);
		boolean converts = bonus > 0;
		//诅咒只抽血不凝盾，停手线也抬到三分之二，不至于把戴着它的人直接压进危险线
		boolean above = converts ? target.HP * 3 > target.HT : target.HP * 3 > target.HT * 2;
		if (above && (!converts || TrueShield.amount(target) < shieldCap(target))) {
			//直接扣血而不走 damage()：走伤害管线会被刚凝出的护盾吸掉，生命永远降不下来
			target.HP -= 1;
			if (converts) Buff.affect(target, TrueShield.class).incShield(1);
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
		return bonus <= 0 ? 0f : 0.5f + (0.5f / 6f) * (bonus - 1);
	}

	private static float intervalFor(int bonus) {
		bonus = Math.abs(bonus);
		return bonus == 0 ? 0f : Math.max(0.1f, (float) Math.pow(4f, 1f - (bonus - 1) / 6f));
	}

	public class Bloodmagic extends RingBuff {
		@Override
		public void detach() {
			Buff.detach(target, TrueShield.class);
			super.detach();
		}
	}
}
