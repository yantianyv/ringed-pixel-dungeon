package com.shatteredpixel.shatteredpixeldungeon.ai;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 模型列表、连通性测试与托管决策。
 *
 * 请求跑在 libGDX 的网络上，回调落在渲染线程，调用方可以直接改界面。
 */
public final class AiApi {

	/** 失败原因已经是短句，可直接给玩家看。 */
	public interface Failure {
		void onFailure(String reason);
	}

	public interface ModelsCallback extends Failure {
		void onModels(List<String> modelIds);
	}

	public interface TestCallback extends Failure {
		void onResult(boolean reachable, String detail);
	}

	public interface TextCallback extends Failure {
		void onText(String text);
	}

	private static final int TIMEOUT_MS = 20000;

	private AiApi() {
	}

	/** 用当前设置去列表。 */
	public static void listModels(ModelsCallback callback) {
		AiProvider provider = AiProvider.from(SPDSettings.aiProvider());
		listModels(provider, SPDSettings.aiBaseUrl(), SPDSettings.aiApiKey(), callback);
	}

	public static void listModels(AiProvider provider, String baseUrl, String apiKey,
			ModelsCallback callback) {
		if (!provider.hasRemoteModels()) {
			List<String> ids = provider.presetModels();
			onRender(() -> {
				if (ids.isEmpty()) callback.onFailure("missing model list");
				else callback.onModels(ids);
			});
			return;
		}
		if (missingConfig(provider, baseUrl, apiKey, callback)) return;

		Net.HttpRequest request = new Net.HttpRequest(Net.HttpMethods.GET);
		request.setUrl(provider.modelsUrl(baseUrl, apiKey));
		applyHeaders(request, provider, apiKey);

		send(request, new Net.HttpResponseListener() {

			@Override
			public void handleHttpResponse(Net.HttpResponse response) {
				int status = response.getStatus().getStatusCode();
				if (status < 200 || status >= 300) {
					onRender(() -> callback.onFailure("HTTP " + status));
					return;
				}
				List<String> ids;
				try {
					ids = parseModels(provider, response.getResultAsString());
				} catch (Exception e) {
					onRender(() -> callback.onFailure(e.getClass().getSimpleName()));
					return;
				}
				if (ids.isEmpty()) {
					onRender(() -> callback.onFailure("empty model list"));
				} else {
					onRender(() -> callback.onModels(ids));
				}
			}

			@Override
			public void failed(Throwable t) {
				onRender(() -> callback.onFailure(message(t)));
			}

			@Override
			public void cancelled() {
				onRender(() -> callback.onFailure("cancelled"));
			}
		});
	}

	/** 发一条最短的对话请求，只看对方是否接受这个密钥与模型。 */
	public static void testModel(TestCallback callback) {
		AiProvider provider = AiProvider.from(SPDSettings.aiProvider());
		String baseUrl = SPDSettings.aiBaseUrl();
		String apiKey = SPDSettings.aiApiKey();
		String model = SPDSettings.aiModel();

		if (missingConfig(provider, baseUrl, apiKey, callback)) return;
		if (model.isEmpty()) {
			callback.onFailure("missing model");
			return;
		}

		Net.HttpRequest request = new Net.HttpRequest(Net.HttpMethods.POST);
		request.setUrl(provider.chatUrl(baseUrl, apiKey));
		applyHeaders(request, provider, apiKey);
		request.setHeader("Content-Type", "application/json");
		request.setContent(provider.testBody(model));

		send(request, new Net.HttpResponseListener() {

			@Override
			public void handleHttpResponse(Net.HttpResponse response) {
				int status = response.getStatus().getStatusCode();
				boolean ok = status >= 200 && status < 300;
				onRender(() -> callback.onResult(ok, "HTTP " + status));
			}

			@Override
			public void failed(Throwable t) {
				onRender(() -> callback.onFailure(message(t)));
			}

			@Override
			public void cancelled() {
				onRender(() -> callback.onFailure("cancelled"));
			}
		});
	}

	/** 用当前设置问一次，拿回一段纯文本。思考开低强度：思考链占输出额度，max_tokens 不能太小。 */
	public static void complete(String system, String user, TextCallback callback) {
		complete(system, user, null, callback);
	}

	public static void complete(String system, String user, String imageDataUrl, TextCallback callback) {
		AiProvider provider = AiProvider.from(SPDSettings.aiProvider());
		complete(provider, SPDSettings.aiBaseUrl(), SPDSettings.aiApiKey(), SPDSettings.aiModel(),
				system, user, 2048, SPDSettings.aiReasoningFor(provider.id()), imageDataUrl, callback);
	}

	public static void complete(AiProvider provider, String baseUrl, String apiKey, String model,
			String system, String user, int maxTokens, TextCallback callback) {
		complete(provider, baseUrl, apiKey, model, system, user, maxTokens, null, callback);
	}

	public static void complete(AiProvider provider, String baseUrl, String apiKey, String model,
			String system, String user, int maxTokens, String reasoningEffort, TextCallback callback) {
		complete(provider, baseUrl, apiKey, model, system, user, maxTokens, reasoningEffort, null, callback);
	}

