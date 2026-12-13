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

	/** 真实护盾上限：以最大生命为基准，随戒指等级加厚。 */
	public static int shieldCap(Char target) {
		int bonus = getBuffedBonus(target, Bloodmagic.class);
		if (bonus <= 0) return 0;
		return Math.round(target.HT * (0.5f + (0.5f / 6f) * (bonus - 1)));
	}

	/** 两次凝结之间的回合数，最低 1 回合。 */
	public static float interval(Char target) {
		int bonus = getBuffedBonus(target, Bloodmagic.class);
		if (bonus <= 0) return Float.MAX_VALUE;
		return Math.max(1f, 4f - 0.5f * (bonus - 1));
	}

	@Override
	protected RingBuff buff() {
		return new Bloodmagic();
	}

	@Override
	protected float tick(Char target) {
		if (target.HP * 3 > target.HT) {
			TrueShield shield = Buff.affect(target, TrueShield.class);
			if (shield.shielding() < shieldCap(target)) {
				//直接扣血而不走 damage()：走伤害管线会被刚凝出的护盾吸掉，生命永远降不下来
				target.HP -= 1;
				shield.incShield(1);
			}
		}
		return interval(target);
	}

	@Override
	public String statsInfo() {
		//诅咒或等级被压到 0 以下时公式不再有意义，直接说明它不工作
		if (soloBuffedBonus() <= 0) {
			return Messages.get(this, "cursed_stats");
		}
		if (isIdentified()) {
			String info = Messages.get(this, "stats",
					Messages.decimalFormat("#%", capPercent(soloBuffedBonus())),
					Messages.decimalFormat("#.#", intervalFor(soloBuffedBonus())));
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
		return bonus <= 0 ? 0f : Math.max(1f, 4f - 0.5f * (bonus - 1));
	}

	public class Bloodmagic extends RingBuff {
		@Override
		public void detach() {
			Buff.detach(target, TrueShield.class);
			super.detach();
		}
	}
}
