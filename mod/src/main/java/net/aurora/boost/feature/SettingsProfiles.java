package net.aurora.boost.feature;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import net.aurora.boost.AuroraBoost;
import net.minecraft.client.Minecraft;

public final class SettingsProfiles {
	private static final int FORMAT = 1;
	private static final long MAX_FILE = 8L * 1024 * 1024;
	private static final Gson GSON = new Gson();
	private static final Pattern SHADER_TXT = Pattern.compile("^shaderpacks/[^/]+\\.txt$");
	private static final Pattern OTHER = Pattern.compile("^[^/]+\\.(json|json5|properties|toml|cfg|ccmcfg|conf|yaml|yml)$", Pattern.CASE_INSENSITIVE);
	private static final Pattern OTHER_SKIP = Pattern.compile("^(usercache|whitelist|banned|ops|aurora-mods|clicktest|debug-profile).*", Pattern.CASE_INSENSITIVE);
	private static final List<String> SKIP_TOP = List.of("mods", "saves", "logs", "crash-reports", "screenshots", "resourcepacks", ".mixin.out", "versions", "libraries", "cache", "downloads", "essential");
	private static boolean hookSet;
	private static Path pendingFile;
	private static List<String> pendingCats = List.of();

	public record Cat(String id, String label) {
	}

	public static final List<Cat> CATS = List.of(
		new Cat("minecraft", "Minecraft (Grafik, Ton, Tasten)"),
		new Cat("mods", "Mod-Einstellungen (config)"),
		new Cat("shaders", "Shader-Einstellungen"),
		new Cat("servers", "Serverliste"),
		new Cat("other", "Weitere Mod-Dateien (Fadenkreuz, Minimap ...)"));

	public record Entry(Path file, String title, String name, String mc, int files, long created) {
	}

	private SettingsProfiles() {
	}

	private static String catOf(String r) {
		if (r.equals("options.txt") || r.equals("optionsof.txt") || r.equals("optionsshaders.txt")) return "minecraft";
		if (r.startsWith("config/")) return "mods";
		if (SHADER_TXT.matcher(r).matches()) return "shaders";
		if (r.equals("servers.dat")) return "servers";
		if (OTHER.matcher(r).matches() && !OTHER_SKIP.matcher(r).matches()) return "other";
		return null;
	}

	public static Path libDir(Minecraft mc) {
		String d = System.getProperty("aurora.data");
		return d != null ? Path.of(d).resolve("settings-profiles") : mc.gameDirectory.toPath().resolve("settings-profiles");
	}

	private static void walk(Path root, Path dir, List<String> out) throws IOException {
		try (Stream<Path> s = Files.list(dir)) {
			for (Path p : (Iterable<Path>) s::iterator) {
				String rel = root.relativize(p).toString().replace('\\', '/');
				if (Files.isDirectory(p)) {
					if (!rel.contains("/") && SKIP_TOP.contains(rel)) continue;
					String n = p.getFileName().toString();
					if (rel.startsWith("config") && (n.equals(".cache") || n.equalsIgnoreCase("cache") || n.equalsIgnoreCase("logs"))) continue;
					walk(root, p, out);
				} else out.add(rel);
			}
		}
	}

	private static String safeName(String n) {
		StringBuilder b = new StringBuilder();
		for (char c : n.toCharArray()) b.append(Character.isLetterOrDigit(c) && c < 128 || c == ' ' || c == '_' || c == '-' ? c : '_');
		String s = b.toString().trim();
		return s.isEmpty() ? "Einstellungen" : s.substring(0, Math.min(60, s.length()));
	}

