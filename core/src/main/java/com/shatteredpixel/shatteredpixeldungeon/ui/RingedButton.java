package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.audio.Sample;

/** 与游戏原有按钮同结构的彩色按钮；贴图在 interfaces/ai_chrome.png。 */
public class RingedButton extends Button {

	public enum Tone {
		GOLD,
		BLUE,
		STONE
	}

	private static final String CHROME = "interfaces/ai_chrome.png";

	protected NinePatch bg;
	protected RenderedTextBlock text;

	public RingedButton(Tone tone, String label, int size) {
		super();
		if (tone == Tone.GOLD) {
			bg = new NinePatch(CHROME, 0, 0, 6, 6, 2);
		} else if (tone == Tone.BLUE) {
			bg = new NinePatch(CHROME, 6, 0, 6, 6, 2);
		} else {
			bg = Chrome.get(Chrome.Type.GREY_BUTTON);
		}
		addToBack(bg);

		text = PixelScene.renderTextBlock(size);
		text.text(label);
		if (tone == Tone.GOLD) text.hardlight(0xFFF4D8);
		else if (tone == Tone.BLUE) text.hardlight(0xECF8FC);
		add(text);
	}

	@Override
	protected void layout() {
		super.layout();

		bg.x = x;
		bg.y = y;
		bg.size(width, height);

		if (text != null) {
			text.setPos(
					x + (width - text.width()) / 2f,
					y + (height - text.height()) / 2f
			);
			PixelScene.align(text);
		}
	}

	@Override
	protected void onPointerDown() {
		bg.brightness(1.18f);
		Sample.INSTANCE.play(Assets.Sounds.CLICK);
	}

	@Override
	protected void onPointerUp() {
		bg.resetColor();
	}

	public void enable(boolean value) {
		active = value;
		text.alpha(value ? 1f : 0.4f);
	}

	public void text(String value) {
		text.text(value);
		layout();
	}

	public String text() {
		return text.text();
	}
}
