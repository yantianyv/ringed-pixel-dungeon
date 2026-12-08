/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfHunger;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

/**
 * 饱腹计：五格点亮表示正常饱食度，下方细线表示超出上限的部分。
 * 正常为橙、超额为绿、挨饿时熄灭并闪红。溢出细线按饱腹上限取满，
 * 上限随饥饿碎片提升；大胃王把溢出转为治疗前也在此线内。
 */
public class HungerGauge extends Component {

	public static final int PIPS = 5;

	private static final int COLOR_FED = 0xC68749;
	private static final int COLOR_EXCESS = 0x8FBF4A;
	private static final int COLOR_EMPTY = 0x3A3A33;
	private static final int COLOR_STARVING = 0xC33A2A;

	private final Image[] pips = new Image[PIPS];
	private final Image overflow;
	private final int pipSize;
	private final int pipGap;
	private final int lineHeight;

	private float blink;

	public HungerGauge( boolean large ) {
		super();

		pipSize = large ? 4 : 3;
		pipGap = large ? 1 : 1;
		lineHeight = large ? 1 : 1;

		String asset = Assets.Interfaces.STATUS;
		for (int i = 0; i < PIPS; i++) {
			pips[i] = new Image(asset, 4, 104, pipSize, pipSize);
			add(pips[i]);
		}

		overflow = new Image(asset, 4, 104, volumeWidth(), lineHeight);
		overflow.color(COLOR_EXCESS);
		add(overflow);

		width = volumeWidth();
		height = pipSize + 1 + lineHeight;
	}

	private int volumeWidth() {
		return PIPS * pipSize + (PIPS - 1) * pipGap;
	}

	public static int widthFor( boolean large ) {
		int size = large ? 4 : 3;
		int gap = 1;
		return PIPS * size + (PIPS - 1) * gap;
	}

	@Override
	protected void layout() {
		float left = x;
		for (Image pip : pips) {
			pip.x = left;
			pip.y = y;
			PixelScene.align(pip);
			left += pipSize + pipGap;
		}

		overflow.y = y + pipSize + 1;
		PixelScene.align(overflow);
	}

	@Override
	public void update() {
		super.update();

		Hunger hunger = Dungeon.hero != null ? Dungeon.hero.buff(Hunger.class) : null;
		if (hunger == null) {
			visible = active = false;
			return;
		}
		visible = active = true;

		float satiety = hunger.full();
		boolean starving = satiety <= 0;
		boolean excess = satiety > Hunger.STARVING;

		int lit = starving ? 0 : Math.round(Math.min(1f, satiety / Hunger.STARVING) * PIPS);
		int color = starving ? COLOR_STARVING : excess ? COLOR_EXCESS : COLOR_FED;

		for (int i = 0; i < PIPS; i++) {
			pips[i].color(i < lit ? color : COLOR_EMPTY);
		}

		if (excess) {
			float ceiling = Hunger.STARVING + Math.max(ShardOfHunger.extraHunger(), 2550f);
			float ratio = (satiety - Hunger.STARVING) / (ceiling - Hunger.STARVING);
			overflow.visible = true;
			overflow.x = x;
			overflow.scale.x = Math.max(0.04f, Math.min(1f, ratio));
		} else {
			overflow.visible = false;
		}

		if (starving) {
			blink += Game.elapsed * 2.2f;
			setAlpha(0.55f + 0.45f * Math.abs((float) Math.cos(blink)));
		} else {
			setAlpha(1f);
		}
	}

	private void setAlpha( float value ) {
		for (Image pip : pips) {
			pip.alpha(value);
		}
		overflow.alpha(value);
	}
}
