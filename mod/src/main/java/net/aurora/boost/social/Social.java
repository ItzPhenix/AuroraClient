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
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.HttpUtil;

public final class Social {
	public static final String DEFAULT_HUB = "wss://irgendwas.net/auroraclient/hub";
	public static final String ICON = "";
	private static final FontDescription BADGE_FONT = new FontDescription.Resource(Identifier.fromNamespaceAndPath(AuroraBoost.MOD_ID, "badges"));
	private static final FontDescription ICON_FONT = new FontDescription.Resource(Identifier.fromNamespaceAndPath(AuroraBoost.MOD_ID, "aurora"));

	public record Friend(String name, boolean online, boolean ingame, String server, String world, int players, int max, int unread) {
		public boolean hosting() {
			return world != null;
		}
	}

	private static final Set<String> aurora = ConcurrentHashMap.newKeySet();
	private static final Map<Integer, Tunnel> tunnels = new ConcurrentHashMap<>();
	private static volatile List<Friend> friends = List.of();
	private static volatile List<String> incoming = List.of();
	private static volatile List<String> outgoing = List.of();
	private static volatile int version;
	private static volatile String status = "offline";
	private static volatile String error = "";
	private static volatile boolean verified;

	public record Message(String from, long ts, String text) {
	}

	private static final Map<String, List<Message>> chats = new ConcurrentHashMap<>();
	private static final Map<String, ServerSocket> listeners = new ConcurrentHashMap<>();
	private static final Map<Integer, Socket> pending = new ConcurrentHashMap<>();
	private static final java.util.concurrent.atomic.AtomicInteger nextRef = new java.util.concurrent.atomic.AtomicInteger(1);

	private static HubSocket socket;
	private static long nextConnectAt;
	private static int failures;
	private static long lastQuery;
	private static String lastQueryKey = "";
	private static String lastPresence = "\0";
	private static String lastCosm = "\0";
	private static long lastHostUpdate;
	private static volatile int hostPort = -1;
	private static volatile java.util.Set<String> allowed = java.util.Set.of();
	private static String selfName = "";

	private Social() {
	}


	public record VoiceMember(String name, boolean voice, boolean muted, boolean deaf, boolean speaking) {
	}

	private static volatile List<VoiceMember> party = List.of();

	public static List<VoiceMember> party() {
		return party;
	}

	public static VoiceMember selfVoice() {
		for (VoiceMember m : party) if (m.voice() && m.name().equalsIgnoreCase(selfName)) return m;
		return null;
	}

