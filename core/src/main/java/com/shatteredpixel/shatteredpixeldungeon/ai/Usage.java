package com.shatteredpixel.shatteredpixeldungeon.ai;

import com.badlogic.gdx.utils.JsonValue;

/** 请求持有发起时的统计对象，迟到的响应不会计入下一局。 */
public final class Usage {
	private static volatile Usage session = new Usage();
	private final Tokens input = new Tokens(), output = new Tokens(), total = new Tokens();
	private int calls, failed, cacheSamples;
	private long hits, misses, writes;
	private long elapsedMs;

	private Usage() {}
	static Usage current() { return session; }
	public static void reset() { session = new Usage(); }
	public static String summary() { return session.snapshot(); }

	synchronized void record(long start, AiProvider.Dialect dialect, JsonValue root, boolean error) {
		calls++;
		if (error) failed++;
		elapsedMs += (System.nanoTime() - start) / 1_000_000L;
		JsonValue usage = root != null && root.isObject() ? root.get("usage") : null;
		if (usage == null || !usage.isObject()) return;
		boolean anthropic = dialect == AiProvider.Dialect.ANTHROPIC;
		input.add(usage.get(anthropic ? "input_tokens" : "prompt_tokens"));
		output.add(usage.get(anthropic ? "output_tokens" : "completion_tokens"));
		total.add(usage.get("total_tokens"));
		if (!anthropic) recordCache(usage);
	}

	private void recordCache(JsonValue usage) {
		long hit = count(usage.get("prompt_cache_hit_tokens"));
		JsonValue details = usage.get("prompt_tokens_details");
		boolean detailed = details != null && details.isObject();
		if (hit < 0 && detailed) {
			hit = count(details.get("cached_tokens"));
			//只报告了缓存写入、没带 cached_tokens 时视为本次零命中
			if (hit < 0 && count(details.get("cache_write_tokens")) >= 0) hit = 0;
		}
		if (hit < 0) return;
		long miss = count(usage.get("prompt_cache_miss_tokens"));
		long prompt = count(usage.get("prompt_tokens"));
		long write = count(details != null && details.isObject() ? details.get("cache_write_tokens") : null);
		if (write < 0) write = 0;
		if (prompt >= 0) {
			//Kimi 把缓存写入也算进 prompt_tokens，与命中、未命中三互斥
			if (hit > prompt || hit + write > prompt) return;
			long uncached = prompt - hit - write;
			if (miss >= 0 && miss != uncached) return;
			miss = uncached;
		}
		if (miss < 0) return;
		hits += hit;
		misses += miss;
		writes += write;
		cacheSamples++;
	}

	private static long count(JsonValue value) {
		return value != null && value.isLong() && value.asLong() >= 0 ? value.asLong() : -1;
	}

	synchronized String cacheRate() {
		long total = hits + misses + writes;
		return total == 0 ? null : Math.round(1000d * hits / total) / 10d + "%";
	}

	private synchronized String snapshot() {
		String rate = cacheRate();
		return "calls=" + calls + " failed=" + failed + " input=" + input + " output=" + output
				+ " total=" + total + " cache=" + (rate == null ? "?" : rate) + " samples=" + cacheSamples
				+ (cacheSamples == 0 ? "" : " hit=" + hits + " miss=" + misses + (writes == 0 ? "" : " write=" + writes))
				+ " avgMs=" + (calls == 0 ? "?" : elapsedMs / calls);
	}

	/** 每个字段独立统计：合计/有该字段的响应数。 */
	private static final class Tokens {
		long sum;
		int known;
		void add(JsonValue value) {
			long tokens = count(value);
			if (tokens >= 0) {
				sum += tokens;
				known++;
			}
		}
		@Override public String toString() { return known == 0 ? "?" : sum + "/" + known; }
	}
}
