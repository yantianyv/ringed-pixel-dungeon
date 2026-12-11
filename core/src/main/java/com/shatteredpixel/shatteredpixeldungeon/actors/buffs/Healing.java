/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2025 Evan Debenham
* 
 * Ringed Pixel Dungeon
 * Copyright (C) 2025-2025 yantianyv
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import com.watabou.utils.GameMath;
import com.watabou.utils.Random;

public class Healing extends Buff {

    private int healingLeft;

    private float percentHealPerTick;
    private int flatHealPerTick;

    //施放瞬间快照的血瓶等级，-1 表示这次治疗不受血瓶限流（中途升级不改变本次上限）
    private int healingLimitedLevel = -1;

    {
        //unlike other buffs, this one acts after the hero and takes priority against other effects
        //healing is much more useful if you get some of it off before taking damage
        actPriority = HERO_PRIO - 1;
        type = buffType.POSITIVE;
    }

    @Override
    public boolean act() {
        if (target instanceof Hero && target.HP >= target.HT && healingLeft > 0 && VialOfBlood.delayBurstHealing()) {
            spend(TICK);
            if (Random.Int(100 / (healingThisTick() % 100)) == 0) {
                healingLeft -= 1;
            }
            healingLeft -= healingThisTick() / 100;
            return true;
        }

        if (target.HP < target.HT) {
            target.heal(healingThisTick(), this);
        }

        target.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(healingThisTick()), FloatingText.HEALING);
        healingLeft -= healingThisTick();

        if (healingLeft <= 0) {
            if (target instanceof Hero) {
                ((Hero) target).resting = false;
            }
            detach();
        }

        spend(TICK);

        return true;
    }

    private int healingThisTick() {
        int heal = (int) GameMath.gate(1,
                Math.round(healingLeft * percentHealPerTick) + flatHealPerTick,
                healingLeft);
        if (healingLimitedLevel != -1 && heal > VialOfBlood.maxHealPerTurn(healingLimitedLevel)) {
            heal = VialOfBlood.maxHealPerTurn(healingLimitedLevel);
        }
        return heal;
    }

    public void setHeal(int amount, float percentPerTick, int flatPerTick, boolean applyVialEffect) {
        setHeal(amount, percentPerTick, flatPerTick);
        if (applyVialEffect) applyVialEffect();
    }

    public void setHeal(int amount, float percentPerTick, int flatPerTick) {
        //multiple sources of healing do not overlap, but do combine the best of their properties
        healingLeft = Math.max(healingLeft, amount);
        percentHealPerTick = Math.max(percentHealPerTick, percentPerTick);
        flatHealPerTick = Math.max(flatHealPerTick, flatPerTick);
    }

    public void applyVialEffect() {
        if (VialOfBlood.delayBurstHealing()) {
            healingLimitedLevel = VialOfBlood.bloodVialLevel();
            healingLeft = Math.round(healingLeft * VialOfBlood.totalHealMultiplier());
        } else {
            healingLimitedLevel = -1;
        }
    }

    public void increaseHeal(int amount) {
        healingLeft += amount;
    }

    @Override
    public void fx(boolean on) {
        if (on) {
            target.sprite.add(CharSprite.State.HEALING);
        } else {
            target.sprite.remove(CharSprite.State.HEALING);
        }
    }

    private static final String LEFT = "left";
    private static final String PERCENT = "percent";
    private static final String FLAT = "flat";

    private static final String HEALING_LIMITED_LEVEL = "healing_limited_level";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(LEFT, healingLeft);
        bundle.put(PERCENT, percentHealPerTick);
        bundle.put(FLAT, flatHealPerTick);
        bundle.put(HEALING_LIMITED_LEVEL, healingLimitedLevel);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        healingLeft = bundle.getInt(LEFT);
        percentHealPerTick = bundle.getFloat(PERCENT);
        flatHealPerTick = bundle.getInt(FLAT);
        //旧档存的是布尔（是否限流），读出来统一当成「按当前等级限流」
        if (bundle.contains(HEALING_LIMITED_LEVEL)) {
            healingLimitedLevel = bundle.getInt(HEALING_LIMITED_LEVEL);
        } else if (bundle.contains("healing_limited")) {
            healingLimitedLevel = bundle.getBoolean("healing_limited") ? VialOfBlood.bloodVialLevel() : -1;
        } else {
            healingLimitedLevel = -1;
        }
    }

    @Override
    public int icon() {
        return BuffIndicator.HEALING;
    }

    @Override
    public String iconTextDisplay() {
        return Integer.toString(healingLeft);
    }

    @Override
    public String desc() {
        return Messages.get(this, "desc", healingThisTick(), healingLeft);
    }
}
