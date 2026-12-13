package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;

/**
 * 真实护盾：把生命转换成护盾后存在这里，是独立于常规范畴的一类护盾。
 *
 * 与常规护盾的区别：不随时间衰减；消耗顺序排在所有常规护盾之后（常规护盾有期限，让它先被用掉）；
 * 常规护盾对饥饿伤害无效，真实护盾照常抵扣。
 */
public class TrueShield extends ShieldBuff {

	{
		type = buffType.POSITIVE;
		//打空后保留在外，等下一次填充，而不是消失
		detachesAtZero = false;
		shieldUsePriority = -2;
	}

	@Override
	public boolean act() {
		spend(TICK);
		return true;
	}

	/** 当前的真实护盾量，没有该 buff 时为 0。 */
	public static int amount(Char target) {
		TrueShield shield = target.buff(TrueShield.class);
		return shield == null ? 0 : shield.shielding();
	}
}
