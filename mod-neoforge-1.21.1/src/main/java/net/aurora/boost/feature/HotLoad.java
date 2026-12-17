package net.aurora.boost.feature;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.util.Tr;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class HotLoad {
	public enum Verdict {
		OK, RISKY, RESTART, BLOCKED
	}

	public static final class Report {
		public final Path jar;
		public String id = "";
		public String name = "";
		public String version = "";
		public Verdict verdict = Verdict.OK;
		public final List<String> reasons = new ArrayList<>();
		public final List<String> notes = new ArrayList<>();
		public final List<Report> nested = new ArrayList<>();
		public final Set<String> missing = new LinkedHashSet<>();
		final Set<String> needs = new LinkedHashSet<>();
		public boolean assets;
		boolean data;
		boolean skip;
		Object meta;

		Report(Path jar) {
			this.jar = jar;
		}

		void worse(Verdict v, String reason) {
			if (v.ordinal() > verdict.ordinal()) verdict = v;
			if (reason != null && !reasons.contains(reason)) reasons.add(reason);
		}

		public Verdict total() {
			Verdict v = verdict;
			for (Report n : nested) if (n.total().ordinal() > v.ordinal()) v = n.total();
			return v;
		}

		public List<String> allReasons() {
			List<String> out = new ArrayList<>(reasons);
			for (Report n : nested) for (String r : n.allReasons()) out.add(n.name + ": " + r);
			return out;
		}

		public boolean anyAssets() {
			if (assets) return true;
			for (Report n : nested) if (n.anyAssets()) return true;
			return false;
		}

		void ids(Set<String> out) {
			if (!skip && !id.isEmpty()) out.add(id);
			for (Report n : nested) n.ids(out);
		}
	}

	public record Loaded(String id, String name, String version, boolean ok, String error, long ms) {
	}

	private static final List<Loaded> LOADED = new CopyOnWriteArrayList<>();
	private static volatile boolean active;

	private HotLoad() {
	}

	public static List<Loaded> loaded() {
		return LOADED;
	}

	public static boolean active() {
		return active;
	}

	public static Path workDir() {
		return net.aurora.boost.platform.Loader.gameDir().resolve(".aurora").resolve("hotload");
	}

	public static void cleanup() {
		Path dir = workDir();
		if (!Files.isDirectory(dir)) return;
		try (var s = Files.walk(dir)) {
			s.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
				try {
					Files.deleteIfExists(p);
				} catch (IOException ignored) {
				}
			});
		} catch (IOException ignored) {
		}
	}


	public static List<Report> analyzeAll(List<Path> jars) {
		Set<String> batch = new HashSet<>();
		List<Report> out = new ArrayList<>();
		for (Path j : jars) out.add(analyze(j, null, batch, 0));
		Set<String> provided = new HashSet<>();
		for (Report r : out) r.ids(provided);
		for (Report r : out) resolveMissing(r, provided);
		return out;
	}

	public static List<Report> order(List<Report> reps) {
		List<Report> rest = new ArrayList<>(reps);
		List<Report> out = new ArrayList<>();
		Set<String> inBatch = new HashSet<>();
		for (Report r : reps) r.ids(inBatch);
		Set<String> placed = new HashSet<>();
		while (!rest.isEmpty()) {
			Report next = null;
			for (Report r : rest) {
				Set<String> need = new HashSet<>();
				needsDeep(r, need);
				need.retainAll(inBatch);
				Set<String> own = new HashSet<>();
				r.ids(own);
				need.removeAll(own);
				if (placed.containsAll(need)) {
					next = r;
					break;
				}
			}
			if (next == null) next = rest.get(0);
			rest.remove(next);
			out.add(next);
			next.ids(placed);
		}
		return out;
	}

	private static void needsDeep(Report r, Set<String> out) {
		out.addAll(r.needs);
		for (Report n : r.nested) needsDeep(n, out);
	}

	private static void resolveMissing(Report r, Set<String> provided) {
		r.missing.clear();
		for (String id : r.needs) if (!provided.contains(id)) r.missing.add(id);
		if (!r.missing.isEmpty()) r.worse(Verdict.BLOCKED, Tr.get("hot.r.missing", String.join(", ", r.missing)));
		for (Report n : r.nested) resolveMissing(n, provided);
	}

	private static final Set<String> BUILTIN = Set.of("minecraft", "neoforge", "java", "javafml", "lowcodefml", "mixin", "mixinextras");

	private static Report analyze(Path jar, String parent, Set<String> batch, int depth) {
		Report r = new Report(jar);
		r.name = jar.getFileName().toString();
		try (ZipFile zip = new ZipFile(jar.toFile())) {
			ZipEntry toml = zip.getEntry("META-INF/neoforge.mods.toml");
			if (toml == null) {
				boolean other = zip.getEntry("fabric.mod.json") != null || zip.getEntry("quilt.mod.json") != null || zip.getEntry("META-INF/mods.toml") != null;
				r.worse(Verdict.BLOCKED, Tr.get(other ? "hot.r.forge" : "hot.r.nofabric"));
				return r;
			}
			com.electronwill.nightconfig.core.UnmodifiableConfig cfg;
			try (InputStream in = zip.getInputStream(toml)) {
				cfg = new com.electronwill.nightconfig.toml.TomlParser().parse(in);
			} catch (Exception e) {
				r.worse(Verdict.BLOCKED, Tr.get("hot.r.badjson", String.valueOf(e.getMessage())));
				return r;
			}
			List<? extends com.electronwill.nightconfig.core.UnmodifiableConfig> mods = cfg.get("mods");
			if (mods == null || mods.isEmpty()) {
				r.worse(Verdict.BLOCKED, Tr.get("hot.r.badjson", "mods"));
				return r;
			}
			com.electronwill.nightconfig.core.UnmodifiableConfig m = mods.get(0);
			r.meta = m;
			r.id = String.valueOf(m.get("modId"));
			Object dn = m.get("displayName");
			r.name = dn == null || dn.toString().isBlank() ? r.id : dn.toString();
			Object ver = m.get("version");
			r.version = ver == null ? "" : ver.toString();
			var have = net.neoforged.fml.ModList.get().getModContainerById(r.id);
			if (have.isPresent() || batch.contains(r.id)) {
				if (parent != null) {
					r.skip = true;
					return r;
				}
				r.worse(Verdict.BLOCKED, Tr.get("hot.r.loaded", have.map(c -> c.getModInfo().getVersion().toString()).orElse(r.version)));
				return r;
			}
			batch.add(r.id);

			List<? extends com.electronwill.nightconfig.core.UnmodifiableConfig> deps = cfg.get("dependencies." + r.id);
			if (deps != null) {
				for (var d : deps) {
					String id = String.valueOf(d.get("modId"));
					String type = String.valueOf(d.getOrElse("type", "required")).toLowerCase(java.util.Locale.ROOT);
					String side = String.valueOf(d.getOrElse("side", "BOTH"));
					if (side.equalsIgnoreCase("SERVER") || BUILTIN.contains(id)) continue;
					var c = net.neoforged.fml.ModList.get().getModContainerById(id);
					String range = String.valueOf(d.getOrElse("versionRange", ""));
					switch (type) {
						case "required" -> {
							if (c.isEmpty()) r.needs.add(id);
							else if (!inRange(range, c.get().getModInfo().getVersion().toString())) r.worse(Verdict.BLOCKED, Tr.get("hot.r.depver", id, c.get().getModInfo().getVersion().toString()));
						}
						case "incompatible" -> {
							if (c.isPresent() && inRange(range, c.get().getModInfo().getVersion().toString())) r.worse(Verdict.BLOCKED, Tr.get("hot.r.breaks", c.get().getModInfo().getDisplayName()));
						}
						case "discouraged" -> {
							if (c.isPresent() && inRange(range, c.get().getModInfo().getVersion().toString())) r.worse(Verdict.RISKY, Tr.get("hot.r.conflicts", c.get().getModInfo().getDisplayName()));
						}
						default -> {
						}
					}
				}
			}

			r.worse(Verdict.RESTART, Tr.get("hot.r.neoforge"));
			Enumeration<? extends ZipEntry> en = zip.entries();
			while (en.hasMoreElements()) {
				ZipEntry ze = en.nextElement();
				String n = ze.getName();
				if (ze.isDirectory()) continue;
				if (n.startsWith("assets/") && !n.endsWith("/icon.png")) r.assets = true;
				if (n.startsWith("data/")) r.data = true;
			}
			if (r.assets) r.notes.add(Tr.get("hot.n.assets"));
			if (r.data) r.notes.add(Tr.get("hot.n.data"));
		} catch (Throwable t) {
			AuroraBoost.LOGGER.warn("Hot-Load: Pruefung von {} fehlgeschlagen", jar, t);
			r.worse(Verdict.BLOCKED, Tr.get("hot.r.unsupported", t.getClass().getSimpleName()));
		}
		return r;
	}

	private static boolean inRange(String range, String version) {
		if (range == null || range.isBlank() || range.equals("null")) return true;
		try {
			return org.apache.maven.artifact.versioning.VersionRange.createFromVersionSpec(range).containsVersion(new org.apache.maven.artifact.versioning.DefaultArtifactVersion(version));
		} catch (Exception e) {
			return true;
		}
	}

	static String sha1(byte[] data) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
		} catch (Exception e) {
			return Integer.toHexString(Arrays.hashCode(data));
		}
	}

	public record Result(List<Loaded> loaded, List<String> later, boolean assets) {
	}

	public static Result install(List<Report> batch, boolean now) {
		Path mods = net.aurora.boost.platform.Loader.modsDir();
		List<String> later = new ArrayList<>();
		List<Loaded> loaded = new ArrayList<>();
		for (Report r : batch) {
			if (r.total() == Verdict.BLOCKED) continue;
			try {
				Files.createDirectories(mods);
				Path dest = r.jar.startsWith(mods) ? r.jar : unique(mods, r.jar.getFileName().toString());
				if (!dest.equals(r.jar)) Files.copy(r.jar, dest, StandardCopyOption.COPY_ATTRIBUTES);
				later.add(r.name);
			} catch (IOException e) {
				loaded.add(new Loaded(r.id, r.name, r.version, false, e.getMessage(), 0));
			}
		}
		if (!later.isEmpty()) net.aurora.boost.gui.ModConfigs.invalidate();
		return new Result(loaded, later, false);
	}

	private static Path unique(Path dir, String file) {
		Path p = dir.resolve(file);
		String base = file.endsWith(".jar") ? file.substring(0, file.length() - 4) : file;
		for (int i = 2; Files.exists(p) || Files.exists(dir.resolve(p.getFileName() + ".disabled")); i++) p = dir.resolve(base + "-" + i + ".jar");
		return p;
	}

	public static void reloadAssets(Minecraft mc) {
		mc.reloadResourcePacks();
	}
}
