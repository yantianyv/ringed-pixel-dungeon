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
			String body = "{\"model\":" + modelJson
					+ ",\"messages\":[{\"role\":\"system\",\"content\":" + systemJson + "},"
					+ "{\"role\":\"user\",\"content\":" + userContent + "}]"
					+ ",\"max_tokens\":" + maxTokens
					+ ",\"stream\":false}";
			if (this == DEEPSEEK) {
				//DeepSeek 默认就是思考模式，显式打开并指定强度；思考链走 reasoning_content，不进 content
				body = body.substring(0, body.length() - 1)
						+ ",\"thinking\":{\"type\":\"enabled\"}";
				if (reasoningEffort != null) {
					body += ",\"reasoning_effort\":" + quote(reasoningEffort);
				}
				return body + "}";
			}
			return body;
		}
		//Anthropic 的 system 是顶层字段，不放在 messages 里
		return "{\"model\":" + modelJson
				+ ",\"system\":" + systemJson
				+ ",\"max_tokens\":" + maxTokens
				+ ",\"messages\":[{\"role\":\"user\",\"content\":" + userJson + "}]}";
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
