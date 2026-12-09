/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.watabou.noosa.Image;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.TextureFilm;

public class BuffIcon extends Image {

	private static TextureFilm smallFilm;
	private static TextureFilm largeFilm;
	private static TextureFilm smallRingedFilm;
	private static TextureFilm largeRingedFilm;
	private static final int SML_SIZE = 7;
	private static final int LRG_SIZE = 16;

	private final boolean large;

	public BuffIcon(Buff buff, boolean large){
		super( large ? Assets.Interfaces.BUFFS_LARGE : Assets.Interfaces.BUFFS_SMALL );
		this.large = large;
		refresh(buff);
	}

	public BuffIcon(int icon, boolean large){
		super( large ? Assets.Interfaces.BUFFS_LARGE : Assets.Interfaces.BUFFS_SMALL );
		this.large = large;
		refresh(icon);
	}

	public void refresh(Buff buff){
		refresh(buff.icon());
		buff.tintIcon(this);
	}

	//Ringed 图标位处独立图集，索引 1000 起
	public static final int RINGED_BASE = 1000;

	public void refresh(int icon){
		if (icon >= RINGED_BASE) {
			int slot = icon - RINGED_BASE;
			//ringed art lives in its own atlases, so the texture has to be swapped before the
			//frame is set: frame rects are UV fractions and resolve against the current texture
			if (large) {
				if (largeRingedFilm == null) largeRingedFilm = new TextureFilm(TextureCache.get(Assets.Interfaces.BUFFS_LARGE_RINGED), LRG_SIZE, LRG_SIZE);
				texture(Assets.Interfaces.BUFFS_LARGE_RINGED);
				frame(largeRingedFilm.get(slot));
			} else {
				if (smallRingedFilm == null) smallRingedFilm = new TextureFilm(TextureCache.get(Assets.Interfaces.BUFFS_SMALL_RINGED), SML_SIZE, SML_SIZE);
				texture(Assets.Interfaces.BUFFS_SMALL_RINGED);
				frame(smallRingedFilm.get(slot));
			}
			return;
		}
		if (large){
			if (largeFilm == null) largeFilm = new TextureFilm(TextureCache.get(Assets.Interfaces.BUFFS_LARGE), LRG_SIZE, LRG_SIZE);
			texture(Assets.Interfaces.BUFFS_LARGE);
			frame(largeFilm.get(icon));
		} else {
			if (smallFilm == null ) smallFilm = new TextureFilm(TextureCache.get(Assets.Interfaces.BUFFS_SMALL), SML_SIZE, SML_SIZE);
			texture(Assets.Interfaces.BUFFS_SMALL);
			frame(smallFilm.get(icon));
		}
	}

}
