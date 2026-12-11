package com.shatteredpixel.shatteredpixeldungeon.ai;

/**
 * 可选作 AI 模型来源的供应商。
 *
 * 这里只登记「有哪些可选」；调用地址、模型名、计费口径属于具体功能接入时的事。
 */
public enum AiProvider {

	OPENAI("openai"),
	DEEPSEEK("deepseek"),
	ANTHROPIC("anthropic");

	/** 未设置或存了不认识的值时用哪个。 */
	public static final AiProvider FALLBACK = DEEPSEEK;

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

}
