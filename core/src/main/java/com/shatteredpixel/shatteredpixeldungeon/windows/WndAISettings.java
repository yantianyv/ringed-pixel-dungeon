package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.ai.AiModels;
import com.shatteredpixel.shatteredpixeldungeon.ai.AiProvider;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.watabou.noosa.ui.Component;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;
import java.util.List;

/**
 * AI 二级菜单：接口格式、Base URL、密钥、模型，全部在这一层改。
 *
 * 模型列表来自服务商接口，拉取是异步的，回调里只更新本窗口的文字与缓存。
 */
public class WndAISettings extends Window {

	private static final int WIDTH = 135;
	private static final int GAP = 2;
	private static final int BTN_HEIGHT = 16;

	private RedButton btnProvider;
	private RedButton btnBaseUrl;
	private RedButton btnApiKey;
	private RedButton btnModel;
	private RedButton btnFetch;
	private RenderedTextBlock notice;
	private RedButton btnClose;

	private List<String> models = new ArrayList<>();

	public WndAISettings() {
		super();

		btnProvider = new RedButton("") {
			@Override
			protected void onClick() {
				showProviderPicker();
			}
		};
		btnProvider.text(Messages.get(this, "ai_provider") + ": " + providerLabel());
		add(btnProvider);

		btnBaseUrl = new RedButton("") {
			@Override
			protected void onClick() {
				WndAISettings.this.showBaseUrlInput();
			}
		};
		add(btnBaseUrl);

		btnApiKey = new RedButton("") {
			@Override
			protected void onClick() {
				WndAISettings.this.showApiKeyInput();
			}
		};
		add(btnApiKey);

		btnModel = new RedButton("") {
			@Override
			protected void onClick() {
				WndAISettings.this.pickModel();
			}
		};
		add(btnModel);

		btnFetch = new RedButton(Messages.get(this, "ai_model_fetch")) {
			@Override
			protected void onClick() {
				WndAISettings.this.fetchModels();
			}
		};
		add(btnFetch);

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

	private String providerLabel() {
		return Messages.get(this, AiProvider.from(SPDSettings.aiProvider()).messageKey());
	}

	private void refreshLabels() {
		btnProvider.text(Messages.get(this, "ai_provider") + ": " + providerLabel());
		btnBaseUrl.text(Messages.get(this, "ai_base_url") + ": " + Messages.get(this,
				SPDSettings.aiBaseUrl().isEmpty() ? "ai_value_unset" : "ai_value_set"));
		btnApiKey.text(Messages.get(this, "ai_key") + ": " + Messages.get(this,
				SPDSettings.aiApiKey().isEmpty() ? "ai_value_unset" : "ai_value_set"));
		String model = SPDSettings.aiModel();
		btnModel.text(Messages.get(this, "ai_model") + ": "
				+ (model.isEmpty() ? Messages.get(this, "ai_model_none") : model));
		arrange();
	}

	private void arrange() {
		float pos = GAP;

		btnProvider.setRect(0, pos, WIDTH, BTN_HEIGHT);
		pos = btnProvider.bottom() + GAP;

		btnBaseUrl.setRect(0, pos, WIDTH, BTN_HEIGHT);
		pos = btnBaseUrl.bottom() + GAP;

		btnApiKey.setRect(0, pos, WIDTH, BTN_HEIGHT);
		pos = btnApiKey.bottom() + GAP;

		btnModel.setRect(0, pos, WIDTH, BTN_HEIGHT);
		pos = btnModel.bottom() + GAP;

		btnFetch.setRect(0, pos, WIDTH, BTN_HEIGHT);
		pos = btnFetch.bottom() + GAP;

		notice.maxWidth(WIDTH);
		notice.setPos(0, pos);
		pos = notice.bottom() + 2*GAP;

		btnClose.setRect(0, pos, WIDTH, BTN_HEIGHT);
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
				//换了接口格式，之前的模型名不一定还在，清掉重选
				SPDSettings.aiModel("");
				models.clear();
				refreshLabels();
			}
		});
	}

	private void showBaseUrlInput() {
		ShatteredPixelDungeon.scene().addToFront(new WndTextInput(
				Messages.get(this, "ai_base_url_title"),
				Messages.get(this, "ai_base_url_body"),
				SPDSettings.aiBaseUrl(),
				300,
				false,
				Messages.get(this, "ai_key_confirm"),
				Messages.get(this, "ai_key_clear")) {
			@Override
			public void onSelect(boolean positive, String text) {
				SPDSettings.aiBaseUrl(positive ? text.trim() : "");
				refreshLabels();
			}
		});
	}

	private void showApiKeyInput() {
		ShatteredPixelDungeon.scene().addToFront(new WndTextInput(
				Messages.get(this, "ai_key_title"),
				Messages.get(this, "ai_key_body"),
				SPDSettings.aiApiKey(),
				512,
				false,
				Messages.get(this, "ai_key_confirm"),
				Messages.get(this, "ai_key_clear")) {
			@Override
			public void onSelect(boolean positive, String text) {
				SPDSettings.aiApiKey(positive ? text.trim() : "");
				refreshLabels();
			}
		});
	}

	private void pickModel() {
		if (models.isEmpty()) {
			fetchModels();
			return;
		}
		ShatteredPixelDungeon.scene().addToFront(new WndModelList(models, SPDSettings.aiModel(),
				modelId -> {
					SPDSettings.aiModel(modelId);
					refreshLabels();
				}));
	}

	private void fetchModels() {
		btnFetch.text(Messages.get(this, "ai_model_fetching"));
		btnFetch.enable(false);
		arrange();
		AiModels.fetch(new AiModels.Callback() {

			@Override
			public void onModels(List<String> modelIds) {
				btnFetch.text(Messages.get(WndAISettings.this, "ai_model_fetch"));
				btnFetch.enable(true);
				models.clear();
				models.addAll(modelIds);
				pickModel();
			}

			@Override
			public void onFailure(String reason) {
				btnFetch.text(Messages.get(WndAISettings.this, "ai_model_fetch"));
				btnFetch.enable(true);
				//失败细节进日志；按钮回到常态，再点即重试
				GLog.w("ai models: " + reason);
				btnFetch.text(Messages.get(WndAISettings.this, "ai_model_fetch"));
			}
		});
	}

	/** 失败原因翻成一句短话：玩家看得懂，也不把底层异常原文晾在界面上。 */
	private String failureText(String reason) {
		if ("missing base url".equals(reason)) return Messages.get(this, "ai_missing_base_url");
		if ("missing api key".equals(reason)) return Messages.get(this, "ai_missing_api_key");
		if ("empty model list".equals(reason)) return Messages.get(this, "ai_empty_list");
		if ("cancelled".equals(reason)) return Messages.get(this, "ai_unknown_error");
		if (reason != null && reason.startsWith("HTTP ")) {
			return Messages.get(this, "ai_http_error", reason.substring(5));
		}
		return Messages.get(this, "ai_connect_failed");
	}

	/** 可滚动的模型列表；只回传被选中的模型名。 */
	public interface ModelPicked {
		void onPicked(String modelId);
	}

	private static class WndModelList extends Window {

		private static final int WIDTH = 135;
		private static final int ROW = 14;

		WndModelList(List<String> modelIds, String current, final ModelPicked callback) {
			super();

			float height = Math.min(ROW * modelIds.size(), PixelScene.uiCamera.height - 20);

			Component content = new Component();
			final List<ModelRow> rows = new ArrayList<>();
			float pos = 0;
			for (final String id : modelIds) {
				ModelRow row = new ModelRow(id, id.equals(current), modelId -> {
					//先关列表再回传，回调里可能会开新窗口
					hide();
					callback.onPicked(modelId);
				});
				row.setRect(0, pos, WIDTH, ROW);
				content.addToBack(row);
				rows.add(row);
				pos += ROW;
			}
			content.setSize(WIDTH, pos);

			ScrollPane pane = new ScrollPane(content) {
				@Override
				public void onClick(float x, float y) {
					for (ModelRow row : rows) {
						if (row.inside(x, y)) {
							row.activate();
							break;
						}
					}
				}
			};
			add(pane);
			pane.setRect(0, 0, WIDTH, height);

			resize(WIDTH, (int) Math.ceil(height));
		}
	}

	/** 列表里的一行；滚动容器自己不派发点击，所以把触发入口开成 public。 */
	private static class ModelRow extends RedButton {

		private final String modelId;
		private final ModelPicked callback;

		ModelRow(String modelId, boolean selected, ModelPicked callback) {
			super(modelId + (selected ? " *" : ""), 6);
			this.modelId = modelId;
			this.callback = callback;
		}

		void activate() {
			onClick();
		}

		@Override
		protected void onClick() {
			callback.onPicked(modelId);
		}
	}

}
