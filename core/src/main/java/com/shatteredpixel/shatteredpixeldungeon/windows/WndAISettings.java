package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.ai.AiApi;
import com.shatteredpixel.shatteredpixeldungeon.ai.AiProvider;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.ui.Component;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;
import java.util.List;

/**
 * AI 二级菜单：供应商、接口地址、密钥、模型，以及一次连通测试。
 *
 * 地址与密钥是内联输入框，关窗时落盘；兼容类供应商才需要自己填地址。
 */
public class WndAISettings extends Window {

	private static final int WIDTH = 160;
	private static final int GAP = 2;
	private static final int ROW = 16;
	private static final int INPUT = 16;

	private RedButton btnProvider;
	private RedButton btnBaseUrl;
	private RedButton btnApiKey;
	private RedButton btnModel;
	private RedButton btnTest;
	private RenderedTextBlock statusTesting;
	private RenderedTextBlock statusOk;
	private RenderedTextBlock statusFail;
	private RenderedTextBlock notice;
	private RedButton btnClose;

	public WndAISettings() {
		super();

		btnProvider = new RedButton("") {
			@Override
			protected void onClick() {
				showProviderPicker();
			}
		};
		add(btnProvider);

		btnBaseUrl = new RedButton("") {
			@Override
			protected void onClick() {
				WndAISettings.this.editBaseUrl();
			}
		};
		add(btnBaseUrl);

		btnApiKey = new RedButton("") {
			@Override
			protected void onClick() {
				WndAISettings.this.editApiKey();
			}
		};
		add(btnApiKey);

		btnModel = new RedButton("") {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.scene().addToFront(new WndModelList(() -> {
					refreshLabels();
					arrange();
				}));
			}
		};
		add(btnModel);

		btnTest = new RedButton(Messages.get(this, "ai_test")) {
			@Override
			protected void onClick() {
				WndAISettings.this.runTest();
			}
		};
		add(btnTest);

		//三种结果各建一块文本：文案在构造时定好，避免运行中换字导致量宽出错
		statusTesting = PixelScene.renderTextBlock(Messages.get(this, "ai_testing"), 6);
		statusOk = PixelScene.renderTextBlock(Messages.get(this, "ai_test_ok"), 6);
		statusFail = PixelScene.renderTextBlock(Messages.get(this, "ai_test_fail"), 6);
		statusOk.hardlight(0x7FBF7F);
		statusFail.hardlight(0xCF7F7F);
		statusTesting.hardlight(0xAAAAAA);
		for (RenderedTextBlock status : new RenderedTextBlock[]{statusTesting, statusOk, statusFail}) {
			status.visible = false;
			add(status);
		}

		notice = PixelScene.renderTextBlock(Messages.get(this, "ai_notice"), 6);
		notice.hardlight(0x888888);
		add(notice);

		btnClose = new RedButton(Messages.get(this, "ai_close")) {
			@Override
			protected void onClick() {
				hide();
			}
		};
		add(btnClose);

