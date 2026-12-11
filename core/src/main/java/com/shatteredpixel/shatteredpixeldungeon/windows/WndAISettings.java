package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.ai.AiApi;
import com.shatteredpixel.shatteredpixeldungeon.ai.AiProvider;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.TextInput;
import com.watabou.utils.DeviceCompat;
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
	private static final int CLEAR_W = 40;

	private RedButton btnProvider;
	private RedButton btnBaseUrl;
	private RedButton btnApiKey;
	private RedButton btnClearKey;
	private RedButton btnModel;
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

		btnClearKey = new RedButton(Messages.get(this, "ai_clear_confirm")) {
			@Override
			protected void onClick() {
				WndAISettings.this.clearApiKey();
			}
		};
		add(btnClearKey);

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
		btnClearKey.visible = !SPDSettings.aiApiKey().isEmpty();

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

		if (btnClearKey.visible) {
			btnApiKey.setRect(0, pos, WIDTH - CLEAR_W - GAP, ROW);
			btnClearKey.setRect(WIDTH - CLEAR_W, pos, CLEAR_W, ROW);
		} else {
			btnApiKey.setRect(0, pos, WIDTH, ROW);
		}
		pos = btnApiKey.bottom() + 2*GAP;

		btnModel.setRect(0, pos, WIDTH, ROW);
		pos = btnModel.bottom() + 2*GAP;

		notice.maxWidth(WIDTH);
		notice.setPos(0, pos);
		pos = notice.bottom() + 2*GAP;

		btnClose.setRect(0, pos, WIDTH, ROW);
		pos = btnClose.bottom() + GAP;

		resize(WIDTH, (int) Math.ceil(pos));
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
				Messages.get(this, "ai_cancel")) {
			{
				fieldHint(this, textBox, Messages.get(WndAISettings.this, "ai_base_url_placeholder"));
			}

			@Override
			public void onSelect(boolean positive, String text) {
				if (!positive) return;
				SPDSettings.aiBaseUrl(text.trim());
				refreshLabels();
				arrange();
			}
		});
	}

	private void editApiKey() {
		String saved = SPDSettings.aiApiKey();
		String body = saved.isEmpty()
				? Messages.get(this, "ai_key_body")
				: Messages.get(this, "ai_key_body_saved", maskKey(saved));

		//已保存的密钥不回填到输入框：输入框空着给提示，填了新值保存才替换
		WndTextInput dialog = new WndTextInput(
				Messages.get(this, "ai_key_title"),
				body,
				"",
				512,
				false,
				Messages.get(this, "ai_confirm"),
				Messages.get(this, "ai_cancel")) {
			{
				fieldHint(this, textBox, Messages.get(WndAISettings.this, "ai_key_placeholder"));
			}

			@Override
			public void onSelect(boolean positive, String text) {
				if (!positive) return;
				String typed = text.trim();
				if (typed.isEmpty()) return;   //留空即保持原样
				SPDSettings.aiApiKey(typed);
				refreshLabels();
				arrange();
			}
		};
		dialog.placeholder(Messages.get(this, "ai_key_placeholder"));
		ShatteredPixelDungeon.scene().addToFront(dialog);
	}

	/**
	 * 输入框内的灰色提示。libGDX 只在输入框未聚焦时画自带提示文字，
	 * 而这里的输入框一打开就聚焦，所以自己贴一块，内容非空时隐藏。
	 */
	private static void fieldHint(Window dialog, TextInput box, String text) {
		FieldHint hint = new FieldHint(text, 6, box);
		hint.hardlight(0x999999);
		dialog.add(hint);
		hint.setPos(box.left() + 3, box.top() + Math.max(0, (box.height() - hint.height()) / 2f));
	}

	private static class FieldHint extends RenderedTextBlock {

		private final TextInput box;

		FieldHint(String text, int size, TextInput box) {
			//与 PixelScene.renderTextBlock 一致：字号按设备像素放大、再用 zoom 缩回去
			super(text, size * Math.round(PixelScene.defaultZoom * DeviceCompat.getRealPixelScaleX()));
			this.box = box;
			zoom(1 / (float) Math.round(PixelScene.defaultZoom * DeviceCompat.getRealPixelScaleX()));
		}

		@Override
		public void update() {
			super.update();
			visible = box.getText() == null || box.getText().isEmpty();
		}
	}

	/** 只露头尾，中间按长度打星号。 */
	private static String maskKey(String key) {
		if (key.length() <= 8) return "****";
		return key.substring(0, 3) + "****" + key.substring(key.length() - 4);
	}

	private void clearApiKey() {
		ShatteredPixelDungeon.scene().addToFront(new WndOptions(
				Messages.get(this, "ai_key_clear"),
				Messages.get(this, "ai_key_clear_body"),
				Messages.get(this, "ai_clear_confirm"),
				Messages.get(this, "ai_cancel")) {
			@Override
			protected void onSelect(int index) {
				if (index != 0) return;
				SPDSettings.aiApiKey("");
				SPDSettings.aiModel("");
				refreshLabels();
				arrange();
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
		private final RedButton btnTest;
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

			btnTest = new RedButton(Messages.get(WndAISettings.class, "ai_test")) {
				@Override
				protected void onClick() {
					runTest();
				}
			};
			add(btnTest);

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

			btnTest.setRect(0, pos, WIDTH, ROW);
			pos = btnTest.bottom() + GAP;

			resize(WIDTH, (int) Math.ceil(pos));
		}

		/** 测试的是当前配置：地址 + 密钥 + 选中的模型。结果写在按钮上。 */
		private void runTest() {
			btnTest.text(Messages.get(WndAISettings.class, "ai_testing"));
			btnTest.enable(false);
			arrange();

			AiApi.testModel(new AiApi.TestCallback() {
				@Override
				public void onResult(boolean reachable, String detail) {
					btnTest.text(Messages.get(WndAISettings.class,
							reachable ? "ai_test_ok" : "ai_test_fail"));
					btnTest.enable(true);
					GLog.i("ai test: " + detail);
					arrange();
				}

				@Override
				public void onFailure(String reason) {
					btnTest.text(Messages.get(WndAISettings.class, "ai_test_fail"));
					btnTest.enable(true);
					GLog.w("ai test: " + reason);
					arrange();
				}
			});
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
