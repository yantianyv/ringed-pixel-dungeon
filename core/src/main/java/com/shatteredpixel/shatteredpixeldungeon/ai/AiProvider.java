package com.shatteredpixel.shatteredpixeldungeon.ai;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 可选的模型服务商。
 *
 * 预设服务商自带接口地址；「兼容」项不填地址，由玩家自己给。
 * 对话与模型列表走哪套接口，由 {@link Dialect} 决定。
 */
public enum AiProvider {

	DEEPSEEK("deepseek", Dialect.OPENAI, "https://api.deepseek.com", "https://platform.deepseek.com/"),
	MODELFLARE("modelflare", Dialect.OPENAI, "https://modelflare.dev/v1", "https://modelflare.dev/sign-up?aff=W4l8"),
	OPENKODO("openkodo", Dialect.OPENAI, "https://api.openkodo.ai/v1", "https://openkodo.ai/?ref=OK-K58F-P2GR"),
	MIMO("mimo", Dialect.OPENAI, "https://api.xiaomimimo.com/v1", "https://mimo.mi.com?ref=FXUXLB"),
	ZHIPU("zhipu", Dialect.OPENAI, "https://open.bigmodel.cn/api/paas/v4",
			"https://www.bigmodel.cn/invite?icode=n7Q76TLGDpS%2F0%2Bf4oyfbRn3uFJ1nZ0jLLgipQkYjpcA%3D"),
	KIMI("kimi", Dialect.OPENAI, "https://api.moonshot.cn/v1",
			"https://kimi-bot.com/activities/zh-cn/invite/share?scenario=subscribe&from=share_poster&invitation_code=VPDSEA"),
	OPENCODE("opencode", Dialect.OPENAI, "https://opencode.ai/inference/openai/v1", "https://opencode.ai/"),
	MINIMAX("minimax", Dialect.OPENAI, "https://api.minimax.cn/v1", "https://platform.minimaxi.com/"),
	OPENAI_COMPATIBLE("openai", Dialect.OPENAI, null, null),
	ANTHROPIC_COMPATIBLE("anthropic", Dialect.ANTHROPIC, null, null);

	/** 兼容到哪家的接口格式。 */
	public enum Dialect {
		OPENAI,
		ANTHROPIC
	}

	/** 未设置或存了不认识的值时用哪个。 */
	public static final AiProvider FALLBACK = DEEPSEEK;

	private static final Map<String, Map<String, List<String>>> MODEL_EFFORTS = new HashMap<>();
	private static final List<String> EFFORT_CODES = Arrays.asList("off", "minimal", "low", "medium", "high", "xhigh", "max");
	private static final List<String> EFFORT_WIRE = Arrays.asList("none", "minimal", "low", "medium", "high", "xhigh", "max");

	/**
	 * Anthropic 接口要求的版本头。取官方 SDK（anthropic-sdk-python `_constants.ANTHROPIC_API_VERSION`）
	 * 在 2026-12 的值；对方改版本约定时需要跟着改。
	 */
	private static final String ANTHROPIC_VERSION = "2026-10-21";

	private final String id;
	private final Dialect dialect;
	private final String presetBaseUrl;
	private final String portalUrl;

	AiProvider(String id, Dialect dialect, String presetBaseUrl, String portalUrl) {
		this.id = id;
		this.dialect = dialect;
		this.presetBaseUrl = presetBaseUrl;
		this.portalUrl = portalUrl;
	}

	public String id() {
		return id;
	}

	public Dialect dialect() {
		return dialect;
	}

	/** 固定供应商的控制台入口；兼容项没有固定入口，为 null。 */
	public String portalUrl() {
		return portalUrl;
	}

	/** 预设服务商不需要玩家填地址。 */
	public boolean needsBaseUrl() {
		return presetBaseUrl == null;
	}

	/** 实际请求用的接口根：预设的用自己的，兼容项用玩家填的。 */
	public String baseUrl(String userBaseUrl) {
		return baseUrl(userBaseUrl, null);
	}

	/** Kimi Code 会员密钥（sk-kimi-）走 Kimi Code 网关，普通 Kimi 开放平台密钥走 Moonshot。 */
	public String baseUrl(String userBaseUrl, String apiKey) {
		if (this == KIMI && apiKey != null && apiKey.trim().startsWith("sk-kimi-")) {
			return "https://api.kimi.com/coding/v1";
		}
		String base = presetBaseUrl != null ? presetBaseUrl : (userBaseUrl == null ? "" : userBaseUrl.trim());
		while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
		return base;
	}

