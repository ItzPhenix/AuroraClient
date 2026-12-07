package net.aurora.boost.social;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.HttpUtil;

public final class Social {
	public static final String DEFAULT_HUB = "wss://irgendwas.net/auroraclient/hub";

	public record Friend(String name, boolean online, boolean ingame, String server, String world, int players, int max, int unread) {
		public boolean hosting() {
			return world != null;
		}
	}

	private static final Set<String> aurora = ConcurrentHashMap.newKeySet();
	private static final Map<Integer, Tunnel> tunnels = new ConcurrentHashMap<>();
	private static final Map<String, ServerSocket> listeners = new ConcurrentHashMap<>();
	private static final Map<Integer, Socket> pending = new ConcurrentHashMap<>();
	private static final java.util.concurrent.atomic.AtomicInteger nextRef = new java.util.concurrent.atomic.AtomicInteger(1);
	private static volatile List<Friend> friends = List.of();
	private static volatile List<String> incoming = List.of();
	private static volatile List<String> outgoing = List.of();
	private static volatile int version;
	private static volatile String status = "offline";
	private static volatile String error = "";
	private static volatile boolean verified;

	private static HubSocket socket;
	private static long nextConnectAt;
	private static int failures;
	private static String lastPresence = "\0";
	private static long lastHostUpdate;
	private static volatile int hostPort = -1;
	private static String selfName = "";

	private Social() {
	}


	public static List<Friend> friends() {
		return friends;
	}

	public static List<String> incoming() {
		return incoming;
	}

	public static List<String> outgoing() {
		return outgoing;
	}

	public static int version() {
		return version;
	}

	public static String status() {
		return status;
	}

	public static String error() {
		return error;
	}

	public static boolean verified() {
		return verified;
	}

	public static boolean online() {
		return "online".equals(status);
	}

	public static boolean hosting() {
		return hostPort > 0;
	}

	public static String selfName() {
		return selfName;
	}

	private static final ResourceLocation BADGE_FONT = new ResourceLocation(AuroraBoost.MOD_ID, "badges");
	private static final ResourceLocation ICON_FONT = new ResourceLocation(AuroraBoost.MOD_ID, "aurora");
	public static final String ICON = "\uE000";
	private static long lastQuery;
	private static String lastQueryKey = "";
	private static String lastCosm = "\0";

	public static Component decorate(Component name, String playerName) {
		if (!isAurora(playerName)) return name;
		MutableComponent icon = Component.literal(ICON).withStyle(st -> st.withFont(ICON_FONT));
		var cos = net.aurora.boost.feature.Cosmetics.of(playerName, selfName);
		Component shown = name;
		int rgb = net.aurora.boost.feature.Cosmetics.rgb(cos.color());
		if (rgb >= 0) {
			shown = name.copy().withStyle(st -> st.withColor(rgb));
		} else if (net.aurora.boost.feature.Cosmetics.isGradient(cos.color())) {
			String plain = name.getString();
			double now = System.currentTimeMillis() / 1000.0;
			MutableComponent g = Component.empty();
			for (int i = 0; i < plain.length(); i++) {
				int col = net.aurora.boost.feature.Cosmetics.gradient(cos.color(), i, now);
				g.append(Component.literal(String.valueOf(plain.charAt(i))).withStyle(st -> st.withColor(col)));
			}
			shown = g;
		}
		MutableComponent out = Component.empty().append(icon).append(Component.literal(" "));
		if (!cos.title().isEmpty()) {
			out.append(Component.literal(net.aurora.boost.feature.Cosmetics.badgeChar(cos.title())).withStyle(st -> st.withFont(BADGE_FONT))).append(Component.literal(" "));
		}
		return out.append(shown);
	}

	public static boolean isAurora(String name) {
		return name != null && aurora.contains(name.toLowerCase(Locale.ROOT));
	}


