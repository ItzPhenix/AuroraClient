package net.aurora.boost.feature;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

public final class StreamMode {
	private StreamMode() {
	}

	public record Effect(String id, String label, boolean needsServer) {
		public String text() {
			return net.aurora.boost.util.Tr.get("stream.fx." + id);
		}
	}

	public static final List<Effect> EFFECTS = List.of(
		new Effect("chickens", "H\u00fchner!", true), new Effect("rain", "Regen", true), new Effect("night", "Nacht", true),
		new Effect("levitate", "Schweben", true), new Effect("speed", "Turbo", true), new Effect("slow", "Zeitlupe", true),
		new Effect("blind", "Dunkelheit", true), new Effect("shake", "Wackelbild", false), new Effect("spin", "Drehung", false)
	);

	public static volatile String status = "";
	public static final List<String> holo = Collections.synchronizedList(new ArrayList<>());
	public static String lastEffect = "";
	public static long lastEffectAt;
	public static List<Effect> options = List.of();
	public static final int[] votes = new int[3];
	public static long voteEnds;
	public static boolean voting;

	private static final ConcurrentLinkedQueue<String[]> inbox = new ConcurrentLinkedQueue<>();
	private static final Map<String, Long> cooldownUntil = new HashMap<>();
	private static final Map<String, Integer> voted = new HashMap<>();
	private static final Random RND = new Random();
	private static WebSocket ws;
	private static String connectedTo = "";
	private static long nextConnect;
	private static int backoff = 5_000;
	private static long cfgMtime = -1;
	private static boolean enabled;
	private static String channel = "";
	private static String mode = "commands";
	private static int cooldown = 15;
	private static int interval = 45;
	private static int tickN;
	private static long nextVote;
	public static boolean forced;
	private static int shakeTicks;
	private static int spinTicks;
	private static final List<long[]> holoTimes = new ArrayList<>();

	private static Path file() {
		String d = System.getProperty("aurora.data");
		return d == null || d.isBlank() ? null : Path.of(d, "stream.json");
	}

