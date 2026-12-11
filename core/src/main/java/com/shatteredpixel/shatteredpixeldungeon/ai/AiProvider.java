package com.shatteredpixel.shatteredpixeldungeon.ai;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 模型服务商的接口格式。两家都用同一套「列出模型」约定，区别只在鉴权头。
 *
 * Base URL 由玩家填，含义是接口根（含版本号，例如 https://api.openai.com/v1），
 * 拉取模型列表时请求 {Base URL}/models。
 */
public enum AiProvider {

	OPENAI_COMPATIBLE("openai"),
	ANTHROPIC_COMPATIBLE("anthropic");

	/** 未设置或存了不认识的值时用哪个。 */
	public static final AiProvider FALLBACK = OPENAI_COMPATIBLE;

	/**
	 * Anthropic 接口要求的版本头。取官方 SDK（anthropic-sdk-python `_constants.ANTHROPIC_API_VERSION`）
	 * 在 2026-12 的值；对方改版本约定时需要跟着改。
	 */
	private static final String ANTHROPIC_VERSION = "2026-10-21";

	private final String id;

	AiProvider(String id) {
		this.id = id;
	}

	public String id() {
		return id;
	}

	public static AiProvider from(String id) {
		for (AiProvider provider : values()) {
			if (provider.id.equalsIgnoreCase(id)) return provider;
		}
		return FALLBACK;
	}

	/** 拉取模型列表的完整地址。 */
	public String modelsUrl(String baseUrl) {
		String base = baseUrl == null ? "" : baseUrl.trim();
		while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
		return base + "/models";
	}

	/** 除了鉴权之外，这个接口格式要求的请求头。 */
	public Map<String, String> extraHeaders() {
		Map<String, String> headers = new LinkedHashMap<>();
		if (this == ANTHROPIC_COMPATIBLE) {
			headers.put("anthropic-version", ANTHROPIC_VERSION);
		}
		return headers;
	}

	/** 鉴权头。两家当前都收 Bearer，密钥里的空白一律去掉。 */
	public String authorization(String apiKey) {
		String key = apiKey == null ? "" : apiKey.trim().replaceAll("\\s+", "");
		return "Bearer " + key;
	}

	public String messageKey() {
		return "ai_provider_" + id.toLowerCase(Locale.ROOT);
	}

}
