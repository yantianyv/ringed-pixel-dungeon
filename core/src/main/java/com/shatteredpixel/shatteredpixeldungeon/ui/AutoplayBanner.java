package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.ai.Autoplay;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

/** 托管状态条：显示模型正在干什么、最后一条命令和最近的结果，玩家随时看得懂。 */
public class AutoplayBanner extends Component {

	private static final int HEIGHT = 14;

	private final ColorBlock bg;
	private final RenderedTextBlock text;

	public AutoplayBanner() {
		bg = new ColorBlock(1, HEIGHT, 0xCC101408);
		add(bg);

		text = PixelScene.renderTextBlock(9);
		text.hardlight(0x9BF0A0);
		add(text);

		visible = false;
	}

	@Override
	protected void layout() {
		bg.size(width, HEIGHT);
		text.maxWidth((int) width - 6);
		text.setPos(x + 3, y + 2);
	}

	@Override
	public void update() {
		super.update();
		visible = Autoplay.active();
		if (!visible) return;

		String status = Autoplay.status();
		if (!status.equals(text.text())) {
			text.text(status);
			layout();
		}
	}

	public static float barHeight() {
		return HEIGHT;
	}

}