	public String modelsUrl(String userBaseUrl) {
		return modelsUrl(userBaseUrl, null);
	}

	public String modelsUrl(String userBaseUrl, String apiKey) {
		return baseUrl(userBaseUrl, apiKey) + "/models";
	}

	/** 智谱公开接口没有模型列表端点，用官方文档列出的在售模型。 */
	public boolean hasRemoteModels() {
		return this != ZHIPU;
	}

	public List<String> presetModels() {
		if (this == ZHIPU) return Collections.unmodifiableList(Arrays.asList("glm-5.4", "glm-5.3-flash", "glm-5.3"));
		return Collections.emptyList();
	}

	/** 记录模型列表接口声明的可用思考强度，供设置页精确显示选项。 */
	public void cacheModelEfforts(Map<String, List<String>> efforts) {
		synchronized (MODEL_EFFORTS) {
			MODEL_EFFORTS.put(id, efforts);
		}
	}

	private List<String> cachedEfforts(String model) {
		synchronized (MODEL_EFFORTS) {
			Map<String, List<String>> byModel = MODEL_EFFORTS.get(id);
			return byModel == null || model == null ? null : byModel.get(model);
		}
	}

	/** 当前供应商与模型可选的思考强度；空表示不提供设置，不发相关字段。 */
	public List<String> reasoningOptions(String model) {
		if (this == DEEPSEEK) return Arrays.asList("auto", "off", "low", "high", "max");
		if (this == OPENKODO) return openkodoOptions(model);
		if (this == MIMO) return Arrays.asList("auto", "off", "on");
		if (this == ZHIPU) return forcedThinking(model)
				? Arrays.asList("auto", "low", "high", "max")
				: Arrays.asList("auto", "off", "on");
		if (this == KIMI) {
			if (isKimiCodeModel(model)) {
				if (isKimiFixedThinking(model)) return Collections.emptyList();
				return Arrays.asList("auto", "low", "high", "max");
			}
			if (isKimiK3(model)) return Arrays.asList("auto", "low", "high", "max");
			if (isKimiOptionalThinking(model)) return Arrays.asList("auto", "off", "on");
			return Collections.emptyList();
		}
		if (this == MINIMAX) {
			if (forcedThinkingMinimax(model)) return Arrays.asList("auto", "low", "medium", "high", "max");
			if (isMinimaxDeepseekFlash(model)) return Arrays.asList("auto", "off", "low", "medium", "high", "max");
			if (isMinimaxM3(model)) return Arrays.asList("auto", "off", "on");
			return Collections.emptyList();
		}
		return Collections.emptyList();
	}

	private List<String> openkodoOptions(String model) {
		if (model == null || model.isEmpty()) return Collections.emptyList();
		List<String> efforts = cachedEfforts(model);
		if (efforts == null) {
			String id = model.toLowerCase(Locale.ROOT);
			if (id.startsWith("deepseek")) efforts = Arrays.asList("none", "low", "high", "max");
			else if (id.startsWith("claude") || id.startsWith("glm")) efforts = Arrays.asList("low", "medium", "high");
			else if (id.startsWith("gpt")) efforts = Arrays.asList("low", "medium", "high", "xhigh", "max");
			else if (id.startsWith("minimax")) efforts = Arrays.asList("low", "medium", "high", "max");
			else efforts = Arrays.asList("low", "medium", "high");
		}
		if (efforts.isEmpty()) return Collections.emptyList();
		List<String> options = new ArrayList<>();
		options.add("auto");
		for (int i = 0; i < EFFORT_CODES.size(); i++) {
			if (efforts.contains(EFFORT_WIRE.get(i))) options.add(EFFORT_CODES.get(i));
		}
		return options.size() == 1 ? Collections.emptyList() : options;
	}

	/** 模型切换后旧选择可能不再适用，统一回退到自动。 */
	public String normalizeReasoning(String model, String choice) {
		if (choice != null && reasoningOptions(model).contains(choice)) return choice;
		return "auto";
	}

	/** 一次最小对话请求的目标地址，用来验证密钥和模型通不通。 */
	public String chatUrl(String userBaseUrl, String apiKey) {
		String base = baseUrl(userBaseUrl, apiKey);
		return dialect == Dialect.OPENAI ? base + "/chat/completions" : base + "/messages";
	}

	public Map<String, String> headers(String apiKey) {
		String key = apiKey == null ? "" : apiKey.trim().replaceAll("\\s+", "");
		Map<String, String> headers = new LinkedHashMap<>();
		headers.put("Authorization", "Bearer " + key);
		if (dialect == Dialect.ANTHROPIC) {
			headers.put("anthropic-version", ANTHROPIC_VERSION);
		}
		return headers;
	}