		refreshLabels();
		arrange();
	}

	private AiProvider provider() {
		return AiProvider.from(SPDSettings.aiProvider());
	}

	private void refreshLabels() {
		AiProvider provider = provider();
		btnProvider.text(Messages.get(this, "ai_provider") + ": " + Messages.get(this, provider.messageKey()));

		String model = SPDSettings.aiModel();
		btnModel.text(Messages.get(this, "ai_model") + ": "
				+ (model.isEmpty() ? Messages.get(this, "ai_model_none") : model));

		btnBaseUrl.text(Messages.get(this, "ai_base_url") + ": "
				+ Messages.get(this, SPDSettings.aiBaseUrl().isEmpty() ? "ai_unset" : "ai_set"));
		btnApiKey.text(Messages.get(this, "ai_key") + ": "
				+ Messages.get(this, SPDSettings.aiApiKey().isEmpty() ? "ai_unset" : "ai_set"));

		//兼容类供应商才要自己填地址
		btnBaseUrl.visible = provider.needsBaseUrl();
	}

	private void arrange() {
		float pos = GAP;

		btnProvider.setRect(0, pos, WIDTH, ROW);
		pos = btnProvider.bottom() + 2*GAP;

		if (btnBaseUrl.visible) {
			btnBaseUrl.setRect(0, pos, WIDTH, ROW);
			pos = btnBaseUrl.bottom() + GAP;
		}

		btnApiKey.setRect(0, pos, WIDTH, ROW);
		pos = btnApiKey.bottom() + 2*GAP;

		btnModel.setRect(0, pos, WIDTH, ROW);
		pos = btnModel.bottom() + GAP;

		btnTest.setRect(0, pos, WIDTH, ROW);
		pos = btnTest.bottom() + GAP;

		//三种状态叠在同一位置，只显示其中一个
		for (RenderedTextBlock status : new RenderedTextBlock[]{statusTesting, statusOk, statusFail}) {
			status.maxWidth(WIDTH);
			status.setPos(0, pos);
		}
		if (statusTesting.visible || statusOk.visible || statusFail.visible) {
			pos += Math.max(statusTesting.height(), Math.max(statusOk.height(), statusFail.height())) + GAP;
		}

		notice.maxWidth(WIDTH);
		notice.setPos(0, pos);
		pos = notice.bottom() + 2*GAP;

		btnClose.setRect(0, pos, WIDTH, ROW);
		pos = btnClose.bottom() + GAP;

		resize(WIDTH, (int) Math.ceil(pos));
	}

	private void showStatus(RenderedTextBlock show) {
		statusTesting.visible = show == statusTesting;
		statusOk.visible = show == statusOk;
		statusFail.visible = show == statusFail;
		arrange();
	}

	private void showProviderPicker() {
		final AiProvider[] providers = AiProvider.values();
		String[] labels = new String[providers.length];
		for (int i = 0; i < providers.length; i++) {
			labels[i] = Messages.get(this, providers[i].messageKey());
		}
		ShatteredPixelDungeon.scene().addToFront(new WndOptions(
				Messages.get(this, "ai_provider_title"),
				Messages.get(this, "ai_provider_body"),
				labels) {
			@Override
			protected void onSelect(int index) {
				SPDSettings.aiProvider(providers[index].id());
				//换了服务商，之前的模型名不一定还在
				SPDSettings.aiModel("");
				refreshLabels();
				arrange();
			}
		});
	}

	private void editBaseUrl() {
		ShatteredPixelDungeon.scene().addToFront(new WndTextInput(
				Messages.get(this, "ai_base_url_title"),
				Messages.get(this, "ai_base_url_body"),
				SPDSettings.aiBaseUrl(),
				300,
				false,
				Messages.get(this, "ai_confirm"),
				Messages.get(this, "ai_clear")) {
			@Override
			public void onSelect(boolean positive, String text) {
				//负向按钮是清除，不是取消
				SPDSettings.aiBaseUrl(positive ? text.trim() : "");
				refreshLabels();
				arrange();
			}
		});
	}

	private void editApiKey() {
		ShatteredPixelDungeon.scene().addToFront(new WndTextInput(
				Messages.get(this, "ai_key_title"),
				Messages.get(this, "ai_key_body"),
				SPDSettings.aiApiKey(),
				512,
				false,
				Messages.get(this, "ai_confirm"),
				Messages.get(this, "ai_clear")) {
			@Override
			public void onSelect(boolean positive, String text) {
				SPDSettings.aiApiKey(positive ? text.trim() : "");
				refreshLabels();
				arrange();
			}
		});
	}

	private void runTest() {
		btnTest.enable(false);
		showStatus(statusTesting);

		AiApi.testModel(new AiApi.TestCallback() {
			@Override
			public void onResult(boolean reachable, String detail) {
				btnTest.enable(true);
				GLog.i("ai test: " + detail);
				showStatus(reachable ? statusOk : statusFail);
			}

			@Override
			public void onFailure(String reason) {
				btnTest.enable(true);
				GLog.w("ai test: " + reason);
				showStatus(statusFail);
			}
		});
	}

	/**
	 * 模型列表子界面：拉取按钮在最上面，下面最多铺 5 行。
	 *
	 * 不用 ScrollPane：它的内容相机总是贴着可视区底部，列表会从下往上排，
	 * 与其对着它的对齐较劲，不如只铺够一屏的数量。
	 */
	private static class WndModelList extends Window {

		private static final int WIDTH = 135;
		private static final int ROW = 18;
		private static final int MAX_ROWS = 5;

		private final Runnable onPicked;
		private final RedButton btnFetch;
		private final RenderedTextBlock hint;
		private final List<ModelRow> rows = new ArrayList<>();

		private final List<String> models;

		WndModelList(Runnable onPicked) {
			this(onPicked, new ArrayList<>());
		}

		WndModelList(Runnable onPicked, List<String> models) {
			super();
			this.onPicked = onPicked;
			this.models = models;

			btnFetch = new RedButton(Messages.get(WndAISettings.class, "ai_model_fetch")) {
				@Override
				protected void onClick() {
					fetch();
				}
			};
			add(btnFetch);

			hint = PixelScene.renderTextBlock(Messages.get(WndAISettings.class, "ai_model_empty"), 6);
			hint.hardlight(0xAAAAAA);
			hint.maxWidth(WIDTH);
			add(hint);

			if (!models.isEmpty()) buildRows();
			arrange();
		}

		private void buildRows() {
			String current = SPDSettings.aiModel();
			int shown = Math.min(models.size(), MAX_ROWS);
			for (int i = 0; i < shown; i++) {
				final String modelId = models.get(i);
				ModelRow row = new ModelRow(modelId, modelId.equals(current), picked -> {
					SPDSettings.aiModel(picked);
					hide();
					onPicked.run();
				});
				add(row);
				rows.add(row);
			}
			hint.visible = shown == 0;
		}

		private void fetch() {
			btnFetch.enable(false);
			AiApi.listModels(new AiApi.ModelsCallback() {

				@Override
				public void onModels(List<String> modelIds) {
					btnFetch.enable(true);
					//列表在窗口构造时就摆好，运行中再往已显示的窗口里塞文字会掉字形
					hide();
					ShatteredPixelDungeon.scene().addToFront(new WndModelList(onPicked, modelIds));
				}

				@Override
				public void onFailure(String reason) {
					btnFetch.enable(true);
					GLog.w("ai models: " + reason);
					hint.visible = true;
					arrange();
				}
			});
		}

		private void arrange() {
			float pos = 0;

			btnFetch.setRect(0, pos, WIDTH, ROW);
			pos = btnFetch.bottom() + GAP;

			if (!rows.isEmpty()) {
				for (ModelRow row : rows) {
					row.setRect(0, pos, WIDTH, ROW);
					pos = row.bottom();
				}
			} else {
				hint.setPos(0, pos);
				pos = hint.bottom();
			}
			pos += GAP;

			resize(WIDTH, (int) Math.ceil(pos));
		}
	}

	/** 列表里的一行；滚动容器不自派发点击，所以把触发入口开成 public。 */
	private static class ModelRow extends RedButton {

		private final String modelId;
		private final String label;
		private final Picked callback;

		interface Picked {
			void onPicked(String modelId);
		}

		ModelRow(String modelId, boolean selected, Picked callback) {
			super(modelId + (selected ? " *" : ""), 6);
			this.modelId = modelId;
			this.callback = callback;
			this.label = modelId + (selected ? " *" : "");
		}

		@Override
		protected void onClick() {
			callback.onPicked(modelId);
		}
	}

}
