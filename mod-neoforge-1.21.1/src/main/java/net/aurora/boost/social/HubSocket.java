package net.aurora.boost.social;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

final class HubSocket implements WebSocket.Listener {
	private static final Gson GSON = new Gson();
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

	interface Handler {
		void onJson(JsonObject m);

		void onBinary(int tunnelId, byte[] data, int off, int len);

		void onClosed(String reason);
	}

	private final Handler handler;
	private volatile WebSocket ws;
	private volatile boolean open;
	private volatile boolean closing;
	private CompletableFuture<?> chain = CompletableFuture.completedFuture(null);
	private final StringBuilder text = new StringBuilder();
	private final ByteArrayOutputStream bin = new ByteArrayOutputStream();
	private boolean closedNotified;

	HubSocket(String url, JsonObject hello, Handler handler) {
		this.handler = handler;
		HTTP.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(10)).buildAsync(URI.create(url), this).whenComplete((w, e) -> {
			if (e != null) closed(e.getMessage() == null ? net.aurora.boost.util.Tr.get("err.connect") : e.getMessage());
			else {
				ws = w;
				if (closing) w.abort();
				else send(hello);
			}
		});
	}

	boolean isOpen() {
		return open;
	}

	void send(JsonObject o) {
		sendText(GSON.toJson(o));
	}

	private synchronized void sendText(String s) {
		WebSocket w = ws;
		if (w == null) return;
		chain = chain.thenCompose(v -> w.sendText(s, true)).exceptionally(e -> null);
	}

	synchronized void sendBinary(int id, byte[] data, int len) {
		WebSocket w = ws;
		if (w == null || !open) return;
		ByteBuffer b = ByteBuffer.allocate(4 + len);
		b.putInt(id).put(data, 0, len).flip();
		chain = chain.thenCompose(v -> w.sendBinary(b, true)).exceptionally(e -> null);
	}

	void close() {
		closing = true;
		open = false;
		WebSocket w = ws;
		if (w != null) w.sendClose(WebSocket.NORMAL_CLOSURE, "bye");
	}

	private void closed(String reason) {
		open = false;
		synchronized (this) {
			if (closedNotified) return;
			closedNotified = true;
		}
		if (closing) return;
		handler.onClosed(reason == null ? "" : reason);
	}

	@Override
	public void onOpen(WebSocket w) {
		open = true;
		w.request(1);
	}

	@Override
	public CompletionStage<?> onText(WebSocket w, CharSequence data, boolean last) {
		text.append(data);
		if (last) {
			String s = text.toString();
			text.setLength(0);
			if (closing) {
				w.request(1);
				return null;
			}
			try {
				handler.onJson(GSON.fromJson(s, JsonObject.class));
			} catch (RuntimeException ignored) {
			}
		}
		w.request(1);
		return null;
	}

	@Override
	public CompletionStage<?> onBinary(WebSocket w, ByteBuffer data, boolean last) {
		byte[] part = new byte[data.remaining()];
		data.get(part);
		bin.write(part, 0, part.length);
		if (last) {
			byte[] all = bin.toByteArray();
			bin.reset();
			if (all.length >= 4) {
				int id = ((all[0] & 0xFF) << 24) | ((all[1] & 0xFF) << 16) | ((all[2] & 0xFF) << 8) | (all[3] & 0xFF);
				handler.onBinary(id, all, 4, all.length - 4);
			}
		}
		w.request(1);
		return null;
	}

	@Override
	public CompletionStage<?> onClose(WebSocket w, int code, String reason) {
		closed(reason);
		return null;
	}

	@Override
	public void onError(WebSocket w, Throwable error) {
		closed(error.getMessage());
	}
}
