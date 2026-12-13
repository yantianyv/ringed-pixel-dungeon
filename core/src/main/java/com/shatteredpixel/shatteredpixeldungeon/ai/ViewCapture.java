package com.shatteredpixel.shatteredpixeldungeon.ai;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.utils.Base64Coder;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.ScreenUtils;

/**
 * 托管用的画面抓取：把当前帧缩成小图，编码成 data URL 喂给多模态模型。
 * 必须在渲染线程调用（读帧缓冲）。文字局面给坐标，截图给房间类型与图标语义。
 */
public final class ViewCapture {

	/** 发给模型的图宽，高度按画面比例。模型侧会再缩，1024 token 封顶。 */
	private static final int TARGET_WIDTH = 768;

	private ViewCapture() {
	}

	/** 抓当前帧，返回 data:image/png;base64,...；失败返回 null，调用方降级为纯文本。 */
	public static String dataUrl() {
		Pixmap full = null;
		Pixmap small = null;
		try {
			int w = Gdx.graphics.getBackBufferWidth();
			int h = Gdx.graphics.getBackBufferHeight();
			if (w <= 0 || h <= 0) return null;

			byte[] pixels = ScreenUtils.getFrameBufferPixels(0, 0, w, h, true);
			full = new Pixmap(w, h, Pixmap.Format.RGBA8888);
			BufferUtils.copy(pixels, 0, full.getPixels(), pixels.length);

			int dw = Math.min(TARGET_WIDTH, w);
			int dh = Math.max(1, Math.round(h * (dw / (float) w)));
			small = new Pixmap(dw, dh, Pixmap.Format.RGBA8888);
			small.drawPixmap(full, 0, 0, w, h, 0, 0, dw, dh);

			FileHandle file = Gdx.files.local("autoplay_view.png");
			PixmapIO.PNG png = new PixmapIO.PNG();
			png.setFlipY(false);
			png.write(file, small);
			byte[] bytes = file.readBytes();
			file.delete();
			return "data:image/png;base64," + new String(Base64Coder.encode(bytes));
		} catch (Throwable t) {
			return null;
		} finally {
			if (full != null) full.dispose();
			if (small != null) small.dispose();
		}
	}

}
