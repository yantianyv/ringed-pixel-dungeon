package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.ai.AiApi;
import com.shatteredpixel.shatteredpixeldungeon.ai.AiProvider;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.ui.Component;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.RingedButton;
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

	private static final int WIDTH = 184;
	private static final int GAP = 3;
	private static final int ROW = 16;
	private static final int AUX_W = 40;
	private static final int CLEAR_W = 40;
	private static final int PAD = 4;

	private RingedButton btnProvider;
	private RingedButton btnJump;
	private RingedButton btnBaseUrl;
	private RingedButton btnApiKey;
	private RingedButton btnClearKey;
	private RingedButton btnModel;
	private RingedButton btnReasoning;
	private CheckBox chkAutoplay;
	private RenderedTextBlock notice;
	private RingedButton btnClose;

	public WndAISettings() {
		super();

		btnProvider = new RingedButton(RingedButton.Tone.GOLD, "", 9) {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.scene().addToFront(new WndProviderList(provider(), WndAISettings.this::selectProvider));
			}
		};
		add(btnProvider);

		btnJump = new RingedButton(RingedButton.Tone.BLUE, "", 9) {
			@Override
			protected void onClick() {
				String url = provider().portalUrl();
				if (url != null) ShatteredPixelDungeon.platform.openURI(url);
			}
		};
		add(btnJump);

		btnBaseUrl = new RingedButton(RingedButton.Tone.BLUE, "", 9) {
			@Override
			protected void onClick() {
				WndAISettings.this.editBaseUrl();
			}
		};
		add(btnBaseUrl);

		btnApiKey = new RingedButton(RingedButton.Tone.STONE, "", 9) {
			@Override
			protected void onClick() {
				WndAISettings.this.editApiKey();
			}
		};
		add(btnApiKey);

		btnClearKey = new RingedButton(RingedButton.Tone.STONE, Messages.get(this, "ai_clear_confirm"), 9) {
			@Override
			protected void onClick() {
				WndAISettings.this.clearApiKey();
			}
		};
		add(btnClearKey);

		btnModel = new RingedButton(RingedButton.Tone.STONE, "", 9) {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.scene().addToFront(new WndModelList(() -> {
					refreshLabels();
					arrange();
				}));
			}
		};
		add(btnModel);

		btnReasoning = new RingedButton(RingedButton.Tone.STONE, "", 9) {
			@Override
			protected void onClick() {
				WndAISettings.this.pickReasoning();
			}
		};
		add(btnReasoning);

		chkAutoplay = new CheckBox(Messages.get(this, "ai_autoplay")) {
			@Override
			protected void onClick() {
				super.onClick();
				SPDSettings.aiAutoplayButton(checked());
			}
		};
		chkAutoplay.checked(SPDSettings.aiAutoplayButton());
		add(chkAutoplay);

		notice = PixelScene.renderTextBlock(Messages.get(this, "ai_notice"), 6);
		notice.hardlight(0x888888);
		add(notice);

		btnClose = new RingedButton(RingedButton.Tone.STONE, Messages.get(this, "ai_close"), 9) {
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
		btnJump.text(Messages.get(this, "ai_provider_jump"));

		String model = SPDSettings.aiModel();
		btnModel.text(Messages.get(this, "ai_model") + ": "
				+ (model.isEmpty() ? Messages.get(this, "ai_model_none") : model));

		List<String> reasoningOptions = provider.reasoningOptions(model);
		btnReasoning.visible = !reasoningOptions.isEmpty();
		if (btnReasoning.visible) {
			String choice = provider.normalizeReasoning(model, SPDSettings.aiReasoning());
			btnReasoning.text(Messages.get(this, "ai_reasoning") + ": " + reasoningLabel(choice));
		}

		btnBaseUrl.text(Messages.get(this, "ai_base_url"));
		btnApiKey.text(Messages.get(this, "ai_key") + ": "
				+ Messages.get(this, SPDSettings.aiApiKey().isEmpty() ? "ai_unset" : "ai_set"));
		btnClearKey.visible = !SPDSettings.aiApiKey().isEmpty();

		//同一个槽位：兼容模式放 Base URL，固定供应商放跳转按钮
		btnBaseUrl.visible = provider.needsBaseUrl();
		btnJump.visible = !provider.needsBaseUrl();
	}

	private void arrange() {
		float pos = PAD;
		float inner = WIDTH - 2*PAD;

		btnProvider.setRect(PAD, pos, inner - AUX_W - GAP, ROW);
		if (btnBaseUrl.visible) {
			btnBaseUrl.setRect(WIDTH - PAD - AUX_W, pos, AUX_W, ROW);
		} else {
			btnJump.setRect(WIDTH - PAD - AUX_W, pos, AUX_W, ROW);
		}
		pos = btnProvider.bottom() + 2*GAP;

		if (btnClearKey.visible) {
			btnApiKey.setRect(PAD, pos, inner - CLEAR_W - GAP, ROW);
			btnClearKey.setRect(WIDTH - PAD - CLEAR_W, pos, CLEAR_W, ROW);
		} else {
			btnApiKey.setRect(PAD, pos, inner, ROW);
		}
		pos = btnApiKey.bottom() + 2*GAP;

		btnModel.setRect(PAD, pos, inner, ROW);
		pos = btnModel.bottom() + 2*GAP;

		if (btnReasoning.visible) {
			btnReasoning.setRect(PAD, pos, inner, ROW);
			pos = btnReasoning.bottom() + 2*GAP;
		}

		chkAutoplay.setRect(PAD, pos, inner, ROW);
		pos = chkAutoplay.bottom() + 2*GAP;

		notice.maxWidth((int) inner);
		notice.setPos(PAD, pos);
		pos = notice.bottom() + 2*GAP;

		btnClose.setRect(PAD, pos, inner, ROW);
		pos = btnClose.bottom() + PAD;

		resize(WIDTH, (int) Math.ceil(pos));
	}

	private void selectProvider(AiProvider picked) {
		if (provider() != picked) {
			SPDSettings.aiProvider(picked.id());
		}
		refreshLabels();
		arrange();
	}

	private static String reasoningLabel(String choice) {
		return Messages.get(WndAISettings.class, "ai_reasoning_" + choice);
	}

	private void pickReasoning() {
		AiProvider provider = provider();
		String model = SPDSettings.aiModel();
		List<String> options = provider.reasoningOptions(model);
		if (options.isEmpty()) return;
		String current = provider.normalizeReasoning(model, SPDSettings.aiReasoning());
		ShatteredPixelDungeon.scene().addToFront(new WndReasoningList(options, current, code -> {
			SPDSettings.aiReasoning(code);
			refreshLabels();
			arrange();
		}));
	}

	private void editBaseUrl() {
		WndTextInput dialog = new WndTextInput(
				Messages.get(this, "ai_base_url"),
				null,
				SPDSettings.aiBaseUrl(),
				300,
				false,
				Messages.get(this, "ai_confirm"),
				Messages.get(this, "ai_cancel")) {
			@Override
			public void onSelect(boolean positive, String text) {
				if (!positive) return;
				SPDSettings.aiBaseUrl(text.trim());
				refreshLabels();
				arrange();
			}
		};
		dialog.deferFocus();
		ShatteredPixelDungeon.scene().addToFront(dialog);
	}

	private void editApiKey() {
		//已保存的密钥不回填：输入框空着，灰字里就是它的掩码；留空保存即保持原样
		WndTextInput dialog = new WndTextInput(
				Messages.get(this, "ai_key"),
				null,
				"",
				512,
				false,
				Messages.get(this, "ai_confirm"),
				Messages.get(this, "ai_cancel")) {
			@Override
			public void onSelect(boolean positive, String text) {
				if (!positive) return;
				String typed = text.trim();
				if (typed.isEmpty()) return;
				SPDSettings.aiApiKey(typed);
				refreshLabels();
				arrange();
			}
		};
		String saved = SPDSettings.aiApiKey();
		dialog.placeholder(saved.isEmpty() ? "" : maskKey(saved));
		dialog.deferFocus();
		ShatteredPixelDungeon.scene().addToFront(dialog);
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
				refreshLabels();
				arrange();
			}
		});
	}

	/** 模型列表子界面：每页最多 5 行，带上一页/下一页，模型再多也同一高度。 */
	private static class WndModelList extends Window {

		private static final int WIDTH = 176;
		private static final int GAP = 3;
		private static final int ROW = 18;
		private static final int MAX_ROWS = 5;
		private static final int PAGER_W = 52;

		private final Runnable onPicked;
		private final RingedButton btnFetch;
		private final RingedButton btnManual;
		private final RingedButton btnTest;
		private final RingedButton btnPrev;
		private final RingedButton btnNext;
		private final RenderedTextBlock hint;
		private final RenderedTextBlock pageInfo;
		private final List<ModelRow> rows = new ArrayList<>();

		private final List<String> models;
		private int page;

		WndModelList(Runnable onPicked) {
			this(onPicked, new ArrayList<>());
		}

		WndModelList(Runnable onPicked, List<String> models) {
			super();
			this.onPicked = onPicked;
			this.models = models;
			int currentIndex = models.indexOf(SPDSettings.aiModel());
			if (currentIndex >= 0) page = currentIndex / MAX_ROWS;

			btnFetch = new RingedButton(RingedButton.Tone.GOLD, Messages.get(WndAISettings.class, "ai_model_fetch"), 9) {
				@Override
				protected void onClick() {
					fetch();
				}
			};
			add(btnFetch);

			btnManual = new RingedButton(RingedButton.Tone.STONE, Messages.get(WndAISettings.class, "ai_model_manual"), 9) {
				@Override
				protected void onClick() {
					editModel();
				}
			};
			add(btnManual);

			hint = PixelScene.renderTextBlock(Messages.get(WndAISettings.class, "ai_model_empty"), 6);
			hint.hardlight(0xAAAAAA);
			hint.maxWidth(WIDTH);
			add(hint);

			btnPrev = new RingedButton(RingedButton.Tone.STONE, Messages.get(WndAISettings.class, "ai_model_prev"), 9) {
				@Override
				protected void onClick() {
					turnPage(-1);
				}
			};
			add(btnPrev);

			pageInfo = PixelScene.renderTextBlock(6);
			pageInfo.hardlight(0xB8C0C8);
			add(pageInfo);

			btnNext = new RingedButton(RingedButton.Tone.STONE, Messages.get(WndAISettings.class, "ai_model_next"), 9) {
				@Override
				protected void onClick() {
					turnPage(1);
				}
			};
			add(btnNext);

			btnTest = new RingedButton(RingedButton.Tone.BLUE, Messages.get(WndAISettings.class, "ai_test"), 9) {
				@Override
				protected void onClick() {
					runTest();
				}
			};
			add(btnTest);

			buildRows();
			arrange();
		}

		private int pages() {
			return Math.max(1, (models.size() + MAX_ROWS - 1) / MAX_ROWS);
		}

		private void buildRows() {
			for (ModelRow row : rows) {
				remove(row);
				row.killAndErase();
			}
			rows.clear();

			hint.visible = models.isEmpty();
			if (models.isEmpty()) return;

			int start = page * MAX_ROWS;
			int end = Math.min(models.size(), start + MAX_ROWS);
			String current = SPDSettings.aiModel();
			for (int i = start; i < end; i++) {
				final String modelId = models.get(i);
				ModelRow row = new ModelRow(modelId, modelId.equals(current), picked -> {
					SPDSettings.aiModel(picked);
					hide();
					onPicked.run();
				});
				add(row);
				rows.add(row);
			}
		}

		private void turnPage(int delta) {
			int target = page + delta;
			if (target < 0 || target >= pages()) return;
			page = target;
			buildRows();
			arrange();
		}

		private void editModel() {
			WndTextInput dialog = new WndTextInput(
					Messages.get(WndAISettings.class, "ai_model"),
					null,
					SPDSettings.aiModel(),
					128,
					false,
					Messages.get(WndAISettings.class, "ai_confirm"),
					Messages.get(WndAISettings.class, "ai_cancel")) {
				@Override
				public void onSelect(boolean positive, String text) {
					if (!positive) return;
					String picked = text.trim();
					if (picked.isEmpty()) return;
					SPDSettings.aiModel(picked);
					hide();
					onPicked.run();
				}
			};
			dialog.deferFocus();
			ShatteredPixelDungeon.scene().addToFront(dialog);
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
			float half = (WIDTH - GAP) * 0.5f;

			btnFetch.setRect(0, pos, half, ROW);
			btnManual.setRect(half + GAP, pos, half, ROW);
			pos = btnFetch.bottom() + GAP;

			if (!rows.isEmpty()) {
				for (ModelRow row : rows) {
					row.setRect(0, pos, WIDTH, ROW);
					pos = row.bottom() + 1;
				}
			} else {
				hint.setPos(0, pos);
				pos = hint.bottom();
			}
			pos += GAP;

			int pages = pages();
			boolean paged = pages > 1;
			btnPrev.visible = btnNext.visible = pageInfo.visible = paged;
			if (paged) {
				btnPrev.setRect(0, pos, PAGER_W, ROW);
				btnNext.setRect(WIDTH - PAGER_W, pos, PAGER_W, ROW);
				btnPrev.enable(page > 0);
				btnNext.enable(page < pages - 1);
				pageInfo.text((page + 1) + "/" + pages);
				pageInfo.setPos((WIDTH - pageInfo.width()) * 0.5f, pos + (ROW - pageInfo.height()) * 0.5f);
				pos += ROW + GAP;
			}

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

	/** 思考强度选择：选项由供应商与当前模型决定。 */
	private static class WndReasoningList extends Window {

		private static final int WIDTH = 168;
		private static final int GAP = 3;
		private static final int ROW = 18;
		private static final int PAD = 4;

		interface Picked {
			void onPicked(String choice);
		}

		WndReasoningList(List<String> options, String current, final Picked picked) {
			super();

			RenderedTextBlock title = PixelScene.renderTextBlock(Messages.get(WndAISettings.class, "ai_reasoning"), 9);
			title.hardlight(TITLE_COLOR);
			title.maxWidth(WIDTH);
			title.setPos(PAD, PAD);
			add(title);

			float inner = WIDTH - 2*PAD;
			float colW = (inner - GAP) * 0.5f;
			float pos = title.bottom() + GAP;
			for (int i = 0; i < options.size(); i++) {
				final String choice = options.get(i);
				RingedButton btn = new RingedButton(
						choice.equals(current) ? RingedButton.Tone.GOLD : RingedButton.Tone.STONE,
						reasoningLabel(choice), 9) {
					@Override
					protected void onClick() {
						hide();
						picked.onPicked(choice);
					}
				};
				float x = PAD + (i % 2) * (colW + GAP);
				float y = pos + (i / 2) * (ROW + GAP);
				btn.setRect(x, y, colW, ROW);
				add(btn);
			}
			int rows = (options.size() + 1) / 2;
			pos += rows * (ROW + GAP);

			RingedButton close = new RingedButton(RingedButton.Tone.STONE, Messages.get(WndAISettings.class, "ai_cancel"), 9) {
				@Override
				protected void onClick() {
					hide();
				}
			};
			close.setRect(PAD, pos, inner, ROW);
			add(close);
			resize(WIDTH, (int) Math.ceil(close.bottom() + PAD));
		}
	}

	/** 供应商选择单独一页，双列排；主设置页固定为一行当前供应商。 */
	private static class WndProviderList extends Window {

		private static final int WIDTH = 184;
		private static final int GAP = 3;
		private static final int ROW = 18;
		private static final int PAD = 4;

		interface Picked {
			void onPicked(AiProvider provider);
		}

		WndProviderList(AiProvider current, final Picked picked) {
			super();

			RenderedTextBlock title = PixelScene.renderTextBlock(Messages.get(WndAISettings.class, "ai_provider"), 9);
			title.hardlight(TITLE_COLOR);
			title.maxWidth(WIDTH);
			title.setPos(PAD, PAD);
			add(title);

			AiProvider[] providers = AiProvider.values();
			int rows = (providers.length + 1) / 2;
			float inner = WIDTH - 2*PAD;
			float colW = (inner - GAP) * 0.5f;
			float pos = title.bottom() + GAP;
			for (int i = 0; i < providers.length; i++) {
				final AiProvider provider = providers[i];
				RingedButton.Tone tone = provider == current ? RingedButton.Tone.GOLD : RingedButton.Tone.STONE;
				RingedButton btn = new RingedButton(tone, Messages.get(WndAISettings.class, provider.messageKey()), 6) {
					@Override
					protected void onClick() {
						hide();
						picked.onPicked(provider);
					}
				};
				float x = PAD + (i % 2) * (colW + GAP);
				float y = pos + (i / 2) * (ROW + GAP);
				btn.setRect(x, y, colW, ROW);
				add(btn);
			}
			pos += rows * (ROW + GAP);

			RingedButton close = new RingedButton(RingedButton.Tone.STONE, Messages.get(WndAISettings.class, "ai_cancel"), 6) {
				@Override
				protected void onClick() {
					hide();
				}
			};
			close.setRect(PAD, pos, inner, ROW);
			add(close);
			resize(WIDTH, (int) Math.ceil(close.bottom() + PAD));
		}
	}

	/** 模型列表里的一行；点击后选中并关闭。 */
	private static class ModelRow extends RingedButton {

		private final String modelId;
		private final Picked callback;

		interface Picked {
			void onPicked(String modelId);
		}

		ModelRow(String modelId, boolean selected, Picked callback) {
			super(selected ? RingedButton.Tone.GOLD : RingedButton.Tone.STONE, modelId, 6);
			this.modelId = modelId;
			this.callback = callback;
		}

		@Override
		protected void onClick() {
			callback.onPicked(modelId);
		}
	}

}