	public static void complete(AiProvider provider, String baseUrl, String apiKey, String model,
			String system, String user, int maxTokens, String reasoningEffort, String imageDataUrl,
			TextCallback callback) {
		if (missingConfig(provider, baseUrl, apiKey, callback)) return;
		if (model == null || model.isEmpty()) {
			callback.onFailure("missing model");
			return;
		}

		Net.HttpRequest request = new Net.HttpRequest(Net.HttpMethods.POST);
		request.setUrl(provider.chatUrl(baseUrl, apiKey));
		applyHeaders(request, provider, apiKey);
		request.setHeader("Content-Type", "application/json");
		request.setContent(provider.chatBody(model, system, user, maxTokens, reasoningEffort, imageDataUrl));

		final long started = System.nanoTime();
		final Usage usage = Usage.current();
		send(request, new Net.HttpResponseListener() {
			private final AtomicBoolean finished = new AtomicBoolean();

			@Override public void handleHttpResponse(Net.HttpResponse response) {
				if (!finished.compareAndSet(false, true)) return;
				JsonValue root = null;
				String text = null;
				String error = null;
				try {
					int status = response.getStatus().getStatusCode();
					if (status < 200 || status >= 300) {
						error = "HTTP " + status;
					} else {
						String body = response.getResultAsString();
						root = new JsonReader().parse(body);
						text = parseText(provider, root);
						if (text == null || text.trim().isEmpty()) {
							error = body.contains("\"length\"") ? "reply truncated" : "empty reply";
						}
					}
				} catch (RuntimeException e) {
					error = e.getClass().getSimpleName();
				}
				completeRequest(root, text, error);
			}

			private void completeRequest(JsonValue root, String text, String error) {
				usage.record(started, provider.dialect(), root, error != null);
				if (error == null) onRender(() -> callback.onText(text.trim()));
				else onRender(() -> callback.onFailure(error));
			}

			@Override public void failed(Throwable t) {
				if (finished.compareAndSet(false, true)) completeRequest(null, null, message(t));
			}

			@Override public void cancelled() {
				if (finished.compareAndSet(false, true)) completeRequest(null, null, "cancelled");
			}
		});
	}

	private static boolean missingConfig(AiProvider provider, String baseUrl, String apiKey,
			Failure callback) {
		if (provider.needsBaseUrl() && (baseUrl == null || baseUrl.trim().isEmpty())) {
			callback.onFailure("missing base url");
			return true;
		}
		if (apiKey == null || apiKey.trim().isEmpty()) {
			callback.onFailure("missing api key");
			return true;
		}
		return false;
	}

	private static void applyHeaders(Net.HttpRequest request, AiProvider provider, String apiKey) {
		request.setTimeOut(TIMEOUT_MS);
		request.setHeader("Accept", "application/json");
		for (Map.Entry<String, String> header : provider.headers(apiKey).entrySet()) {
			request.setHeader(header.getKey(), header.getValue());
		}
	}

	private static void send(Net.HttpRequest request, Net.HttpResponseListener listener) {
		Gdx.net.sendHttpRequest(request, listener);
	}

	/**
	 * 网络回调不在渲染线程上：在那里新建文字会去打包字形、上传贴图，
	 * 得到的字形画不出来（表现为文字漏字）。一律排回渲染线程再交给调用方。
	 */
	private static void onRender(Runnable action) {
		if (Gdx.app == null) { action.run(); return; }
		ShatteredPixelDungeon.runOnRenderThread(action::run);
	}

	private static String message(Throwable t) {
		return t == null || t.getMessage() == null ? "connection failed" : t.getMessage();
	}

	private static String parseText(AiProvider provider, JsonValue root) {
		if (root == null) return null;
		if (provider.dialect() == AiProvider.Dialect.ANTHROPIC) {
			JsonValue content = root.get("content");
			if (content == null) return null;
			for (JsonValue entry = content.child; entry != null; entry = entry.next) {
				String text = entry.getString("text", null);
				if (text != null) return text;
			}
			return null;
		}
		JsonValue choices = root.get("choices");
		if (choices == null || choices.child == null) return null;
		JsonValue message = choices.child.get("message");
		return message == null ? null : message.getString("content", null);
	}

	private static List<String> parseModels(AiProvider provider, String body) {
		List<String> ids = new ArrayList<>();
		Map<String, List<String>> efforts = new HashMap<>();
		JsonValue root = new JsonReader().parse(body);
		JsonValue data = root.get("data");
		if (data == null) return ids;
		for (JsonValue entry = data.child; entry != null; entry = entry.next) {
			//数组元素多是对象，个别服务商直接给字符串
			String id = entry.isString() ? entry.asString() : entry.getString("id", null);
			if (id == null || id.isEmpty()) continue;
			if (!ids.contains(id)) ids.add(id);
			if (!entry.isObject()) continue;
			List<String> values = new ArrayList<>();
			JsonValue reasoning = entry.get("reasoning");
			if (reasoning != null && reasoning.isObject()) {
				JsonValue supported = reasoning.get("supported");
				if (supported == null || supported.asBoolean()) {
					JsonValue list = reasoning.get("efforts");
					if (list != null && list.isArray()) {
						for (JsonValue value = list.child; value != null; value = value.next) {
							if (value.isString() && !values.contains(value.asString())) values.add(value.asString());
						}
					}
				}
			}
			// 已知模型即使不支持思考也记空列表，避免回退启发式误发参数
			efforts.put(id, values);
		}
		Collections.sort(ids);
		provider.cacheModelEfforts(efforts);
		return ids;
	}

}