	/** 最小请求体：一条用户消息、只要一个 token 的输出。 */
	public String testBody(String model) {
		String modelJson = quote(model);
		if (dialect == Dialect.OPENAI) {
			String options = options(model, "auto");
			return "{\"model\":" + modelJson
					+ ",\"messages\":[{\"role\":\"user\",\"content\":\"ping\"}]"
					+ ",\"" + tokenLimit(model) + "\":1,\"stream\":false"
					+ (options.isEmpty() ? "" : "," + options) + "}";
		}
		return "{\"model\":" + modelJson
				+ ",\"max_tokens\":1"
				+ ",\"messages\":[{\"role\":\"user\",\"content\":\"ping\"}]}";
	}

	/** 一次完整对话：系统提示一条、玩家输入一条。 */
	public String chatBody(String model, String system, String user, int maxTokens) {
		return chatBody(model, system, user, maxTokens, null);
	}

	/** reasoningEffort：DeepSeek 的思考强度（low/high/max），null 表示不指定。 */
	public String chatBody(String model, String system, String user, int maxTokens, String reasoningEffort) {
		return chatBody(model, system, user, maxTokens, reasoningEffort, null);
	}

	/** imageDataUrl：可选的画面截图（data:image/png;base64,...），只有 OpenAI 方言支持。 */
	public String chatBody(String model, String system, String user, int maxTokens, String reasoningEffort,
			String imageDataUrl) {
		String modelJson = quote(model);
		String systemJson = quote(system);
		String userJson = quote(user);
		if (dialect == Dialect.OPENAI) {
			String userContent = userJson;
			if (imageDataUrl != null) {
				userContent = "[{\"type\":\"text\",\"text\":" + userJson + "},"
						+ "{\"type\":\"image_url\",\"image_url\":{\"url\":" + quote(imageDataUrl) + "}}]";
			}
			String options = options(model, reasoningEffort);
			return "{\"model\":" + modelJson
					+ ",\"messages\":[{\"role\":\"system\",\"content\":" + systemJson + "},"
					+ "{\"role\":\"user\",\"content\":" + userContent + "}]"
					+ ",\"" + tokenLimit(model) + "\":" + maxTokens
					+ ",\"stream\":false"
					+ (options.isEmpty() ? "" : "," + options)
					+ "}";
		}
		//Anthropic 的 system 是顶层字段，不放在 messages 里
		return "{\"model\":" + modelJson
				+ ",\"system\":" + systemJson
				+ ",\"max_tokens\":" + maxTokens
				+ ",\"messages\":[{\"role\":\"user\",\"content\":" + userJson + "}]}";
	}

	/** MiMo、MiniMax、OpenCode 与 Kimi 新模型只认 max_completion_tokens，其余按 OpenAI 旧的 max_tokens。 */
	private String tokenLimit(String model) {
		if (this == MIMO || this == MINIMAX || this == OPENCODE) return "max_completion_tokens";
		if (this == KIMI && (isKimiK3(model) || isKimiCodeModel(model))) return "max_completion_tokens";
		return "max_tokens";
	}