	public static int save(Minecraft mc, String title) throws IOException {
		AuroraConfigFlush.flush();
		Path game = mc.gameDirectory.toPath();
		List<String> all = new ArrayList<>();
		walk(game, game, all);
		Path out = libDir(mc).resolve(safeName(title) + ".aurorasettings");
		Files.createDirectories(out.getParent());
		int count = 0;
		List<String> cats = new ArrayList<>();
		try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(out))) {
			for (String r : all) {
				String c = catOf(r);
				Path p = game.resolve(r);
				if (c == null || Files.size(p) > MAX_FILE) continue;
				if (!cats.contains(c)) cats.add(c);
				z.putNextEntry(new ZipEntry("files/" + r));
				z.write(Files.readAllBytes(p));
				z.closeEntry();
				count++;
			}
			JsonObject m = new JsonObject();
			m.addProperty("format", FORMAT);
			m.addProperty("app", "Aurora Client");
			m.addProperty("title", title);
			m.addProperty("name", game.getFileName().toString());
			m.addProperty("mc", mc.getLaunchedVersion().replaceFirst("^.*-loader-[^-]+-", ""));
			m.addProperty("loader", "fabric");
			m.addProperty("created", java.time.Instant.now().toString());
			JsonArray ca = new JsonArray();
			cats.forEach(ca::add);
			m.add("categories", ca);
			m.addProperty("files", count);
			m.add("mods", new JsonArray());
			z.putNextEntry(new ZipEntry("manifest.json"));
			z.write(GSON.toJson(m).getBytes(StandardCharsets.UTF_8));
			z.closeEntry();
		}
		return count;
	}

	public static List<Entry> library(Minecraft mc) {
		List<Entry> out = new ArrayList<>();
		Path dir = libDir(mc);
		if (!Files.isDirectory(dir)) return out;
		try (Stream<Path> s = Files.list(dir)) {
			for (Path f : (Iterable<Path>) s::iterator) {
				if (!f.getFileName().toString().endsWith(".aurorasettings")) continue;
				try (ZipFile z = new ZipFile(f.toFile())) {
					ZipEntry e = z.getEntry("manifest.json");
					if (e == null) continue;
					try (InputStream in = z.getInputStream(e)) {
						JsonObject m = GSON.fromJson(new String(in.readAllBytes(), StandardCharsets.UTF_8), JsonObject.class);
						if (m.get("format").getAsInt() != FORMAT) continue;
						String created = m.has("created") ? m.get("created").getAsString() : "";
						long t = 0;
						try {
							t = java.time.Instant.parse(created).toEpochMilli();
						} catch (Exception ignored) {
						}
						String name = f.getFileName().toString().replace(".aurorasettings", "");
						out.add(new Entry(f, m.has("title") ? m.get("title").getAsString() : name, m.has("name") ? m.get("name").getAsString() : "", m.has("mc") ? m.get("mc").getAsString() : "?", m.get("files").getAsInt(), t));
					}
				} catch (Exception ignored) {
				}
			}
		} catch (IOException ignored) {
		}
		out.sort(Comparator.comparingLong(Entry::created).reversed());
		return out;
	}

	public static void delete(Entry e) {
		try {
			Files.deleteIfExists(e.file());
		} catch (IOException ignored) {
		}
	}

	public static synchronized void schedule(Minecraft mc, Entry e) {
		pendingFile = e.file();
		Path game = mc.gameDirectory.toPath();
		if (hookSet) return;
		hookSet = true;
		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			Path f = pendingFile;
			if (f == null) return;
			try (ZipFile z = new ZipFile(f.toFile())) {
				for (var en : java.util.Collections.list(z.entries())) {
					String n = en.getName();
					if (en.isDirectory() || !n.startsWith("files/")) continue;
					String r = n.substring(6);
					Path dest = game.resolve(r).normalize();
					if (!dest.startsWith(game) || catOf(r) == null) continue;
					Files.createDirectories(dest.getParent());
					Path bak = dest.resolveSibling(dest.getFileName() + ".vor-import");
					if (Files.exists(dest) && !Files.exists(bak)) Files.copy(dest, bak);
					try (InputStream in = z.getInputStream(en)) {
						Files.write(dest, in.readAllBytes());
					}
				}
			} catch (Exception ex) {
				System.err.println("[AuroraBoost] Einstellungsprofil konnte nicht eingespielt werden: " + ex);
			}
		}, "aurora-settings-import"));
		AuroraBoost.LOGGER.info("Einstellungsprofil {} wird beim Beenden eingespielt", e.file().getFileName());
	}

	public static boolean pending() {
		return pendingFile != null;
	}

	private static final class AuroraConfigFlush {
		static void flush() {
			net.aurora.boost.config.AuroraConfig.saveNow();
		}
	}
}