	public static void tick(Minecraft mc) {
		AuroraConfig cfg = AuroraConfig.get();
		long now = System.currentTimeMillis();
		if (!cfg.socialEnabled) {
			if (socket != null) disconnect();
			return;
		}
		if (socket == null) {
			if (now >= nextConnectAt && mc.getUser() != null) connect(mc);
			return;
		}
		if (!online()) return;
		selfName = mc.getUser().getName();
		aurora.add(selfName.toLowerCase(Locale.ROOT));

		String server = mc.getCurrentServer() != null && !mc.isLocalServer() ? mc.getCurrentServer().ip : null;
		if (server != null && (server.startsWith("127.0.0.1") || server.startsWith("localhost"))) server = null;
		String presence = String.valueOf(server);
		if (!presence.equals(lastPresence)) {
			lastPresence = presence;
			JsonObject o = new JsonObject();
			o.addProperty("t", "presence");
			o.addProperty("server", server);
			socket.send(o);
		}

		var cos = net.aurora.boost.feature.Cosmetics.self();
		String cosKey = cos.cape() + "|" + cos.title() + "|" + cos.color() + "|" + cos.wings() + "|" + cos.halo() + "|" + cos.trail() + "|" + cos.wing3() + "|" + cos.hat();
		if (!cosKey.equals(lastCosm)) {
			lastCosm = cosKey;
			lastQuery = 0;
			JsonObject co = new JsonObject();
			co.addProperty("t", "cosm.set");
			co.addProperty("cape", cos.cape());
			co.addProperty("title", cos.title());
			co.addProperty("color", cos.color());
			co.addProperty("wings", cos.wings());
			co.addProperty("halo", cos.halo());
			co.addProperty("trail", cos.trail());
			co.addProperty("wing3", cos.wing3());
			co.addProperty("hat", cos.hat());
			socket.send(co);
		}

		var conn = mc.getConnection();
		if (conn != null) {
			List<String> names = new ArrayList<>();
			for (PlayerInfo p : conn.getOnlinePlayers()) names.add(p.getProfile().getName());
			String key = String.join(",", names);
			if (!names.isEmpty() && (!key.equals(lastQueryKey) || now - lastQuery > 30_000)) {
				lastQueryKey = key;
				lastQuery = now;
				JsonObject o = new JsonObject();
				o.addProperty("t", "query");
				JsonArray arr = new JsonArray();
				names.forEach(arr::add);
				o.add("names", arr);
				socket.send(o);
			}
		}

		if (hostPort > 0) {
			IntegratedServer srv = mc.getSingleplayerServer();
			if (srv == null || !srv.isPublished()) {
				stopHosting(mc);
			} else if (now - lastHostUpdate > 10_000) {
				lastHostUpdate = now;
				JsonObject o = new JsonObject();
				o.addProperty("t", "host.update");
				o.addProperty("players", srv.getPlayerCount());
				socket.send(o);
			}
		}
	}

	private static void connect(Minecraft mc) {
		String name = mc.getUser().getName();
		String token = mc.getUser().getAccessToken();
		JsonObject hello = new JsonObject();
		hello.addProperty("t", "hello");
		hello.addProperty("name", name);
		hello.addProperty("kind", "mod");
		hello.addProperty("lang", net.aurora.boost.util.Tr.get("lang_code"));
		hello.addProperty("version", AuroraBoost.VERSION);
		if (token != null && token.length() > 20) hello.addProperty("token", token);
		status = "connecting";
		error = "";
		String url = System.getProperty("aurora.hub", System.getenv().getOrDefault("AURORA_HUB", DEFAULT_HUB));
		AuroraBoost.LOGGER.info("Aurora Hub: verbinde {} als {}", url, name);
		socket = new HubSocket(url, hello, new HubSocket.Handler() {
			@Override
			public void onJson(JsonObject m) {
				Social.onJson(m);
			}

			@Override
			public void onBinary(int id, byte[] data, int off, int len) {
				Tunnel t = tunnels.get(id);
				if (t != null) t.in.add(java.util.Arrays.copyOfRange(data, off, off + len));
			}

			@Override
			public void onClosed(String reason) {
				Social.onClosed(reason);
			}
		});
	}

	private static void disconnect() {
		HubSocket s = socket;
		socket = null;
		if (s != null) s.close();
		reset("offline", "");
	}

	private static void onClosed(String reason) {
		AuroraBoost.LOGGER.info("Aurora Hub: getrennt ({})", reason);
		socket = null;
		boolean permanent = reason != null && (reason.contains("Microsoft") || reason.contains("Name") || reason.contains("Ungültig"));
		reset(permanent ? "error" : "offline", reason == null ? "" : reason);
		failures = Math.min(failures + 1, 6);
		nextConnectAt = System.currentTimeMillis() + (permanent ? 600_000L : Math.min(60_000L, 2000L << failures));
	}