	private static void readConfig() {
		Path f = file();
		if (f == null) return;
		try {
			if (!Files.exists(f)) { enabled = false; return; }
			long m = Files.getLastModifiedTime(f).toMillis();
			if (m == cfgMtime) return;
			cfgMtime = m;
			JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
			enabled = o.has("enabled") && o.get("enabled").getAsBoolean();
			channel = o.has("channel") ? o.get("channel").getAsString().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "") : "";
			mode = o.has("mode") && "vote".equals(o.get("mode").getAsString()) ? "vote" : "commands";
			cooldown = o.has("cooldown") ? Math.max(3, Math.min(300, o.get("cooldown").getAsInt())) : 15;
			interval = o.has("interval") ? Math.max(15, Math.min(600, o.get("interval").getAsInt())) : 45;
			nextVote = 0;
		} catch (Exception ignored) {
			enabled = false;
		}
	}

	public static boolean active() {
		return !status.isEmpty();
	}

	public static void tick(Minecraft mc) {
		tickN++;
		if (tickN % 40 == 1) readConfig();
		if (!forced && (!enabled || channel.length() < 3)) {
			if (ws != null) disconnect();
			status = "";
			return;
		}
		long now = System.currentTimeMillis();
		if (forced) {
			status = "#test";
		} else {
			if (ws == null && now >= nextConnect) connect();
			else if (ws != null && !connectedTo.equals(channel)) disconnect();
			status = ws == null ? net.aurora.boost.util.Tr.get("stream.connecting") : "#" + channel;
		}

		String[] msg;
		int guard = 0;
		while ((msg = inbox.poll()) != null && guard++ < 40) handle(mc, msg[0], msg[1]);

		if (mc.player != null && mc.level != null) {
			if (shakeTicks > 0) {
				shakeTicks--;
				mc.player.setYRot(mc.player.getYRot() + (RND.nextFloat() - 0.5F) * 5F);
				mc.player.setXRot(Math.max(-89F, Math.min(89F, mc.player.getXRot() + (RND.nextFloat() - 0.5F) * 4F)));
			}
			if (spinTicks > 0) {
				spinTicks--;
				mc.player.setYRot(mc.player.getYRot() + 12F);
			}
			if ("vote".equals(mode)) voteTick(mc, now);
			else { voting = false; options = List.of(); }
		}
		synchronized (holoTimes) {
			holoTimes.removeIf(t -> {
				if (now > t[0]) { if (!holo.isEmpty()) holo.remove(0); return true; }
				return false;
			});
		}
	}

	private static void connect() {
		String ch = channel;
		connectedTo = ch;
		nextConnect = System.currentTimeMillis() + backoff;
		try {
			HttpClient.newHttpClient().newWebSocketBuilder()
				.buildAsync(URI.create("wss://irc-ws.chat.twitch.tv:443"), new WebSocket.Listener() {
					private final StringBuilder buf = new StringBuilder();

					@Override
					public void onOpen(WebSocket w) {
						w.sendText("CAP REQ :twitch.tv/tags", true);
						w.sendText("NICK justinfan" + (10000 + RND.nextInt(80000)), true);
						w.sendText("JOIN #" + ch, true);
						backoff = 5_000;
						w.request(1);
					}

					@Override
					public CompletionStage<?> onText(WebSocket w, CharSequence data, boolean last) {
						buf.append(data);
						if (last) {
							String all = buf.toString();
							buf.setLength(0);
							for (String line : all.split("\r?\n")) parse(w, line);
						}
						w.request(1);
						return null;
					}

					@Override
					public CompletionStage<?> onClose(WebSocket w, int code, String reason) {
						dropped(w);
						return null;
					}

					@Override
					public void onError(WebSocket w, Throwable e) {
						dropped(w);
					}
				}).thenAccept(w -> ws = w).exceptionally(e -> {
					backoff = Math.min(120_000, backoff * 2);
					return null;
				});
		} catch (RuntimeException e) {
			backoff = Math.min(120_000, backoff * 2);
		}
	}

	private static void dropped(WebSocket w) {
		if (ws == w) ws = null;
		nextConnect = System.currentTimeMillis() + backoff;
		backoff = Math.min(120_000, backoff * 2);
	}

	private static void disconnect() {
		WebSocket w = ws;
		ws = null;
		connectedTo = "";
		if (w != null) {
			try { w.sendClose(WebSocket.NORMAL_CLOSURE, "bye"); } catch (RuntimeException ignored) { }
		}
	}

	private static void parse(WebSocket w, String line) {
		if (line.startsWith("PING")) {
			w.sendText("PONG :tmi.twitch.tv", true);
			return;
		}
		int pm = line.indexOf(" PRIVMSG #");
		if (pm < 0) return;
		String user = "";
		if (line.startsWith("@")) {
			int dn = line.indexOf("display-name=");
			if (dn >= 0) {
				int e = line.indexOf(';', dn);
				user = line.substring(dn + 13, e < 0 ? line.indexOf(' ', dn) : e);
			}
		}
		if (user.isEmpty()) {
			int b = line.indexOf('!');
			int c = line.indexOf(':');
			if (c >= 0 && b > c) user = line.substring(c + 1, b);
		}
		int colon = line.indexOf(" :", pm);
		if (colon < 0) return;
		String text = line.substring(colon + 2).trim();
		if (inbox.size() < 200) inbox.add(new String[] {user.replaceAll("[^A-Za-z0-9_]", ""), text});
	}

	public static void simulate(String user, String text) {
		inbox.add(new String[] {user, text});
	}

	private static void handle(Minecraft mc, String user, String text) {
		if (mc.player == null || mc.level == null || text.isEmpty()) return;
		if ("vote".equals(mode) && voting && text.length() == 1 && text.charAt(0) >= '1' && text.charAt(0) <= '3') {
			Integer prev = voted.put(user.toLowerCase(Locale.ROOT), text.charAt(0) - '1');
			if (prev != null) votes[prev]--;
			votes[text.charAt(0) - '1']++;
			return;
		}
		if (text.charAt(0) != '!') return;
		String[] parts = text.substring(1).split("\\s+", 2);
		String cmd = parts[0].toLowerCase(Locale.ROOT);
		String arg = parts.length > 1 ? parts[1] : "";
		if (cmd.equals("holo") || cmd.equals("hologram")) {
			hologram(mc, user, arg);
			return;
		}
		if ("vote".equals(mode)) return;
		for (Effect e : EFFECTS) {
			if (!e.id().equals(cmd)) continue;
			long now = System.currentTimeMillis();
			Long until = cooldownUntil.get(e.id());
			if (until != null && now < until) return;
			if (run(mc, e, arg, user)) cooldownUntil.put(e.id(), now + cooldown * 1000L);
			return;
		}
	}

	private static void voteTick(Minecraft mc, long now) {
		if (!voting) {
			if (nextVote == 0) nextVote = now + 8_000;
			if (now < nextVote) return;
			List<Effect> pool = new ArrayList<>();
			for (Effect e : EFFECTS) if (!e.needsServer() || mc.getSingleplayerServer() != null) pool.add(e);
			if (pool.size() < 3) return;
			Collections.shuffle(pool, RND);
			options = new ArrayList<>(pool.subList(0, 3));
			votes[0] = votes[1] = votes[2] = 0;
			voted.clear();
			voting = true;
			voteEnds = now + Math.min(25, Math.max(10, interval / 2)) * 1000L;
		} else if (now >= voteEnds) {
			voting = false;
			nextVote = now + interval * 1000L;
			int best = -1, top = 0;
			List<Integer> tied = new ArrayList<>();
			for (int i = 0; i < 3; i++) {
				if (votes[i] > top) { top = votes[i]; tied.clear(); tied.add(i); } else if (votes[i] == top && top > 0) tied.add(i);
			}
			if (!tied.isEmpty()) best = tied.get(RND.nextInt(tied.size()));
			if (best >= 0) run(mc, options.get(best), "", net.aurora.boost.util.Tr.get("stream.vote"));
			else mc.player.sendSystemMessage(Component.literal("\u00a7b[Aurora] \u00a77" + net.aurora.boost.util.Tr.get("stream.novotes")));
		}
	}

	private static String clean(String s, int max) {
		StringBuilder b = new StringBuilder();
		for (char c : s.toCharArray()) {
			if (Character.isLetterOrDigit(c) || " .,!?:-_+*#@%&()".indexOf(c) >= 0) b.append(c);
			if (b.length() >= max) break;
		}
		return b.toString().trim();
	}

	private static void hologram(Minecraft mc, String user, String arg) {
		String t = clean(arg, 60);
		long now = System.currentTimeMillis();
		Long until = cooldownUntil.get("holo");
		if (t.isEmpty() || (until != null && now < until)) return;
		cooldownUntil.put("holo", now + 5_000);
		String line = user + ": " + t;
		holo.add(line);
		synchronized (holoTimes) {
			holoTimes.add(new long[] {now + 9_000});
			while (holo.size() > 4) { holo.remove(0); if (!holoTimes.isEmpty()) holoTimes.remove(0); }
		}
		mc.player.sendSystemMessage(Component.literal("\u00a75[Twitch] \u00a7d" + line));
		MinecraftServer srv = mc.getSingleplayerServer();
		if (srv != null) {
			String name = mc.player.getGameProfile().getName();
			String cmd = "execute at " + name + " run summon armor_stand ~ ~2.4 ~ {CustomName:\"" + line.replace("\"", "") + "\",CustomNameVisible:1b,Invisible:1b,NoGravity:1b,Marker:1b,Tags:[\"aurora_holo\"]}";
			server(srv, cmd);
			new Thread(() -> {
				try { Thread.sleep(9_000); } catch (InterruptedException ignored) { }
				server(srv, "kill @e[type=armor_stand,tag=aurora_holo]");
			}, "aurora-holo").start();
		}
	}

	private static void server(MinecraftServer srv, String cmd) {
		srv.execute(() -> {
			try {
				srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withSuppressedOutput(), cmd);
			} catch (RuntimeException ignored) {
			}
		});
	}

	private static boolean run(Minecraft mc, Effect e, String arg, String by) {
		MinecraftServer srv = mc.getSingleplayerServer();
		if (e.needsServer() && srv == null) return false;
		String name = mc.player.getGameProfile().getName();
		switch (e.id()) {
			case "chickens" -> {
				int n = 5;
				try { n = Math.max(1, Math.min(10, Integer.parseInt(arg.trim()))); } catch (NumberFormatException ignored) { }
				for (int i = 0; i < n; i++) server(srv, "execute at " + name + " run summon chicken ~" + (RND.nextInt(5) - 2) + " ~1 ~" + (RND.nextInt(5) - 2));
			}
			case "rain" -> server(srv, "weather rain 60");
			case "night" -> server(srv, "time set night");
			case "levitate" -> server(srv, "effect give " + name + " levitation 6 0 true");
			case "speed" -> server(srv, "effect give " + name + " speed 15 4 true");
			case "slow" -> server(srv, "effect give " + name + " slowness 10 2 true");
			case "blind" -> server(srv, "effect give " + name + " darkness 10 0 true");
			case "shake" -> shakeTicks = 160;
			case "spin" -> spinTicks = 30;
			default -> {
				return false;
			}
		}
		lastEffect = e.text() + " \u2014 " + by;
		lastEffectAt = System.currentTimeMillis();
		mc.player.sendSystemMessage(Component.literal("\u00a75[Twitch] \u00a7d" + by + " \u00a77\u2192 \u00a7f" + e.text()));
		return true;
	}
}
