package net.aurora.boost.feature;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.compat.AuroraTexture;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.resources.ResourceLocation;

public final class DiscordVoice {
	private DiscordVoice() {
	}

	public record Member(String id, String name, String avatar, boolean mute, boolean deaf, boolean speaking) {
	}

	public record State(boolean enabled, boolean connected, String channel, List<Member> members) {
	}

	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
	private static volatile State state = new State(false, false, null, List.of());
	private static final Map<String, ResourceLocation> AVATARS = new ConcurrentHashMap<>();
	private static final Map<String, BufferedImage> PENDING = new ConcurrentHashMap<>();
	private static final Map<String, Boolean> LOADING = new ConcurrentHashMap<>();
	private static Thread poller;

	public static boolean active() {
		AuroraConfig c = AuroraConfig.get();
		return c.discordOverlay && c.discordOverlayShown && AuthRefresh.available();
	}

	public static State state() {
		ensure();
		return state;
	}

	private static synchronized void ensure() {
		if (poller != null || !AuthRefresh.available()) return;
		poller = new Thread(DiscordVoice::loop, "Aurora-Discord");
		poller.setDaemon(true);
		poller.start();
	}

	private static void loop() {
		while (true) {
			try {
				if (active()) poll();
				Thread.sleep(active() ? 350 : 2000);
			} catch (InterruptedException e) {
				return;
			} catch (Exception e) {
				state = new State(false, false, null, List.of());
				try {
					Thread.sleep(3000);
				} catch (InterruptedException ie) {
					return;
				}
			}
		}
	}

	private static void poll() throws Exception {
		HttpRequest req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + System.getProperty("aurora.authport") + "/discord"))
			.timeout(Duration.ofSeconds(2))
			.header("X-Aurora-Key", System.getProperty("aurora.authkey"))
			.GET().build();
		HttpResponse<String> r = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
		if (r.statusCode() != 200) {
			state = new State(false, false, null, List.of());
			return;
		}
		JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
		List<Member> out = new ArrayList<>();
		if (o.has("members")) for (JsonElement e : o.getAsJsonArray("members")) {
			JsonObject m = e.getAsJsonObject();
			out.add(new Member(str(m, "id"), str(m, "name"), str(m, "avatar"), bool(m, "mute"), bool(m, "deaf"), bool(m, "speaking")));
		}
		String ch = o.has("channel") && !o.get("channel").isJsonNull() ? o.get("channel").getAsString() : null;
		state = new State(bool(o, "enabled"), bool(o, "connected"), ch, out);
		for (Member m : out) if (!m.avatar().isEmpty() && !AVATARS.containsKey(m.id()) && LOADING.putIfAbsent(m.id(), true) == null) loadAvatar(m);
	}

	private static void loadAvatar(Member m) {
		HTTP.sendAsync(HttpRequest.newBuilder(URI.create(m.avatar())).timeout(Duration.ofSeconds(6)).GET().build(), HttpResponse.BodyHandlers.ofByteArray()).thenAccept(r -> {
			try {
				BufferedImage img = javax.imageio.ImageIO.read(new ByteArrayInputStream(r.body()));
				if (img != null) PENDING.put(m.id(), img);
			} catch (Exception e) {
				AuroraBoost.LOGGER.debug("Discord-Avatar nicht ladbar: {}", e.toString());
			}
		});
	}

	public static ResourceLocation avatar(String id) {
		BufferedImage img = PENDING.remove(id);
		if (img != null) {
			int s = 64;
			AuroraTexture t = new AuroraTexture("aurora_discord_" + id, s, s);
			var pix = t.getPixels();
			for (int y = 0; y < s; y++) for (int x = 0; x < s; x++) {
				double dx = x - s / 2.0 + 0.5, dy = y - s / 2.0 + 0.5;
				double d = Math.sqrt(dx * dx + dy * dy);
				int argb = img.getRGB(x * img.getWidth() / s, y * img.getHeight() / s);
				int a = d > s / 2.0 ? 0 : d > s / 2.0 - 1.5 ? (int) (255 * (s / 2.0 - d) / 1.5) : 255;
				net.aurora.boost.compat.Img.set(pix, x, y, (Math.min(a, (argb >>> 24) & 0xFF) << 24) | (argb & 0xFFFFFF));
			}
			t.upload();
			ResourceLocation tid = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "discord/" + id);
			t.register(tid);
			AVATARS.put(id, tid);
		}
		return AVATARS.get(id);
	}

	public static void toggle() {
		AuroraConfig c = AuroraConfig.get();
		c.discordOverlayShown = !c.discordOverlayShown;
		AuroraConfig.markDirty();
	}

	private static String str(JsonObject o, String k) {
		return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
	}

	private static boolean bool(JsonObject o, String k) {
		return o.has(k) && !o.get(k).isJsonNull() && o.get(k).getAsBoolean();
	}
}