	public static void voiceCmd(String cmd) {
		HubSocket s = socket;
		if (s == null || !online()) return;
		JsonObject o = new JsonObject();
		o.addProperty("t", "voice.cmd");
		o.addProperty("cmd", cmd);
		s.send(o);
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

	public static boolean isAurora(String name) {
		return name != null && aurora.contains(name.toLowerCase(Locale.ROOT));
	}

	public static List<String> auroraNearby() {
		List<String> out = new ArrayList<>();
		var conn = Minecraft.getInstance().getConnection();
		if (conn == null) return out;
		for (PlayerInfo p : conn.getOnlinePlayers()) {
			String n = p.getProfile().name();
			if (isAurora(n) && !n.equalsIgnoreCase(selfName)) out.add(n);
		}
		return out;
	}

	public static MutableComponent badge(String title) {
		return Component.literal(net.aurora.boost.feature.Cosmetics.badgeChar(title)).withStyle(st -> st.withFont(BADGE_FONT));
	}

	public static Component decorate(Component name, String playerName) {
		if (!AuroraConfig.get().showAuroraBadge || !isAurora(playerName)) return name;
		MutableComponent icon = Component.literal(ICON).withStyle(s -> s.withFont(ICON_FONT));
		var cos = net.aurora.boost.feature.Cosmetics.of(playerName, selfName);
		Component shown = styled(name, cos);
		MutableComponent out = Component.empty().append(icon).append(Component.literal(" "));
		if (!cos.title().isEmpty()) {
			out.append(badge(cos.title())).append(Component.literal(" "));
		}
		if (cos.extra().active() && cos.extra().star()) out.append(star());
		return out.append(shown);
	}

	public static MutableComponent star() {
		return Component.literal("\u2726 ").withStyle(st -> st.withColor(0xFACC15));
	}

	public static Component styled(Component name, net.aurora.boost.feature.Cosmetics.Cosm cos) {
		var extra = cos.extra();
		Component shown = name;
		int rgb = net.aurora.boost.feature.Cosmetics.rgb(cos.color());
		boolean custom = extra.active() && "custom".equals(cos.color());
		if (rgb >= 0) {
			shown = name.copy().withStyle(st -> st.withColor(rgb));
		} else if (custom || net.aurora.boost.feature.Cosmetics.isGradient(cos.color())) {
			String plain = name.getString();
			double now = System.currentTimeMillis() / 1000.0;
			MutableComponent g = Component.empty();
			for (int i = 0; i < plain.length(); i++) {
				int col = custom ? net.aurora.boost.feature.Cosmetics.custom(extra, i, now) : net.aurora.boost.feature.Cosmetics.gradient(cos.color(), i, now);
				g.append(Component.literal(String.valueOf(plain.charAt(i))).withStyle(st -> st.withColor(col)));
			}
			shown = g;
		}
		if (extra.active() && !extra.font().isEmpty()) {
			FontDescription font = nameFont(extra.font());
			shown = Component.empty().withStyle(st -> st.withFont(font)).append(shown);
		}
		return shown;
	}

	public static FontDescription nameFont(String id) {
		return new FontDescription.Resource(Identifier.fromNamespaceAndPath(AuroraBoost.MOD_ID, "name_" + id));
	}

	public static List<String> plusNames() {
		List<String> out = new ArrayList<>();
		var conn = Minecraft.getInstance().getConnection();
		if (conn == null) return out;
		for (PlayerInfo p : conn.getOnlinePlayers()) {
			String n = p.getProfile().name();
			if (isAurora(n) && net.aurora.boost.feature.Cosmetics.of(n, selfName).extra().active()) out.add(n);
		}
		return out;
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

		var cos = net.aurora.boost.feature.Cosmetics.self();
		String cosKey = cos.cape() + "|" + cos.title() + "|" + cos.color() + "|" + cos.wings() + "|" + cos.halo() + "|" + cos.trail() + "|" + cos.wing3() + "|" + cos.hat() + "|" + cos.flap() + "|" + cos.pet() + "|" + cos.aura() + "|" + cos.back() + "|" + cos.face() + "|" + cos.extra();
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
			co.addProperty("pet", cos.pet());
			co.addProperty("aura", cos.aura());
			co.addProperty("back", cos.back());
			co.addProperty("face", cos.face());
			co.addProperty("flap", cos.flap());
			var ex = cos.extra();
			co.addProperty("font", ex.font());
			co.addProperty("c1", ex.c1());
			co.addProperty("c2", ex.c2());
			co.addProperty("status", ex.status());
			co.addProperty("killfx", ex.killfx());
			co.addProperty("star", ex.star());
			socket.send(co);
		}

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

		var conn = mc.getConnection();
		if (conn != null) {
			List<String> names = new ArrayList<>();
			for (PlayerInfo p : conn.getOnlinePlayers()) names.add(p.getProfile().name());
			if (names.stream().noneMatch(n -> n.equalsIgnoreCase(selfName))) names.add(selfName);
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

	public static void restart() {
		if (socket != null) disconnect();
		nextConnectAt = 0;
		lastCosm = "";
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
		chats.clear();
		friends = List.of();
		incoming = List.of();
		outgoing = List.of();
		aurora.clear();
		lastCosm = "\0";
		party = List.of();
		for (Tunnel t : tunnels.values()) t.close(false);
		closeGuest();
		hostPort = -1;
		lastPresence = "\0";
		lastQueryKey = "";
		version++;
	}

	private static void onJson(JsonObject m) {
		String t = m.has("t") ? m.get("t").getAsString() : "";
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
			case "emote" -> {
				String who = m.has("name") ? m.get("name").getAsString() : null;
				String id = m.has("id") ? m.get("id").getAsString() : "";
				if (who != null && !who.equalsIgnoreCase(selfName)) {
					if (id.isEmpty()) net.aurora.boost.feature.Emotes.stop(who);
					else net.aurora.boost.feature.Emotes.start(who, id);
				}
			}
			case "killfx" -> net.aurora.boost.feature.KillFx.receive(m);
			case "aurora" -> {
				if (m.has("plus")) net.aurora.boost.feature.Cosmetics.setPlus(m.get("plus").getAsBoolean());
				for (String n : strings(m.getAsJsonArray("names"))) aurora.add(n.toLowerCase(Locale.ROOT));
				if (m.has("cosm") && m.get("cosm").isJsonObject()) net.aurora.boost.feature.Cosmetics.receive(m.getAsJsonObject("cosm"));
				version++;
			}
			case "dm" -> {
				String with = m.get("with").getAsString();
				Message msg = parseMessage(m.getAsJsonObject("message"));
				chats.computeIfAbsent(with.toLowerCase(Locale.ROOT), k -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(msg);
				version++;
				if (!msg.from().equalsIgnoreCase(selfName)) {
					Minecraft mc = Minecraft.getInstance();
					mc.execute(() -> {
						if (mc.player != null && AuroraConfig.get().socialEnabled && !(net.aurora.boost.compat.Compat.screen(mc) instanceof net.aurora.boost.gui.ChatScreen cs && cs.with().equalsIgnoreCase(with))) {
							mc.player.sendSystemMessage(Component.literal("§b[Aurora] §d" + msg.from() + "§f: " + msg.text()));
						}
					});
				}
			}
			case "dm.history" -> {
				List<Message> list = new java.util.concurrent.CopyOnWriteArrayList<>();
				for (JsonElement e : m.getAsJsonArray("messages")) list.add(parseMessage(e.getAsJsonObject()));
				chats.put(m.get("with").getAsString().toLowerCase(Locale.ROOT), list);
				version++;
			}
			case "party.state" -> {
				List<VoiceMember> list = new ArrayList<>();
				if (m.has("members") && m.get("members").isJsonArray()) {
					for (JsonElement e : m.getAsJsonArray("members")) {
						JsonObject o = e.getAsJsonObject();
						JsonObject v = o.has("voice") && o.get("voice").isJsonObject() ? o.getAsJsonObject("voice") : null;
						list.add(new VoiceMember(o.get("name").getAsString(), v != null,
							v != null && v.get("muted").getAsBoolean(), v != null && v.get("deaf").getAsBoolean(), v != null && v.get("speaking").getAsBoolean()));
					}
				}
				party = list;
			}
			case "toast" -> toast(m.get("text").getAsString());
			case "error" -> {
				error = m.has("msg") ? m.get("msg").getAsString() : "";
				toast(error);
			}
			case "tunnel.incoming" -> {
				int id = m.get("id").getAsInt();
				if (!m.has("guest") || !allowed(m.get("guest").getAsString())) {
					HubSocket hub = socket;
					if (hub != null) {
						JsonObject close = new JsonObject();
						close.addProperty("t", "tunnel.close");
						close.addProperty("id", id);
						hub.send(close);
					}
				} else if (hostPort > 0) {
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

	private static Message parseMessage(JsonObject o) {
		String text;
		if ("share".equals(o.has("type") ? o.get("type").getAsString() : "text")) {
			String kind = o.has("kind") ? o.get("kind").getAsString() : "";
			text = "[" + switch (kind) {
				case "screenshot" -> "Screenshot";
				case "clip" -> "Clip";
				case "modpack" -> "Modpack " + (o.has("name") ? o.get("name").getAsString() : "");
				default -> "Datei";
			} + " - im Launcher ansehen]";
		} else {
			text = o.has("text") ? o.get("text").getAsString() : "";
		}
		return new Message(o.get("from").getAsString(), o.has("ts") ? o.get("ts").getAsLong() : 0L, text);
	}

	private static List<String> strings(JsonArray a) {
		List<String> out = new ArrayList<>();
		if (a != null) for (JsonElement e : a) out.add(e.getAsString());
		return out;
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
				ss = new ServerSocket(0, 20, InetAddress.getLoopbackAddress());
				final ServerSocket server = ss;
				listeners.put(key, ss);
				Thread.ofVirtual().name("aurora-guest-" + friend).start(() -> {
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
				});
			}
		} catch (IOException e) {
			toast(net.aurora.boost.util.Tr.get("err.entrance", String.valueOf(e.getMessage())));
			return;
		}
		String addr = "127.0.0.1:" + ss.getLocalPort();
		AuroraBoost.LOGGER.info("Aurora Hub: trete der Welt von {} bei ({})", friend, addr);
		ConnectScreen.startConnecting(parent, mc, ServerAddress.parseString(addr), new ServerData(friend + "s Welt", addr, ServerData.Type.OTHER), false, null);
	}

	public static void joinServer(Minecraft mc, String ip, Screen parent) {
		ConnectScreen.startConnecting(parent, mc, ServerAddress.parseString(ip), new ServerData(ip, ip, ServerData.Type.OTHER), false, null);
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

	public static List<Message> chat(String friend) {
		return chats.getOrDefault(friend.toLowerCase(Locale.ROOT), List.of());
	}

	public static String selfName() {
		return selfName;
	}

	public static void sendEmote(String id) {
		HubSocket s = socket;
		if (s == null || !online()) return;
		JsonObject o = new JsonObject();
		o.addProperty("t", "emote.play");
		o.addProperty("id", id);
		s.send(o);
	}

	public static void sendKillFx(double x, double y, double z, String dim) {
		HubSocket s = socket;
		if (s == null || !online()) return;
		JsonObject o = new JsonObject();
		o.addProperty("t", "fx.kill");
		o.addProperty("x", x);
		o.addProperty("y", y);
		o.addProperty("z", z);
		o.addProperty("dim", dim);
		s.send(o);
	}

	public static void sendDm(String to, String text) {
		HubSocket s = socket;
		if (s == null || !online() || text.isBlank()) return;
		JsonObject o = new JsonObject();
		o.addProperty("t", "dm.send");
		o.addProperty("to", to);
		o.addProperty("text", text);
		s.send(o);
	}

	public static void requestHistory(String friend) {
		HubSocket s = socket;
		if (s == null || !online()) return;
		JsonObject o = new JsonObject();
		o.addProperty("t", "dm.history");
		o.addProperty("with", friend);
		s.send(o);
	}

	public static void markRead(String friend) {
		HubSocket s = socket;
		if (s == null || !online()) return;
		JsonObject o = new JsonObject();
		o.addProperty("t", "dm.read");
		o.addProperty("with", friend);
		s.send(o);
	}

	public static boolean allowed(String name) {
		return allowed.contains(name.toLowerCase(java.util.Locale.ROOT));
	}

	public static int allowedCount() {
		return allowed.size();
	}

	private static JsonArray allow(java.util.Collection<String> names) {
		java.util.Set<String> set = new java.util.HashSet<>();
		JsonArray arr = new JsonArray();
		for (String n : names) if (set.add(n.toLowerCase(java.util.Locale.ROOT))) arr.add(n);
		allowed = set;
		return arr;
	}

	public static void setAllowed(java.util.Collection<String> names) {
		HubSocket s = socket;
		if (hostPort <= 0 || s == null) return;
		JsonObject o = new JsonObject();
		o.addProperty("t", "host.allow");
		o.add("names", allow(names));
		s.send(o);
		version++;
	}

	public static String startHosting(Minecraft mc, java.util.Collection<String> names) {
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
		o.add("allow", allow(names));
		socket.send(o);
		version++;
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

		void start() {
			if (guest) AuroraBoost.LOGGER.info("Aurora Hub: Gast-Tunnel {} gestartet", id);
			Thread.ofVirtual().name("aurora-tunnel-" + id).start(() -> {
				try {
					if (!guest) sock.connect(new InetSocketAddress("127.0.0.1", port), 5000);
					sock.setTcpNoDelay(true);
					Thread.ofVirtual().start(this::readLoop);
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