	private static void reset(String st, String err) {
		status = st;
		error = err;
		verified = false;
		friends = List.of();
		incoming = List.of();
		outgoing = List.of();
		aurora.clear();
		for (Tunnel t : tunnels.values()) t.close(false);
		closeGuest();
		hostPort = -1;
		lastPresence = "\0";
		version++;
	}

	private static void onJson(JsonObject m) {
		String t = m.has("t") ? m.get("t").getAsString() : "";
		if (!"state".equals(t) && !"aurora".equals(t)) diag("Hub-Nachricht " + t);
		switch (t) {
			case "welcome" -> {
				AuroraBoost.LOGGER.info("Aurora Hub: verbunden");
				status = "online";
				verified = m.has("verified") && m.get("verified").getAsBoolean();
				failures = 0;
				version++;
			}
			case "state" -> {
				List<Friend> list = new ArrayList<>();
				for (JsonElement e : m.getAsJsonArray("friends")) {
					JsonObject f = e.getAsJsonObject();
					JsonObject h = f.has("hosting") && f.get("hosting").isJsonObject() ? f.getAsJsonObject("hosting") : null;
					list.add(new Friend(f.get("name").getAsString(), f.get("online").getAsBoolean(), f.get("ingame").getAsBoolean(),
						f.has("server") && !f.get("server").isJsonNull() ? f.get("server").getAsString() : null,
						h != null ? h.get("world").getAsString() : null, h != null ? h.get("players").getAsInt() : 0, h != null ? h.get("max").getAsInt() : 0,
						f.has("unread") ? f.get("unread").getAsInt() : 0));
				}
				friends = list;
				for (String k : new ArrayList<>(listeners.keySet())) {
					if (list.stream().noneMatch(f -> f.hosting() && f.name().toLowerCase(Locale.ROOT).equals(k))) closeListener(k);
				}
				incoming = strings(m.getAsJsonArray("incoming"));
				outgoing = strings(m.getAsJsonArray("outgoing"));
				version++;
			}
			case "aurora" -> {
				for (String n : strings(m.getAsJsonArray("names"))) aurora.add(n.toLowerCase(Locale.ROOT));
				if (m.has("cosm") && m.get("cosm").isJsonObject()) net.aurora.boost.feature.Cosmetics.receive(m.getAsJsonObject("cosm"));
				version++;
			}
			case "dm" -> {
				String from = m.has("with") ? m.get("with").getAsString() : "";
				if (m.has("message") && m.get("message").isJsonObject()) {
					JsonObject msg = m.getAsJsonObject("message");
					String sender = msg.has("from") ? msg.get("from").getAsString() : from;
					if (!sender.equalsIgnoreCase(selfName) && msg.has("text")) toast(sender + ": " + msg.get("text").getAsString());
				}
			}
			case "toast" -> toast(m.get("text").getAsString());
			case "error" -> {
				error = m.has("msg") ? m.get("msg").getAsString() : "";
				toast(error);
			}
			case "tunnel.incoming" -> {
				int id = m.get("id").getAsInt();
				if (hostPort > 0) {
					Tunnel tun = new Tunnel(id, hostPort);
					tunnels.put(id, tun);
					tun.start();
				}
			}
			case "tunnel.opened" -> {
				Socket guest = pending.remove(m.get("ref").getAsInt());
				int id = m.get("id").getAsInt();
				if (guest == null) {
					JsonObject o = new JsonObject();
					o.addProperty("t", "tunnel.close");
					o.addProperty("id", id);
					if (socket != null) socket.send(o);
				} else {
					Tunnel tun = new Tunnel(id, guest);
					tunnels.put(id, tun);
					tun.start();
				}
			}
			case "tunnel.error" -> {
				for (Socket sk : pending.values()) closeQuietly(sk);
				pending.clear();
				toast(m.has("reason") ? m.get("reason").getAsString() : net.aurora.boost.util.Tr.get("err.join"));
			}
			case "tunnel.close" -> {
				Tunnel tun = tunnels.get(m.get("id").getAsInt());
				if (tun != null) tun.close(false);
			}
			default -> {
			}
		}
	}

	private static List<String> strings(JsonArray a) {
		List<String> out = new ArrayList<>();
		if (a != null) for (JsonElement e : a) out.add(e.getAsString());
		return out;
	}

