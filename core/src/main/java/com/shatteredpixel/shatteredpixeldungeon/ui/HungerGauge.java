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
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.ui.Component;

/**
 * 饱腹计：自带外框的独立小条，占用生命条右侧的独立位置。
 * 内区按饱食度填充，颜色随状态切换（饱食橙、超额绿、挨饿闪红）；
 * 超出饱腹上限的部分单独画在底部溢出轨上，与原血条互不干扰。
 */
public class HungerGauge extends Component {

	//图集内两套外框与配套色条的位置（见 tools/sprite_lab/gen_status_gauge_frame.py）
	private static final int FRAME_WIDE_Y = 128;
	private static final int FRAME_NARROW_Y = 146;
	private static final int FRAME_WIDE_W = 44;
	private static final int FRAME_NARROW_W = 26;
	private static final int FRAME_WIDE_H = 9;
	private static final int FRAME_NARROW_H = 5;

	private static final int FILL_W = 42;
	private static final int FILL_NARROW_W = 24;
	private static final int FILL_WIDE_Y = 128;
	private static final int FILL_NARROW_Y = 146;
	private static final int EXCESS_WIDE_Y = 136;
	private static final int EXCESS_NARROW_Y = 150;
	private static final int OVF_WIDE_Y = 144;
	private static final int OVF_NARROW_Y = 146;

	private final NinePatch frame;
	private final Image fill;
	private final Image excessFill;
	private final Image overflow;

	private final int fillW;

	private float blink;

	public HungerGauge( boolean large ) {
		super();

		String asset = Assets.Interfaces.STATUS;

		int frameX = 0;
		int frameY = large ? FRAME_WIDE_Y : FRAME_NARROW_Y;
		int frameW = large ? FRAME_WIDE_W : FRAME_NARROW_W;
		int frameH = large ? FRAME_WIDE_H : FRAME_NARROW_H;
		fillW = large ? FILL_W : FILL_NARROW_W;
		//填充条与内区等高，铺满外框内部
		int fillH = frameH - 2;
		int fillY = large ? FILL_WIDE_Y : FILL_NARROW_Y;

		frame = new NinePatch(asset, frameX, frameY, frameW, frameH, 1, 1, 1, 1);
		frame.size(frameW, frameH);
		add(frame);

		fill = new Image(asset, large ? 46 : 28, fillY, fillW, fillH);
		add(fill);

		excessFill = new Image(asset, large ? 46 : 28, large ? EXCESS_WIDE_Y : EXCESS_NARROW_Y, fillW, fillH);
		add(excessFill);

		overflow = new Image(asset, large ? 46 : 54, large ? OVF_WIDE_Y : OVF_NARROW_Y, fillW, 1);
		add(overflow);

		width = frameW;
		height = frameH;
	}

	public static int widthFor( boolean large ) {
		return large ? FRAME_WIDE_W : FRAME_NARROW_W;
	}

	public static int heightFor() {
		return FRAME_WIDE_H;
	}

	@Override
	protected void layout() {
		frame.x = x;
		frame.y = y;

		fill.x = excessFill.x = x + 1;
		fill.y = excessFill.y = y + 1;

		overflow.x = x + 1;
		overflow.y = y + 1;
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

		//满腹以内用橙色条，超额时改用绿色条，两者共用同一裁切比例
		Image active = excess ? excessFill : fill;
		fill.visible = !starving && !excess;
		excessFill.visible = !starving && excess;
		if (!starving) {
			active.scale.x = Math.max(0.02f, Math.min(1f, satiety / Hunger.STARVING));
		}

		//溢出单独一条，按当前饱腹上限取满
		if (excess) {
			float ceiling = Hunger.STARVING + Math.max(ShardOfHunger.extraHunger(), 2550f);
			overflow.visible = true;
			overflow.scale.x = Math.max(0.02f, Math.min(1f, (satiety - Hunger.STARVING) / (ceiling - Hunger.STARVING)));
		} else {
			overflow.visible = false;
		}

		if (starving) {
			blink += Game.elapsed * 2.2f;
			float pulse = 0.55f + 0.45f * Math.abs((float) Math.cos(blink));
			frame.alpha(pulse);
		} else {
			frame.alpha(1f);
		}
	}
}
