package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.ai.Autoplay;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

/**
 * 托管状态的屏幕浮层：一层淡绿底加四道亮边，随托管开关显隐。
 *
 * 不拦触摸，窗口仍画在它上面，所以只当状态提示用。
 */
public class AutoplayOverlay extends Component {

	//ARGB，透明度交给 alpha() 控制
	private static final int COLOR = 0xFF2EFF8A;
	private static final float TINT_ALPHA = 0.07f;
	private static final float EDGE_ALPHA = 0.45f;
	private static final int EDGE = 2;

	private final ColorBlock tint = new ColorBlock(0, 0, COLOR);
	private final ColorBlock[] edges = new ColorBlock[4];

	public AutoplayOverlay() {
		super();
		tint.alpha(TINT_ALPHA);
		add(tint);
		for (int i = 0; i < edges.length; i++) {
			edges[i] = new ColorBlock(0, 0, COLOR);
			edges[i].alpha(EDGE_ALPHA);
			add(edges[i]);
		}
		visible = false;
	}

	@Override
	public void update() {
		boolean on = Autoplay.active();
		if (on) {
			Camera cam = camera != null ? camera : Camera.main;
			if (cam != null && (width != cam.width || height != cam.height)) {
				setRect(0, 0, cam.width, cam.height);
			}
		}
		visible = on;
		super.update();
	}

	@Override
	protected void layout() {
		super.layout();
		tint.size(width, height);
		tint.x = x;
		tint.y = y;
		edges[0].size(width, EDGE);
		edges[0].x = x;
		edges[0].y = y;
		edges[1].size(width, EDGE);
		edges[1].x = x;
		edges[1].y = y + height - EDGE;
		edges[2].size(EDGE, height);
		edges[2].x = x;
		edges[2].y = y;
		edges[3].size(EDGE, height);
		edges[3].x = x + width - EDGE;
		edges[3].y = y;
	}

}
