package com.shatteredpixel.shatteredpixeldungeon.ai;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 可选的模型服务商。
 *
 * 预设服务商自带接口地址；「兼容」项不填地址，由玩家自己给。
 * 对话与模型列表走哪套接口，由 {@link Dialect} 决定。
 */
public enum AiProvider {

	DEEPSEEK("deepseek", Dialect.OPENAI, "https://api.deepseek.com"),
	OPENAI_COMPATIBLE("openai", Dialect.OPENAI, null),
	ANTHROPIC_COMPATIBLE("anthropic", Dialect.ANTHROPIC, null);

	/** 兼容到哪家的接口格式。 */
	public enum Dialect {
		OPENAI,
		ANTHROPIC
	}

	/** 未设置或存了不认识的值时用哪个。 */
	public static final AiProvider FALLBACK = DEEPSEEK;

	/**
	 * Anthropic 接口要求的版本头。取官方 SDK（anthropic-sdk-python `_constants.ANTHROPIC_API_VERSION`）
	 * 在 2026-12 的值；对方改版本约定时需要跟着改。
	 */
	private static final String ANTHROPIC_VERSION = "2026-10-21";

	private final String id;
	private final Dialect dialect;
	private final String presetBaseUrl;

	AiProvider(String id, Dialect dialect, String presetBaseUrl) {
		this.id = id;
		this.dialect = dialect;
		this.presetBaseUrl = presetBaseUrl;
	}

	public String id() {
		return id;
	}

	public Dialect dialect() {
		return dialect;
	}

	/** 预设服务商不需要玩家填地址。 */
	public boolean needsBaseUrl() {
		return presetBaseUrl == null;
	}

	/** 实际请求用的接口根：预设的用自己的，兼容项用玩家填的。 */
	public String baseUrl(String userBaseUrl) {
		String base = presetBaseUrl != null ? presetBaseUrl : (userBaseUrl == null ? "" : userBaseUrl.trim());
		while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
		return base;
	}

	public String modelsUrl(String userBaseUrl) {
		return baseUrl(userBaseUrl) + "/models";
	}

	/** 一次最小对话请求的目标地址，用来验证密钥和模型通不通。 */
	public String chatUrl(String userBaseUrl) {
		String base = baseUrl(userBaseUrl);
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
			return "{\"model\":" + modelJson
					+ ",\"messages\":[{\"role\":\"user\",\"content\":\"ping\"}]"
					+ ",\"max_tokens\":1,\"stream\":false}";
		}
		return "{\"model\":" + modelJson
				+ ",\"max_tokens\":1"
				+ ",\"messages\":[{\"role\":\"user\",\"content\":\"ping\"}]}";
	}

	private static String quote(String value) {
		return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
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
