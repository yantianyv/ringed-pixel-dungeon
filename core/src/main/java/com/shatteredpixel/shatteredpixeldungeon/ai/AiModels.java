package com.shatteredpixel.shatteredpixeldungeon.ai;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 向服务商拉取可用模型列表。
 *
 * 请求在 libGDX 的网络上跑，回调落在渲染线程，所以调用方可以放心直接改界面。
 */
public final class AiModels {

	public interface Callback {

		void onModels(List<String> modelIds);

		/** 失败原因已经是能直接给玩家看的短句。 */
		void onFailure(String reason);
	}

	private static final int TIMEOUT_MS = 15000;

	private AiModels() {
	}

	/** 用当前设置里的供应商、Base URL、密钥去拉。 */
	public static void fetch(Callback callback) {
		fetch(AiProvider.from(SPDSettings.aiProvider()), SPDSettings.aiBaseUrl(),
				SPDSettings.aiApiKey(), callback);
	}

	public static void fetch(AiProvider provider, String baseUrl, String apiKey, Callback callback) {
		if (baseUrl == null || baseUrl.trim().isEmpty()) {
			callback.onFailure("missing base url");
			return;
		}
		if (apiKey == null || apiKey.trim().isEmpty()) {
			callback.onFailure("missing api key");
			return;
		}

		Net.HttpRequest request = new Net.HttpRequest(Net.HttpMethods.GET);
		request.setUrl(provider.modelsUrl(baseUrl));
		request.setTimeOut(TIMEOUT_MS);
		request.setHeader("Authorization", provider.authorization(apiKey));
		request.setHeader("Accept", "application/json");
		for (Map.Entry<String, String> header : provider.extraHeaders().entrySet()) {
			request.setHeader(header.getKey(), header.getValue());
		}

		Gdx.net.sendHttpRequest(request, new Net.HttpResponseListener() {

			@Override
			public void handleHttpResponse(Net.HttpResponse response) {
				int status = response.getStatus().getStatusCode();
				if (status < 200 || status >= 300) {
					callback.onFailure("HTTP " + status);
					return;
				}
				List<String> ids;
				try {
					ids = parse(response.getResultAsString());
				} catch (Exception e) {
					callback.onFailure(e.getClass().getSimpleName());
					return;
				}
				if (ids.isEmpty()) {
					callback.onFailure("empty model list");
				} else {
					callback.onModels(ids);
				}
			}

			@Override
			public void failed(Throwable t) {
				callback.onFailure(t == null || t.getMessage() == null
						? "connection failed" : t.getMessage());
			}

			@Override
			public void cancelled() {
				callback.onFailure("cancelled");
			}
		});
	}

	private static List<String> parse(String body) {
		List<String> ids = new ArrayList<>();
		JsonValue root = new JsonReader().parse(body);
		JsonValue data = root.get("data");
		if (data == null) return ids;
		for (JsonValue entry = data.child; entry != null; entry = entry.next) {
			//数组元素多是对象，个别服务商直接给字符串
			String id = entry.isString() ? entry.asString() : entry.getString("id", null);
			if (id != null && !id.isEmpty() && !ids.contains(id)) ids.add(id);
		}
		Collections.sort(ids);
		return ids;
	}

}
