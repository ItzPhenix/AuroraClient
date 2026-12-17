package net.aurora.boost.feature;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import net.aurora.boost.AuroraBoost;
import net.minecraft.client.Minecraft;
import net.aurora.boost.compat.AuroraTexture;
import net.minecraft.resources.ResourceLocation;

public final class MediaInfo {
	private MediaInfo() {
	}

	public record Track(String title, String artist, String app, boolean playing, double pos, double dur, long at, boolean canPrev, boolean canNext) {
		public double position() {
			if (!playing || at <= 0) return pos;
			double p = pos + (System.currentTimeMillis() - at) / 1000.0;
			return dur > 0 ? Math.min(dur, p) : p;
		}
	}

	private static final ResourceLocation COVER = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "media_cover");
	private static volatile Track track;
	private static volatile BufferedImage pendingCover;
	private static volatile boolean coverReady;
	private static Process proc;
	private static OutputStream cmdOut;
	private static long lastUse;
	private static long startedAt;
	private static long linuxPoll;
	private static boolean failed;
	private static AuroraTexture coverTex;

	public static boolean supported() {
		String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		return os.contains("win") || os.contains("linux");
	}

	private static boolean windows() {
		return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
	}

	public static Track track() {
		touch();
		return track;
	}

	public static ResourceLocation cover() {
		BufferedImage img = pendingCover;
		if (img != null) {
			pendingCover = null;
			upload(img);
		}
		return coverReady ? COVER : null;
	}

	private static void upload(BufferedImage img) {
		try {
			int s = 128;
			if (coverTex == null) {
				coverTex = new AuroraTexture("aurora_media_cover", s, s);
				coverTex.register(COVER);
			}
			int w = img.getWidth(), h = img.getHeight();
			int side = Math.min(w, h);
			int ox = (w - side) / 2, oy = (h - side) / 2;
			var pix = coverTex.getPixels();
			double r = s * 0.14;
			for (int y = 0; y < s; y++) for (int x = 0; x < s; x++) {
				int rgb = img.getRGB(ox + x * side / s, oy + y * side / s) & 0xFFFFFF;
				double dx = Math.max(0, Math.max(r - (x + 0.5), (x + 0.5) - (s - r)));
				double dy = Math.max(0, Math.max(r - (y + 0.5), (y + 0.5) - (s - r)));
				double d = Math.sqrt(dx * dx + dy * dy) - r;
				int a = d <= -0.75 ? 255 : d >= 0.75 ? 0 : (int) Math.round(255 * (0.75 - d) / 1.5);
				net.aurora.boost.compat.Img.set(pix, x, y, (a << 24) | rgb);
			}
			coverTex.upload();
			coverReady = true;
		} catch (RuntimeException e) {
			coverReady = false;
		}
	}

	private static synchronized void touch() {
		lastUse = System.currentTimeMillis();
		if (failed || !supported()) return;
		if (windows()) {
			if (proc == null || !proc.isAlive()) {
				if (startedAt > 0 && System.currentTimeMillis() - startedAt < 15000) return;
				startedAt = System.currentTimeMillis();
				Thread.ofVirtual().start(MediaInfo::start);
			}
		} else if (System.currentTimeMillis() - linuxPoll > 1000) {
			linuxPoll = System.currentTimeMillis();
			Thread.ofVirtual().start(MediaInfo::pollLinux);
		}
	}

	public static void tick() {
		if (proc != null && System.currentTimeMillis() - lastUse > 20000) stop();
	}

	private static void start() {
		try {
			Path script = Files.createTempFile("aurora-media", ".ps1");
			try (InputStream in = MediaInfo.class.getResourceAsStream("/assets/aurora_boost/media/smtc.ps1")) {
				if (in == null) {
					failed = true;
					return;
				}
				Files.write(script, in.readAllBytes());
			}
			script.toFile().deleteOnExit();
			ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-File", script.toString());
			pb.redirectErrorStream(true);
			proc = pb.start();
			cmdOut = proc.getOutputStream();
			Process p = proc;
			Thread t = new Thread(() -> read(p), "Aurora-Media");
			t.setDaemon(true);
			t.start();
		} catch (Exception e) {
			AuroraBoost.LOGGER.warn("Medien-Anzeige nicht verfuegbar: {}", e.toString());
			failed = true;
		}
	}

	private static void read(Process p) {
		try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
			String line;
			while ((line = r.readLine()) != null) {
				line = line.trim();
				if (!line.startsWith("{")) continue;
				try {
					JsonObject o = JsonParser.parseString(line).getAsJsonObject();
					if (o.has("none")) {
						track = null;
						continue;
					}
					if (o.has("error")) continue;
					track = new Track(str(o, "title"), str(o, "artist"), str(o, "app"), o.has("playing") && o.get("playing").getAsBoolean(),
						num(o, "pos"), num(o, "dur"), o.has("playing") && o.get("playing").getAsBoolean() ? (num(o, "at") > 0 ? (long) num(o, "at") : System.currentTimeMillis()) : 0, !o.has("prev") || o.get("prev").getAsBoolean(), !o.has("next") || o.get("next").getAsBoolean());
					if (o.has("thumb")) decodeCover(Base64.getDecoder().decode(o.get("thumb").getAsString()));
				} catch (RuntimeException ignored) {
				}
			}
		} catch (Exception ignored) {
		}
	}

	private static void decodeCover(byte[] data) {
		try {
			BufferedImage img = javax.imageio.ImageIO.read(new ByteArrayInputStream(data));
			if (img != null) pendingCover = img;
			else coverReady = false;
		} catch (Exception e) {
			coverReady = false;
		}
	}

	private static String str(JsonObject o, String k) {
		return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
	}

	private static double num(JsonObject o, String k) {
		try {
			return o.has(k) ? o.get(k).getAsDouble() : 0;
		} catch (RuntimeException e) {
			return 0;
		}
	}

	private static void pollLinux() {
		String out = run(List.of("playerctl", "metadata", "--format", "{{status}}\t{{title}}\t{{artist}}\t{{position}}\t{{mpris:length}}\t{{playerName}}"));
		if (out == null || out.isBlank()) {
			track = null;
			return;
		}
		String[] f = out.trim().split("\t", -1);
		if (f.length < 6) return;
		double pos = parse(f[3]) / 1_000_000.0, dur = parse(f[4]) / 1_000_000.0;
		boolean playing = "Playing".equalsIgnoreCase(f[0]);
		Track old = track;
		track = new Track(f[1], f[2], f[5], playing, pos, dur, playing ? System.currentTimeMillis() : 0, true, true);
		if (old == null || !old.title().equals(f[1])) {
			String art = run(List.of("playerctl", "metadata", "mpris:artUrl"));
			if (art != null && art.trim().startsWith("file://")) {
				try {
					decodeCover(Files.readAllBytes(Path.of(java.net.URI.create(art.trim()))));
				} catch (Exception e) {
					coverReady = false;
				}
			} else coverReady = false;
		}
	}

	private static double parse(String s) {
		try {
			return Double.parseDouble(s.trim());
		} catch (RuntimeException e) {
			return 0;
		}
	}

	private static String run(List<String> cmd) {
		try {
			Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
			if (!p.waitFor(2, TimeUnit.SECONDS)) {
				p.destroyForcibly();
				return null;
			}
			if (p.exitValue() != 0) return null;
			return new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
		} catch (Exception e) {
			return null;
		}
	}

	public static void command(String c) {
		Track t = track;
		if (t != null && "toggle".equals(c)) track = new Track(t.title(), t.artist(), t.app(), !t.playing(), t.position(), t.dur(), !t.playing() ? System.currentTimeMillis() : 0, t.canPrev(), t.canNext());
		if (windows()) {
			synchronized (MediaInfo.class) {
				if (cmdOut == null) return;
				try {
					cmdOut.write((c + "\n").getBytes(StandardCharsets.UTF_8));
					cmdOut.flush();
				} catch (Exception ignored) {
				}
			}
		} else {
			String arg = switch (c) {
				case "next" -> "next";
				case "prev" -> "previous";
				default -> "play-pause";
			};
			Thread.ofVirtual().start(() -> run(List.of("playerctl", arg)));
		}
	}

	public static synchronized void stop() {
		if (proc != null) {
			proc.destroy();
			proc = null;
			cmdOut = null;
		}
	}
}
