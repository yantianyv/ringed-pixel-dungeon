/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Ringed Pixel Dungeon
 * Copyright (C) 2025-2025 yantianyv
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.debug;

import com.shatteredpixel.shatteredpixeldungeon.api.Api;
import com.shatteredpixel.shatteredpixeldungeon.api.Command;
import com.shatteredpixel.shatteredpixeldungeon.api.Result;
import com.watabou.utils.DeviceCompat;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 本机回环上的 HTTP 适配器：把请求翻成 {@link Command}，交给 {@link Api} 执行。
 *
 * 这里不做任何游戏逻辑，只负责协议。命令本身在 {@link DebugActions} 里，
 * 与调用方是不是 HTTP 无关。
 */
public final class DebugServer {

	private static final int PORT = 8399;

	private static boolean started;

	private DebugServer() {
	}

	public static synchronized void start() {
		if (started || !DeviceCompat.isDebug()) return;
		started = true;
		Thread thread = new Thread(DebugServer::serve, "rpd-debug-server");
		thread.setDaemon(true);
		thread.start();
		System.err.println("RPD_DEBUG listening on 127.0.0.1:" + PORT);
	}

	private static void serve() {
		try (ServerSocket server = new ServerSocket(PORT, 16, InetAddress.getByName("127.0.0.1"))) {
			while (true) {
				handle(server.accept());
			}
		} catch (IOException e) {
			System.err.println("RPD_DEBUG serve: " + e);
			e.printStackTrace();
		}
	}

	private static void handle(Socket socket) {
		try (Socket s = socket;
			 BufferedInputStream in = new BufferedInputStream(s.getInputStream());
			 OutputStream out = s.getOutputStream()) {

			String request = read(in);
			if (request == null) return;
			int headerEnd = request.indexOf("\r\n\r\n");
			if (headerEnd < 0) return;

			String firstLine = request.substring(0, request.indexOf("\r\n"));
			String body = request.substring(headerEnd + 4);
			body = readBody(in, request.substring(0, headerEnd), body);

			boolean json = false;
			String result;
			if (firstLine.startsWith("GET /state")) {
				result = Api.execute("state").text();
				json = true;
			} else if (firstLine.startsWith("POST /cmd")) {
				result = runBatch(body);
			} else if (firstLine.startsWith("GET /")) {
				result = "RPD debug: GET /state, POST /cmd with one command per line\n";
			} else {
				result = "unknown endpoint";
			}

			write(out, result, json);
		} catch (Exception e) {
			System.err.println("RPD_DEBUG handle: " + e);
			e.printStackTrace();
		}
	}

	private static String read(BufferedInputStream in) throws IOException {
		byte[] buffer = new byte[8192];
		int read = in.read(buffer);
		if (read <= 0) return null;
		return new String(buffer, 0, read, StandardCharsets.ISO_8859_1);
	}

	/** 按 Content-Length 补齐请求体。 */
	private static String readBody(BufferedInputStream in, String headers, String body) throws IOException {
		int contentLength = 0;
		for (String line : headers.split("\r\n")) {
			if (line.toLowerCase(Locale.ROOT).startsWith("content-length:")) {
				contentLength = Integer.parseInt(line.substring(line.indexOf(':') + 1).trim());
			}
		}
		byte[] buffer = new byte[8192];
		while (body.getBytes(StandardCharsets.ISO_8859_1).length < contentLength) {
			int read = in.read(buffer);
			if (read <= 0) break;
			body += new String(buffer, 0, read, StandardCharsets.ISO_8859_1);
		}
		return body;
	}

	private static String runBatch(String body) {
		List<Command> commands = new ArrayList<>();
		for (String line : body.split("\\r?\\n")) {
			Command command = Command.parse(line);
			if (command != null) commands.add(command);
		}
		if (commands.isEmpty()) return "";

		StringBuilder sb = new StringBuilder();
		for (Result result : Api.executeAll(commands)) {
			sb.append(result.text()).append('\n');
		}
		return sb.toString();
	}

	private static void write(OutputStream out, String result, boolean json) throws IOException {
		byte[] bytes = result.getBytes(StandardCharsets.UTF_8);
		out.write(("HTTP/1.1 200 OK\r\nContent-Type: "
				+ (json ? "application/json" : "text/plain")
				+ "; charset=utf-8\r\nContent-Length: " + bytes.length
				+ "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1));
		out.write(bytes);
		out.flush();
	}

}
