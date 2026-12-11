package com.shatteredpixel.shatteredpixeldungeon.api;

/**
 * 一次调用的结果。成功时载荷多为单行/多行文本，也可能是已经序列化好的结构化对象；
 * 失败时只带原因，不带半成品数据。
 */
public final class Result {

	private final boolean ok;
	private final Object data;
	private final String error;

	private Result(boolean ok, Object data, String error) {
		this.ok = ok;
		this.data = data;
		this.error = error;
	}

	public static Result ok(Object data) {
		return new Result(true, data, null);
	}

	public static Result fail(String error) {
		return new Result(false, null, error == null ? "unknown error" : error);
	}

	public boolean isOk() {
		return ok;
	}

	public Object data() {
		return data;
	}

	public String error() {
		return error;
	}

	/** 供文本传输直接写回的表示。 */
	public String text() {
		if (!ok) return "error: " + error;
		if (data == null) return "";
		return String.valueOf(data);
	}

}
