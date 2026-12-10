package net.aurora.boost.feature;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.util.Tr;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;

public final class SecureChat {
	private SecureChat() {
	}

	private static final String API = System.getProperty("aurora.chat.api", "https://chat.irgendwas.net/");
	private static final String JOIN = "https://sessionserver.mojang.com/session/minecraft/join";
	private static final int LOCK = 0x8B5CF6;
	private static final int TEXT = 0xE9E6FF;
	private static final int DIM = 0x9A97B5;
	private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();
	private static final ExecutorService NET = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "Aurora-SecureChat");
		t.setDaemon(true);
		return t;
	});

	private static final class Account {
		String token;
		String uid;
		String name;
		String mcName;
		String device;
		String priv;
		String pub;
		String since;
		boolean registered;
	}

	private static final class Target {
		String roomId;
		String name;
		Map<String, String> keys = new LinkedHashMap<>();
		Map<String, String> devices = new LinkedHashMap<>();
		long at;
	}

	private static Map<String, Account> accounts;
	private static PrivateKey key;
	private static String keyFor;
	private static volatile boolean linking;
	private static volatile boolean polling;
	private static long nextPoll;
	private static int failures;
	private static final Map<String, Target> TARGETS = new LinkedHashMap<>();
	private static final Set<String> SEEN = new HashSet<>();
	private static final ArrayDeque<String> SEEN_ORDER = new ArrayDeque<>();
	private static final Map<String, String> LAST_FROM = new LinkedHashMap<>();

	public static void init() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
			register(dispatcher, "sem");
			register(dispatcher, "sendencryptmessage");
		});
	}

	private static void register(CommandDispatcher<FabricClientCommandSource> d, String root) {
		SuggestionProvider<FabricClientCommandSource> players = (ctx, b) -> {
			Minecraft mc = Minecraft.getInstance();
			String me = mc.getUser() == null ? "" : mc.getUser().getName();
			if (mc.getConnection() != null) {
				for (PlayerInfo p : mc.getConnection().getOnlinePlayers()) {
					String n = p.getProfile().name();
					if (!n.equalsIgnoreCase(me) && n.toLowerCase().startsWith(b.getRemaining().toLowerCase())) b.suggest(n);
				}
			}
			for (String n : LAST_FROM.keySet()) if (n.toLowerCase().startsWith(b.getRemaining().toLowerCase())) b.suggest(n);
			return b.buildFuture();
		};
		d.register(LiteralArgumentBuilder.<FabricClientCommandSource>literal(root)
			.executes(SecureChat::help)
			.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("link").executes(c -> {
				link();
				return 1;
			}))
			.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("unlink").executes(c -> {
				unlink();
				return 1;
			}))
			.then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("status").executes(c -> {
				status();
				return 1;
			}))
			.then(RequiredArgumentBuilder.<FabricClientCommandSource, String>argument("player", StringArgumentType.word()).suggests(players)
				.executes(SecureChat::help)
				.then(RequiredArgumentBuilder.<FabricClientCommandSource, String>argument("message", StringArgumentType.greedyString()).executes(c -> {
					send(StringArgumentType.getString(c, "player"), StringArgumentType.getString(c, "message"));
					return 1;
				}))));
	}

	private static int help(CommandContext<FabricClientCommandSource> c) {
		Account a = account();
		info(Tr.get("sem.help"));
		if (a == null) info(Tr.get("sem.help_link"));
		return 1;
	}

	private static Path file() {
		String d = System.getProperty("aurora.data");
		if (d != null && !d.isBlank()) return Path.of(d, "securechat.json");
		return FabricLoader.getInstance().getConfigDir().resolve("aurora_securechat.json");
	}

	private static synchronized Map<String, Account> accounts() {
		if (accounts == null) {
			accounts = new LinkedHashMap<>();
			try {
				Path f = file();
				if (Files.exists(f)) {
					JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
					for (Map.Entry<String, JsonElement> e : o.entrySet()) accounts.put(e.getKey(), GSON.fromJson(e.getValue(), Account.class));
				}
			} catch (Exception e) {
				AuroraBoost.LOGGER.warn("AuroraChat: Zugangsdaten nicht lesbar: {}", e.toString());
			}
		}
		return accounts;
	}

	private static synchronized void save() {
		try {
			Path f = file();
			Files.createDirectories(f.getParent());
			Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
			Files.writeString(tmp, GSON.toJson(accounts()));
			Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
		} catch (Exception e) {
			AuroraBoost.LOGGER.warn("AuroraChat: Zugangsdaten nicht gespeichert: {}", e.toString());
		}
	}

	private static String me() {
		Minecraft mc = Minecraft.getInstance();
		UUID id = mc.getUser() == null ? null : mc.getUser().getProfileId();
		return id == null ? null : id.toString().replace("-", "");
	}

	private static Account account() {
		String id = me();
		if (id == null) return null;
		Account a = accounts().get(id);
		return a != null && a.token != null ? a : null;
	}

	private static synchronized PrivateKey key(Account a) throws Exception {
		if (key == null || !a.priv.equals(keyFor)) {
			key = ChatCrypto.privateFromPkcs8(a.priv);
			keyFor = a.priv;
		}
		return key;
	}

	private static JsonObject call(String api, Map<String, String> form) throws Exception {
		StringBuilder sb = new StringBuilder("mcapi=").append(URLEncoder.encode(api, StandardCharsets.UTF_8));
		for (Map.Entry<String, String> e : form.entrySet()) {
			sb.append('&').append(URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)).append('=').append(URLEncoder.encode(e.getValue() == null ? "" : e.getValue(), StandardCharsets.UTF_8));
		}
		HttpRequest req = HttpRequest.newBuilder(URI.create(API)).timeout(Duration.ofSeconds(15))
			.header("Content-Type", "application/x-www-form-urlencoded")
			.header("User-Agent", "AuroraBoost-SecureChat")
			.POST(HttpRequest.BodyPublishers.ofString(sb.toString())).build();
		HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
		if (res.statusCode() != 200) throw new IllegalStateException("HTTP " + res.statusCode());
		return JsonParser.parseString(res.body()).getAsJsonObject();
	}

	private static Map<String, String> form(String... kv) {
		Map<String, String> m = new LinkedHashMap<>();
		for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
		return m;
	}

	private static boolean ok(JsonObject o) {
		return o.has("ok") && o.get("ok").getAsBoolean();
	}

	private static String str(JsonObject o, String k) {
		return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : null;
	}

	private static void chat(Component c) {
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> {
			if (mc.level != null) Compat.chat(mc).addClientSystemMessage(c);
		});
	}

	private static MutableComponent tag() {
		return Component.literal("🔒 ").withStyle(s -> s.withColor(LOCK)).append(Component.literal("AuroraChat ").withStyle(s -> s.withColor(LOCK).withBold(true)));
	}

	private static void info(String text) {
		chat(tag().append(Component.literal(text).withStyle(s -> s.withColor(DIM))));
	}

	private static void error(String text) {
		chat(tag().append(Component.literal(text).withStyle(ChatFormatting.RED)));
	}

	private static String clean(String s) {
		StringBuilder b = new StringBuilder(s.length());
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == '§' || (c < 32 && c != ' ')) continue;
			b.append(c);
		}
		return b.length() > 1000 ? b.substring(0, 1000) + "…" : b.toString();
	}

	private static void link() {
		Minecraft mc = Minecraft.getInstance();
		if (linking) {
			info(Tr.get("sem.link_running"));
			return;
		}
		if (mc.getUser() == null || mc.getUser().getProfileId() == null) {
			error(Tr.get("sem.no_account"));
			return;
		}
		String name = mc.getUser().getName();
		UUID uuid = mc.getUser().getProfileId();
		String access = mc.getUser().getAccessToken();
		linking = true;
		info(Tr.get("sem.link_start"));
		NET.execute(() -> {
			try {
				JsonObject ch = call("challenge", form());
				String serverId = str(ch, "server_id");
				JsonObject body = new JsonObject();
				body.addProperty("accessToken", access);
				body.addProperty("selectedProfile", uuid.toString().replace("-", ""));
				body.addProperty("serverId", serverId);
				HttpResponse<String> jr = HTTP.send(HttpRequest.newBuilder(URI.create(JOIN)).timeout(Duration.ofSeconds(15))
					.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(), HttpResponse.BodyHandlers.ofString());
				if (jr.statusCode() / 100 != 2) {
					error(Tr.get("sem.mojang_failed"));
					return;
				}
				JsonObject st = call("link_start", form("ticket", str(ch, "ticket"), "name", name));
				if (!ok(st)) {
					error(Tr.get("sem.mojang_failed"));
					return;
				}
				String url = str(st, "url"), code = str(st, "code"), secret = str(st, "secret");
				chat(tag().append(Component.literal(Tr.get("sem.link_open") + " ").withStyle(s -> s.withColor(TEXT)))
					.append(Component.literal("[" + Tr.get("sem.link_button") + "]").withStyle(Style.EMPTY.withColor(LOCK).withUnderlined(true)
						.withClickEvent(new ClickEvent.OpenUrl(URI.create(url)))
						.withHoverEvent(new HoverEvent.ShowText(Component.literal(url))))));
				long end = System.currentTimeMillis() + 15 * 60_000L;
				while (System.currentTimeMillis() < end) {
					Thread.sleep(2500);
					JsonObject p = call("link_poll", form("code", code, "secret", secret));
					String state = str(p, "state");
					if ("open".equals(state)) continue;
					if (!"done".equals(state)) {
						error(Tr.get("denied".equals(state) ? "sem.link_denied" : "sem.link_expired"));
						return;
					}
					Account a = new Account();
					a.token = str(p, "token");
					JsonObject u = p.getAsJsonObject("user");
					a.uid = str(u, "id");
					a.name = str(u, "name");
					a.mcName = name;
					KeyPair kp = ChatCrypto.generate();
					a.priv = ChatCrypto.b64(kp.getPrivate().getEncoded());
					a.pub = ChatCrypto.rawPublic(kp.getPublic());
					byte[] r = new byte[12];
					new java.security.SecureRandom().nextBytes(r);
					StringBuilder hex = new StringBuilder("mc-");
					for (byte x : r) hex.append(String.format("%02x", x));
					a.device = hex.toString();
					a.since = null;
					synchronized (SecureChat.class) {
						accounts().put(uuid.toString().replace("-", ""), a);
						save();
					}
					registerDevice(a);
					chat(tag().append(Component.literal(Tr.get("sem.linked", a.name)).withStyle(s -> s.withColor(TEXT))));
					info(Tr.get("sem.help"));
					return;
				}
				error(Tr.get("sem.link_expired"));
			} catch (Exception e) {
				AuroraBoost.LOGGER.warn("AuroraChat Verknuepfung: {}", e.toString());
				error(Tr.get("sem.offline"));
			} finally {
				linking = false;
			}
		});
	}

	private static boolean registerDevice(Account a) throws Exception {
		JsonObject r = call("register_device", form("token", a.token, "device_id", a.device, "public_key", a.pub));
		if (ok(r)) {
			a.registered = true;
			save();
			return true;
		}
		if (r.has("unlinked")) dropAccount();
		return false;
	}

	private static void dropAccount() {
		String id = me();
		if (id == null) return;
		synchronized (SecureChat.class) {
			accounts().remove(id);
			save();
		}
		TARGETS.clear();
		error(Tr.get("sem.unlinked_remote"));
	}

	private static void unlink() {
		Account a = account();
		if (a == null) {
			info(Tr.get("sem.not_linked"));
			return;
		}
		NET.execute(() -> {
			try {
				call("unlink", form("token", a.token));
			} catch (Exception ignored) {
			}
			String id = me();
			synchronized (SecureChat.class) {
				if (id != null) accounts().remove(id);
				save();
			}
			synchronized (TARGETS) {
				TARGETS.clear();
			}
			info(Tr.get("sem.unlinked"));
		});
	}

	private static void status() {
		Account a = account();
		if (a == null) {
			info(Tr.get("sem.not_linked"));
			info(Tr.get("sem.help_link"));
			return;
		}
		NET.execute(() -> {
			try {
				JsonObject r = call("me", form("token", a.token));
				if (!ok(r)) {
					if (r.has("unlinked")) dropAccount();
					else error(str(r, "msg"));
					return;
				}
				info(Tr.get("sem.status", str(r.getAsJsonObject("user"), "name"), a.mcName));
			} catch (Exception e) {
				error(Tr.get("sem.offline"));
			}
		});
	}

	private static String targetQuery(String player) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.getConnection() != null) {
			PlayerInfo p = mc.getConnection().getPlayerInfo(player);
			if (p != null) return p.getProfile().id().toString().replace("-", "");
		}
		return player;
	}

	private static Target prepare(Account a, String player) throws Exception {
		String k = player.toLowerCase();
		synchronized (TARGETS) {
			Target t = TARGETS.get(k);
			if (t != null && System.currentTimeMillis() - t.at < 60_000L) return t;
		}
		JsonObject r = call("prepare", form("token", a.token, "target", targetQuery(player)));
		if (!ok(r)) {
			if (r.has("unlinked")) {
				dropAccount();
				return null;
			}
			String msg = str(r, "msg");
			if ("not_linked".equals(msg)) error(Tr.get("sem.target_missing", player));
			else if ("self".equals(msg)) error(Tr.get("sem.self"));
			else error(msg == null ? Tr.get("sem.offline") : msg);
			return null;
		}
		Target t = new Target();
		t.roomId = str(r, "room_id");
		JsonObject tu = r.getAsJsonObject("target");
		t.name = str(tu, "mc") != null ? str(tu, "mc") : str(tu, "name");
		for (Map.Entry<String, JsonElement> e : r.getAsJsonObject("keys").entrySet()) {
			if (!e.getValue().isJsonNull()) t.keys.put(e.getKey(), e.getValue().getAsString());
		}
		for (Map.Entry<String, JsonElement> e : r.getAsJsonObject("devices").entrySet()) {
			if (!e.getValue().isJsonObject()) continue;
			for (Map.Entry<String, JsonElement> d : e.getValue().getAsJsonObject().entrySet()) t.devices.put(e.getKey() + ":" + d.getKey(), d.getValue().getAsString());
		}
		t.devices.put(a.uid + ":" + a.device, a.pub);
		t.at = System.currentTimeMillis();
		synchronized (TARGETS) {
			TARGETS.put(k, t);
		}
		return t;
	}

	private static void send(String player, String message) {
		Account a = account();
		if (a == null) {
			error(Tr.get("sem.not_linked"));
			info(Tr.get("sem.help_link"));
			return;
		}
		String text = message.strip();
		if (text.isEmpty()) return;
		NET.execute(() -> {
			try {
				if (!a.registered && !registerDevice(a)) return;
				Target t = prepare(a, player);
				if (t == null) return;
				String env = ChatCrypto.envelope(text, key(a), a.pub, t.keys, t.devices);
				JsonObject r = call("send", form("token", a.token, "room_id", t.roomId, "env", env));
				if (!ok(r)) {
					synchronized (TARGETS) {
						TARGETS.remove(player.toLowerCase());
					}
					error(str(r, "msg") == null ? Tr.get("sem.offline") : str(r, "msg"));
					return;
				}
				remember(str(r, "id"));
				chat(tag().append(Component.literal(Tr.get("sem.to", t.name) + " ").withStyle(s -> s.withColor(DIM)))
					.append(Component.literal(clean(text)).withStyle(s -> s.withColor(TEXT))));
			} catch (Exception e) {
				AuroraBoost.LOGGER.warn("AuroraChat Senden: {}", e.toString());
				error(Tr.get("sem.offline"));
			}
		});
	}

	private static void remember(String id) {
		if (id == null || !SEEN.add(id)) return;
		SEEN_ORDER.add(id);
		while (SEEN_ORDER.size() > 600) SEEN.remove(SEEN_ORDER.poll());
	}

	public static void tick(Minecraft mc) {
		if (mc.level == null || polling || linking) return;
		long now = System.currentTimeMillis();
		if (now < nextPoll) return;
		Account a = account();
		if (a == null) {
			nextPoll = now + 5000;
			return;
		}
		polling = true;
		nextPoll = now + Math.min(60_000L, 4000L << Math.min(4, failures));
		NET.execute(() -> {
			try {
				poll(a);
				failures = 0;
			} catch (Exception e) {
				failures++;
			} finally {
				polling = false;
			}
		});
	}

	private static void poll(Account a) throws Exception {
		if (!a.registered && !registerDevice(a)) return;
		String since = a.since;
		if (since != null) {
			try {
				LocalDateTime t = LocalDateTime.parse(since, TS);
				if (t.isBefore(LocalDateTime.now().minusDays(3))) since = null;
			} catch (Exception e) {
				since = null;
			}
		}
		JsonObject r = call("inbox", form("token", a.token, "since", since == null ? "" : since));
		if (!ok(r)) {
			if (r.has("unlinked")) dropAccount();
			return;
		}
		boolean any = false;
		for (JsonElement el : r.getAsJsonArray("messages")) {
			JsonObject m = el.getAsJsonObject();
			String id = str(m, "id");
			if (id == null || SEEN.contains(id)) continue;
			remember(id);
			JsonObject from = m.getAsJsonObject("from");
			String who = str(from, "mc") != null ? str(from, "mc") : str(from, "name");
			String text;
			boolean okText = true;
			try {
				text = ChatCrypto.open(JsonParser.parseString(str(m, "env")).getAsJsonObject(), a.uid + ":" + a.device, a.uid, key(a));
			} catch (Exception e) {
				text = Tr.get("sem.undecryptable");
				okText = false;
			}
			if (str(from, "mc") != null) LAST_FROM.put(str(from, "mc"), str(from, "id"));
			String reply = str(from, "mc") != null ? "/sem " + str(from, "mc") + " " : null;
			MutableComponent name = Component.literal(who).withStyle(s -> {
				Style st = s.withColor(LOCK).withBold(true);
				if (reply != null) st = st.withClickEvent(new ClickEvent.SuggestCommand(reply)).withHoverEvent(new HoverEvent.ShowText(Component.literal(Tr.get("sem.reply"))));
				return st;
			});
			final String shown = clean(text);
			final boolean good = okText;
			chat(Component.literal("🔒 ").withStyle(s -> s.withColor(LOCK)).append(name).append(Component.literal(" » ").withStyle(s -> s.withColor(DIM)))
				.append(Component.literal(shown).withStyle(s -> good ? s.withColor(TEXT) : s.withColor(DIM).withItalic(true))));
			any = true;
		}
		String now = str(r, "now");
		if (now != null) {
			a.since = now;
			save();
		}
		if (any) Minecraft.getInstance().execute(() -> Compat.uiSound(SoundEvents.NOTE_BLOCK_CHIME, 1.4F, 0.8F));
	}
}
