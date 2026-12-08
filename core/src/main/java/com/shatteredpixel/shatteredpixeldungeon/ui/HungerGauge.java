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
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.ui.Component;

/**
 * 竖向饱腹计：贴在头像下方的空位，自下而上填充表示剩余饱食度。
 * 饱食橙、超额绿叠在橙层之上、挨饿时整框闪红。
 * 条身只有 8 像素宽，读数常驻挂在条下，字号随位数自适应以铺满条宽。
 */
public class HungerGauge extends Component {

	//图集内竖版图块位置（见 tools/sprite_lab/gen_status_gauge_frame.py）
	private static final int FRAME_Y = 152;
	private static final int FRAME_W = 8;
	private static final int FRAME_H = 34;

	private static final int FILL_ORANGE_X = 10;
	private static final int FILL_GREEN_X = 18;
	private static final int FILL_Y = 152;
	private static final int FILL_W = 6;
	private static final int FILL_H = 32;


	//字号下限：位数极多时不再继续缩小，保证仍可辨认
	private static final float MIN_TEXT_SCALE = 0.3f;

	//四位数以内直接显示，更大时用指数形式
	private static final int PLAIN_LIMIT = 9999;
	private static final float EXP_LIMIT = 1e10f;

	private static final int COLOR_TEXT_FED = 0xE0B07A;
	private static final int COLOR_TEXT_EXCESS = 0xB6DE83;
	private static final int COLOR_TEXT_STARVING = 0xE2705F;

	private final NinePatch frame;
	private final Image fill;
	private final Image excessFill;
	private final BitmapText amount;

	private float blink;

	private int lastSatiety = -1;

	//大界面高度不足，读数改挂在条右侧
	private final boolean readoutBeside;

	public HungerGauge( boolean readoutBeside ) {
		super();

		this.readoutBeside = readoutBeside;

		String asset = Assets.Interfaces.STATUS_RINGED;

		frame = new NinePatch(asset, 0, FRAME_Y, FRAME_W, FRAME_H, 1, 1, 1, 1);
		frame.size(FRAME_W, FRAME_H);
		add(frame);

		fill = new Image(asset, FILL_ORANGE_X, FILL_Y, FILL_W, FILL_H);
		add(fill);

		excessFill = new Image(asset, FILL_GREEN_X, FILL_Y, FILL_W, FILL_H);
		add(excessFill);

		//以底边为原点缩放：比例越高，填充向上延伸越多
		fill.origin.set(0, FILL_H);
		excessFill.origin.set(0, FILL_H);

		amount = new BitmapText(PixelScene.pixelFont);
		add(amount);

		width = FRAME_W;
		height = FRAME_H;
	}

	public static int widthFor() {
		return FRAME_W;
	}

	public static int heightFor() {
		return FRAME_H;
	}

	@Override
	protected void layout() {
		frame.x = x;
		frame.y = y;

		fill.x = excessFill.x = x + 1;

		alignFill();

		placeAmount();
	}

	private void alignFill() {
		fill.y = excessFill.y = y + 1;
	}

	//字号已按条宽收好，左对齐即与条身齐平；大界面高度吃紧时改挂右侧
	private void placeAmount() {
		if (readoutBeside) {
			amount.x = x + FRAME_W + 1;
			amount.y = y + (FRAME_H - amount.baseLine() * amount.scale.y) / 2f;
		} else {
			amount.x = x;
			amount.y = y + FRAME_H + 2;
		}
		PixelScene.align(amount);
	}

	/** 9999 以内显示整数；更大保留一位小数；超过 1e10 只留整数位。 */
	static String formatSatiety( float satiety ) {
		if (satiety <= PLAIN_LIMIT) {
			return String.valueOf((int) satiety);
		}
		return toExponent(satiety, satiety < EXP_LIMIT ? 1 : 0);
	}

	/** 把 1.2e+05 这类格式收成 1.2e5，指数不补零。 */
	private static String toExponent( float value, int decimals ) {
		String raw = String.format("%." + decimals + "e", (double) value);
		int split = raw.indexOf('e');
		String mantissa = raw.substring(0, split);
		String exponent = raw.substring(split + 1);

		boolean negative = exponent.startsWith("-");
		if (negative || exponent.startsWith("+")) {
			exponent = exponent.substring(1);
		}
		int start = 0;
		while (start < exponent.length() - 1 && exponent.charAt(start) == '0') {
			start++;
		}
		exponent = exponent.substring(start);

		return mantissa + "e" + (negative ? "-" : "") + exponent;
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

		//橙色层：满腹以内按比例填充，满腹即铺满
		fill.visible = !starving;
		excessFill.visible = !starving && excess;

		if (!starving) {
			fill.scale.y = Math.min(1f, satiety / Hunger.STARVING);

			//绿色层：超额时叠在橙层之上，独立按对数曲线增长
			if (excess) {
				float over = (float) (Math.log(1 + (satiety - Hunger.STARVING)) / Math.log(1000) / 10);
				excessFill.scale.y = Math.min(1f, over);
			}
		}

		//读数常驻：字号按内容自适应，让每串数字都正好填满条宽
		int shown = (int) satiety;
		if (shown != lastSatiety) {
			lastSatiety = shown;
			amount.text(formatSatiety(satiety));
			amount.scale.set(1f);
			amount.measure();
			//位数越多字号越小；下限避免极端数值糊成一团
			float fit = FRAME_W / Math.max(1f, amount.width());
			amount.scale.set(Math.max(MIN_TEXT_SCALE, fit));
			placeAmount();
		}
		amount.hardlight(starving ? COLOR_TEXT_STARVING
				: excess ? COLOR_TEXT_EXCESS
				: COLOR_TEXT_FED);
		amount.visible = true;
		amount.alpha(0.85f);

		if (starving) {
			blink += Game.elapsed * 2.2f;
			frame.alpha(0.55f + 0.45f * Math.abs((float) Math.cos(blink)));
		} else {
			frame.alpha(1f);
		}
	}
}