	private static void chat(String text) {
		if (!AuroraConfig.get().diagnosticMode) return;
		AuroraBoost.LOGGER.info("Aurora Diagnose: {}", text);
		toast(text);
	}

	private static void diag(String text) {
		if (AuroraConfig.get().diagnosticMode) AuroraBoost.LOGGER.info("Aurora Diagnose: {}", text);
	}

	private static void toast(String text) {
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> {
			if (mc.player != null && AuroraConfig.get().socialEnabled) mc.player.sendSystemMessage(Component.literal("§b[Aurora] §f" + text));
		});
	}


	public static void friendOp(String op, String name) {
		HubSocket s = socket;
		if (s == null || !online()) return;
		JsonObject o = new JsonObject();
		o.addProperty("t", "friend." + op);
		o.addProperty("name", name);
		s.send(o);
	}

	public static void join(Minecraft mc, String friend, Screen parent) {
		HubSocket s = socket;
		if (s == null || !online()) return;
		String key = friend.toLowerCase(Locale.ROOT);
		ServerSocket ss = listeners.get(key);
		try {
			if (ss == null || ss.isClosed()) {
				ss = openEntrance();
				final ServerSocket server = ss;
				listeners.put(key, ss);
				Thread th = new Thread(() -> {
					try {
						while (!server.isClosed()) {
							Socket sk = server.accept();
							sk.setTcpNoDelay(true);
							int ref = nextRef.getAndIncrement();
							AuroraBoost.LOGGER.info("Aurora Hub: Gast-Verbindung {} fuer {}", ref, friend);
							pending.put(ref, sk);
							JsonObject o = new JsonObject();
							o.addProperty("t", "tunnel.open");
							o.addProperty("host", friend);
							o.addProperty("ref", ref);
							HubSocket cur = socket;
							if (cur != null) cur.send(o);
							else closeQuietly(pending.remove(ref));
						}
					} catch (IOException ignored) {
					}
				}, "aurora-guest-" + friend);
				th.setDaemon(true);
				th.start();
				AuroraBoost.LOGGER.info("Aurora Hub: Eingang fuer {} lauscht auf {}", friend, server.getLocalSocketAddress());
			}
		} catch (IOException e) {
			toast(net.aurora.boost.util.Tr.get("err.entrance", String.valueOf(e.getMessage())));
			return;
		}
		String addr = "127.0.0.1:" + ss.getLocalPort();
		AuroraBoost.LOGGER.info("Aurora Hub: trete der Welt von {} bei ({})", friend, addr);
		ConnectScreen.startConnecting(parent, mc, ServerAddress.parseString(addr), new ServerData(friend + "s Welt", addr, false), false);
	}

	private static ServerSocket openEntrance() throws IOException {
		ServerSocket ss = new ServerSocket(0, 20, InetAddress.getByAddress(new byte[] {127, 0, 0, 1}));
		if (!AuroraConfig.get().diagnosticMode || selfTest(ss)) return ss;
		AuroraBoost.LOGGER.warn("Aurora Hub: Eingang auf {} nicht erreichbar (Firewall/Antivirus?), versuche alle Adressen", ss.getLocalSocketAddress());
		try {
			ss.close();
		} catch (IOException ignored) {
		}
		ServerSocket any = new ServerSocket(0, 20);
		if (!selfTest(any)) AuroraBoost.LOGGER.warn("Aurora Hub: Eingang auf {} ebenfalls nicht erreichbar", any.getLocalSocketAddress());
		return any;
	}

	private static boolean selfTest(ServerSocket ss) {
		try (Socket probe = new Socket()) {
			probe.connect(new InetSocketAddress("127.0.0.1", ss.getLocalPort()), 2000);
			ss.setSoTimeout(1000);
			try (Socket got = ss.accept()) {
				AuroraBoost.LOGGER.info("Aurora Hub: Eingang-Selbsttest ok ({})", ss.getLocalSocketAddress());
				chat(net.aurora.boost.util.Tr.get("diag.ok", ss.getLocalPort()));
				return true;
			} finally {
				ss.setSoTimeout(0);
			}
		} catch (IOException e) {
			AuroraBoost.LOGGER.warn("Aurora Hub: Eingang-Selbsttest fehlgeschlagen: {}", e.toString());
			chat(net.aurora.boost.util.Tr.get("diag.fail", String.valueOf(e.getMessage())));
			try {
				ss.setSoTimeout(0);
			} catch (IOException ignored) {
			}
			return false;
		}
	}

	public static void joinServer(Minecraft mc, String ip, Screen parent) {
		ConnectScreen.startConnecting(parent, mc, ServerAddress.parseString(ip), new ServerData(ip, ip, false), false);
	}

	private static void closeListener(String key) {
		ServerSocket ss = listeners.remove(key);
		if (ss != null) {
			try {
				ss.close();
			} catch (IOException ignored) {
			}
		}
	}

	private static void closeGuest() {
		for (String k : new ArrayList<>(listeners.keySet())) closeListener(k);
		for (Socket sk : pending.values()) closeQuietly(sk);
		pending.clear();
	}

	private static void closeQuietly(Socket sk) {
		if (sk == null) return;
		try {
			sk.close();
		} catch (IOException ignored) {
		}
	}

	public static String startHosting(Minecraft mc) {
		IntegratedServer srv = mc.getSingleplayerServer();
		if (srv == null) return net.aurora.boost.util.Tr.get("err.single");
		if (!online() || socket == null) return net.aurora.boost.util.Tr.get("err.hub");
		if (!srv.isPublished()) {
			srv.setUsesAuthentication(true);
			if (!net.aurora.boost.compat.Compat.publish(srv, HttpUtil.getAvailablePort())) return net.aurora.boost.util.Tr.get("err.publish");
		}
		hostPort = srv.getPort();
		lastHostUpdate = System.currentTimeMillis();
		JsonObject o = new JsonObject();
		o.addProperty("t", "host.start");
		o.addProperty("world", srv.getWorldData().getLevelName());
		o.addProperty("max", 8);
		socket.send(o);
		return null;
	}

	public static void stopHosting(Minecraft mc) {
		if (hostPort <= 0) return;
		hostPort = -1;
		for (Tunnel t : tunnels.values()) t.close(false);
		HubSocket s = socket;
		if (s != null) {
			JsonObject o = new JsonObject();
			o.addProperty("t", "host.stop");
			s.send(o);
		}
		IntegratedServer srv = mc.getSingleplayerServer();
		if (srv != null && srv.isPublished()) net.aurora.boost.compat.Compat.unpublish(srv);
		version++;
	}


	private static final class Tunnel {
		final int id;
		final int port;
		final LinkedBlockingQueue<byte[]> in = new LinkedBlockingQueue<>();
		final Socket sock;
		final boolean guest;
		volatile boolean closed;

		Tunnel(int id, int port) {
			this.id = id;
			this.port = port;
			this.sock = new Socket();
			this.guest = false;
		}

		Tunnel(int id, Socket connected) {
			this.id = id;
			this.port = -1;
			this.sock = connected;
			this.guest = true;
		}

		private static void daemon(String name, Runnable r) {
			Thread th = new Thread(r, name);
			th.setDaemon(true);
			th.start();
		}

		void start() {
			if (guest) AuroraBoost.LOGGER.info("Aurora Hub: Gast-Tunnel {} gestartet", id);
			daemon("aurora-tunnel-" + id, () -> {
				try {
					if (!guest) sock.connect(new InetSocketAddress("127.0.0.1", port), 5000);
					sock.setTcpNoDelay(true);
					daemon("aurora-tunnel-read-" + id, this::readLoop);
					OutputStream out = sock.getOutputStream();
					while (!closed) {
						byte[] b = in.poll(1, TimeUnit.SECONDS);
						if (b != null) out.write(b);
					}
				} catch (IOException | InterruptedException e) {
					close(true);
				}
			});
		}

		private void readLoop() {
			byte[] buf = new byte[16384];
			try {
				InputStream is = sock.getInputStream();
				int n;
				while (!closed && (n = is.read(buf)) > 0) {
					HubSocket s = socket;
					if (s == null) break;
					s.sendBinary(id, buf, n);
				}
			} catch (IOException ignored) {
			}
			close(true);
		}

		void close(boolean notify) {
			if (closed) return;
			closed = true;
			tunnels.remove(id);
			try {
				sock.close();
			} catch (IOException ignored) {
			}
			HubSocket s = socket;
			if (notify && s != null) {
				JsonObject o = new JsonObject();
				o.addProperty("t", "tunnel.close");
				o.addProperty("id", id);
				s.send(o);
			}
		}
	}
}
