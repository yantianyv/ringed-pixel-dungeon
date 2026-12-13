package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;

/**
 * 凝血护盾：凝血戒指把多余的生命凝成护盾，存在这里。
 *
 * 与常规护盾的区别：不随时间衰减；消耗顺序排在所有常规护盾之后（常规护盾有期限，让它先被用掉）；
 * 常规护盾对饥饿伤害无效，凝血护盾照常抵扣。
 */
public class TrueShield extends ShieldBuff {

	{
		type = buffType.POSITIVE;
		//打空后保留在外，等下一次凝结填充，而不是消失
		detachesAtZero = false;
		shieldUsePriority = -2;
	}

	@Override
	public boolean act() {
		spend(TICK);
		return true;
	}

	/** 当前的凝血护盾量，没有该 buff 时为 0。 */
	public static int amount(Char target) {
		TrueShield shield = target.buff(TrueShield.class);
		return shield == null ? 0 : shield.shielding();
	}
}
