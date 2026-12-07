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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;

// 皇帝的新全息匕首：骇客开局武器。没有贴图（纯透明）。
// 快速武器路线：攻速 1.5 倍、伤害 1~5（攻速与崩溃线占特效模，见 tryCollapse）；
// 换掉武器效果自然丢弃。
public class HologramDagger extends MeleeWeapon {

    {
        image = ItemSpriteSheet.HOLOGRAM_DAGGER;
        tier = 1;

        DLY = 0.667f; // 1.5 倍攻速（1 / 1.5）

        bones = false;
    }

    // 攻速与崩溃线占特效模，伤害低于盗贼初武（5 + 2×等级）
    @Override
    public int max(int lvl) {
        return 5
                + lvl * (tier + 1);
    }

    // 崩溃线描述需要动态传入当前力量（见 Char.attack 的处决判定）
    @Override
    public String desc() {
        int str = Dungeon.hero == null ? 10 : Dungeon.hero.STR;
        return Messages.get(this, "desc", str);
    }

    // 崩溃线：非 BOSS 的敌方单位，剩余生命上限低于英雄力量时，被这把匕首命中即处决。
    // 在 Char.attack 的伤害结算前收口——处决后该次命中不再结算伤害，只有一次「崩溃」。
    public void tryCollapse(Hero hero, Char enemy) {
        if (enemy.alignment == hero.alignment || Char.hasProp(enemy, Char.Property.BOSS)) return;
        if (enemy.isAlive() && enemy.HT < hero.STR) {
            enemy.HP = 0;
            enemy.die(hero);
            enemy.sprite.showStatusWithIcon(CharSprite.NEGATIVE,
                    Messages.get(this, "collapse"), FloatingText.CORRUPTION);
            CellEmitter.get(enemy.pos).burst(SparkParticle.FACTORY, 10);
            Sample.INSTANCE.play(Assets.Sounds.HIT_MAGIC, 1f, 0.6f);
        }
    }
}