	/**
	 * 思考设置：auto 沿用各家默认（能关就关、强制思考用 low）；也可显式关闭、开启或指定强度。
	 * 只发供应商官方文档列出的字段，不认识的模型不发额外参数。
	 */
	private String options(String model, String reasoning) {
		String choice = normalizeReasoning(model, reasoning);
		if (this == OPENKODO) {
			if ("auto".equals(choice)) return "";
			String effort = "off".equals(choice) ? "none" : choice;
			return "\"reasoning_effort\":" + quote(effort);
		}
		if (this == DEEPSEEK) {
			if ("off".equals(choice)) return "\"thinking\":{\"type\":\"disabled\"}";
			String level = "auto".equals(choice) ? "low" : choice;
			return "\"thinking\":{\"type\":\"enabled\"},\"reasoning_effort\":" + quote(level);
		}
		if (this == MIMO) {
			return "\"thinking\":{\"type\":\"" + ("on".equals(choice) ? "enabled" : "disabled") + "\"}";
		}
		if (this == ZHIPU) {
			if (forcedThinking(model)) {
				String level = "auto".equals(choice) ? "low" : choice;
				return "\"thinking\":{\"type\":\"enabled\"},\"reasoning_effort\":" + quote(level);
			}
			return "\"thinking\":{\"type\":\"" + ("on".equals(choice) ? "enabled" : "disabled") + "\"}";
		}
		if (this == MINIMAX) {
			if (forcedThinkingMinimax(model)) {
				String level = "auto".equals(choice) ? "low" : choice;
				return "\"thinking\":{\"type\":\"enabled\"},\"reasoning_effort\":" + quote(level);
			}
			if (isMinimaxDeepseekFlash(model)) {
				if ("auto".equals(choice) || "off".equals(choice)) return "\"thinking\":{\"type\":\"disabled\"}";
				return "\"thinking\":{\"type\":\"enabled\"},\"reasoning_effort\":" + quote(choice);
			}
			if (isMinimaxM3(model)) {
				return "\"thinking\":{\"type\":\"" + ("on".equals(choice) ? "enabled" : "disabled") + "\"}";
			}
			return "";
		}
		if (this == KIMI) {
			if (isKimiCodeModel(model)) {
				if (isKimiFixedThinking(model)) return "";
				String level = "auto".equals(choice) ? "low" : choice;
				return "\"reasoning_effort\":" + quote(level);
			}
			if (isKimiK3(model)) {
				String level = "auto".equals(choice) ? "low" : choice;
				return "\"reasoning_effort\":" + quote(level);
			}
			if (isKimiOptionalThinking(model)) {
				return "\"thinking\":{\"type\":\"" + ("on".equals(choice) ? "enabled" : "disabled") + "\"}";
			}
		}
		return "";
	}

	/** 智谱把 GLM-5.3 与 GLM-5.4 的思考改成强制开启，传 disabled 会报错。 */
	private static boolean forcedThinking(String model) {
		if (model == null) return false;
		String id = model.toLowerCase(Locale.ROOT);
		return id.startsWith("glm-5.3") || id.startsWith("glm-5.4");
	}

	private static boolean forcedThinkingMinimax(String model) {
		if (model == null) return false;
		String id = model.toLowerCase(Locale.ROOT);
		return id.startsWith("minimax-m4") || id.startsWith("minimax-m3.1") || id.startsWith("minimax-internal");
	}

	private static boolean isKimiK3(String model) {
		return model != null && model.toLowerCase(Locale.ROOT).startsWith("kimi-k3");
	}

	/** Kimi Code 会员平台的模型 ID：k3* 与 kimi-for-coding*。 */
	private static boolean isKimiCodeModel(String model) {
		if (model == null) return false;
		String id = model.toLowerCase(Locale.ROOT);
		return id.startsWith("k3") || id.startsWith("kimi-for-coding");
	}

	private static boolean isKimiFixedThinking(String model) {
		return model != null && model.toLowerCase(Locale.ROOT).startsWith("kimi-for-coding-highspeed");
	}

	private static boolean isKimiOptionalThinking(String model) {
		if (model == null) return false;
		String id = model.toLowerCase(Locale.ROOT);
		return id.startsWith("kimi-k2.6") || id.startsWith("kimi-k2.7");
	}

	private static boolean isMinimaxDeepseekFlash(String model) {
		return model != null && model.toLowerCase(Locale.ROOT).startsWith("deepseek-flash");
	}

	private static boolean isMinimaxM3(String model) {
		if (model == null) return false;
		String id = model.toLowerCase(Locale.ROOT);
		return id.startsWith("minimax-m3") && !id.startsWith("minimax-m3.1");
	}

	private static String quote(String value) {
		if (value == null) return "\"\"";
		StringBuilder sb = new StringBuilder(value.length() + 2);
		sb.append('"');
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			switch (c) {
				case '"':
					sb.append("\\\"");
					break;
				case '\\':
					sb.append("\\\\");
					break;
				case '\n':
					sb.append("\\n");
					break;
				case '\r':
					sb.append("\\r");
					break;
				case '\t':
					sb.append("\\t");
					break;
				default:
					//裸控制字符会让整个请求体变成非法 JSON
					if (c < 0x20) {
						String hex = Integer.toHexString(c);
						sb.append("\\u");
						for (int pad = hex.length(); pad < 4; pad++) sb.append('0');
						sb.append(hex);
					} else {
						sb.append(c);
					}
			}
		}
		return sb.append('"').toString();
	}

	public static AiProvider from(String id) {
		for (AiProvider provider : values()) {
			if (provider.id.equalsIgnoreCase(id)) return provider;
		}
		return FALLBACK;
	}

	public String messageKey() {
		return "ai_provider_" + id.toLowerCase(Locale.ROOT);
	}

}
