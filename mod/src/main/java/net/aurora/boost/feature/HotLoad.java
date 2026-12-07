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
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.LanguageAdapter;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModDependency;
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
		return FabricLoader.getInstance().getGameDir().resolve(".aurora").resolve("hotload");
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

	private static Report analyze(Path jar, String parent, Set<String> batch, int depth) {
		Report r = new Report(jar);
		r.name = jar.getFileName().toString();
		try (ZipFile zip = new ZipFile(jar.toFile())) {
			ZipEntry fmj = zip.getEntry("fabric.mod.json");
			if (fmj == null) {
				boolean forge = zip.getEntry("META-INF/mods.toml") != null || zip.getEntry("META-INF/neoforge.mods.toml") != null;
				r.worse(Verdict.BLOCKED, Tr.get(forge ? "hot.r.forge" : "hot.r.nofabric"));
				return r;
			}
			net.fabricmc.loader.impl.metadata.LoaderModMetadata m;
			try (InputStream in = zip.getInputStream(fmj)) {
				m = net.fabricmc.loader.impl.metadata.ModMetadataParser.parseMetadata(in, jar.toString(), parent == null ? List.of() : List.of(parent),
					new net.fabricmc.loader.impl.metadata.VersionOverrides(), new net.fabricmc.loader.impl.metadata.DependencyOverrides(FabricLoader.getInstance().getConfigDir()), false);
			} catch (Exception e) {
				r.worse(Verdict.BLOCKED, Tr.get("hot.r.badjson", String.valueOf(e.getMessage())));
				return r;
			}
			r.meta = m;
			r.id = m.getId();
			r.name = m.getName() == null || m.getName().isBlank() ? m.getId() : m.getName();
			r.version = m.getVersion().getFriendlyString();
			FabricLoader fl = FabricLoader.getInstance();
			Optional<ModContainer> have = fl.getModContainer(r.id);
			if (have.isPresent() || batch.contains(r.id)) {
				if (parent != null) {
					r.skip = true;
					return r;
				}
				r.worse(Verdict.BLOCKED, Tr.get("hot.r.loaded", have.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse(r.version)));
				return r;
			}
			batch.add(r.id);
			if (!m.loadsInEnvironment(EnvType.CLIENT)) r.worse(Verdict.BLOCKED, Tr.get("hot.r.server"));

			if (depth < 4) {
				for (var e : m.getJars()) {
					ZipEntry ze = zip.getEntry(e.getFile());
					if (ze == null) continue;
					Path out = extract(zip, ze);
					Report sub = analyze(out, r.id, batch, depth + 1);
					if (!sub.skip) r.nested.add(sub);
				}
			}

			for (ModDependency d : m.getDependencies()) {
				Optional<ModContainer> c = fl.getModContainer(d.getModId());
				switch (d.getKind()) {
					case DEPENDS -> {
						if (c.isEmpty()) r.needs.add(d.getModId());
						else if (!d.matches(c.get().getMetadata().getVersion())) r.worse(Verdict.BLOCKED, Tr.get("hot.r.depver", d.getModId(), c.get().getMetadata().getVersion().getFriendlyString()));
					}
					case BREAKS -> {
						if (c.isPresent() && d.matches(c.get().getMetadata().getVersion())) r.worse(Verdict.BLOCKED, Tr.get("hot.r.breaks", c.get().getMetadata().getName()));
					}
					case CONFLICTS -> {
						if (c.isPresent() && d.matches(c.get().getMetadata().getVersion())) r.worse(Verdict.RISKY, Tr.get("hot.r.conflicts", c.get().getMetadata().getName()));
					}
					default -> {
					}
				}
			}

			if (!m.getMixinConfigs(EnvType.CLIENT).isEmpty()) r.worse(Verdict.RESTART, Tr.get("hot.r.mixins"));
			if (m.getClassTweaker() != null) r.worse(Verdict.RESTART, Tr.get("hot.r.aw"));
			if (!m.getLanguageAdapterDefinitions().isEmpty()) r.worse(Verdict.RESTART, Tr.get("hot.r.adapter"));
			Map<String, LanguageAdapter> adapters = adapters();
			for (String key : m.getEntrypointKeys()) {
				if (key.equals("preLaunch") || key.startsWith("mm:")) r.worse(Verdict.RESTART, Tr.get("hot.r.early"));
				for (var em : m.getEntrypoints(key)) if (!adapters.containsKey(em.getAdapter())) r.worse(Verdict.RESTART, Tr.get("hot.r.lang", em.getAdapter()));
			}

			boolean registers = false;
			Enumeration<? extends ZipEntry> en = zip.entries();
			while (en.hasMoreElements()) {
				ZipEntry ze = en.nextElement();
				String n = ze.getName();
				if (ze.isDirectory()) continue;
				if (n.startsWith("assets/") && !n.endsWith("/icon.png")) r.assets = true;
				if (n.startsWith("data/")) r.data = true;
				if (!registers && n.endsWith(".class") && ze.getSize() < 4_000_000) {
					try (InputStream in = zip.getInputStream(ze)) {
						registers = Bytecode.registersContent(in.readAllBytes());
					}
				}
			}
			if (registers) r.worse(Verdict.RESTART, Tr.get("hot.r.registry"));
			if (r.assets) r.notes.add(Tr.get("hot.n.assets"));
			if (r.data) r.notes.add(Tr.get("hot.n.data"));
			if (m.getEntrypoints("main").isEmpty() && m.getEntrypoints("client").isEmpty() && parent == null) r.notes.add(Tr.get("hot.n.library"));
		} catch (Throwable t) {
			AuroraBoost.LOGGER.warn("Hot-Load: Pruefung von {} fehlgeschlagen", jar, t);
			r.worse(Verdict.BLOCKED, Tr.get("hot.r.unsupported", t.getClass().getSimpleName()));
		}
		return r;
	}

	private static Path extract(ZipFile zip, ZipEntry ze) throws IOException {
		byte[] data;
		try (InputStream in = zip.getInputStream(ze)) {
			data = in.readAllBytes();
		}
		String file = ze.getName().substring(ze.getName().lastIndexOf('/') + 1);
		Path dir = workDir().resolve("nested");
		Files.createDirectories(dir);
		Path out = dir.resolve(sha1(data).substring(0, 12) + "-" + file);
		if (!Files.exists(out)) Files.write(out, data);
		return out;
	}

	static String sha1(byte[] data) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
		} catch (Exception e) {
			return Integer.toHexString(Arrays.hashCode(data));
		}
	}

	@SuppressWarnings("unchecked")
	private static Map<String, LanguageAdapter> adapters() throws ReflectiveOperationException {
		return (Map<String, LanguageAdapter>) field(net.fabricmc.loader.impl.FabricLoaderImpl.INSTANCE, "adapterMap");
	}


	public record Result(List<Loaded> loaded, List<String> later, boolean assets) {
	}

	public static Result install(List<Report> batch, boolean now) {
		Path mods = FabricLoader.getInstance().getGameDir().resolve("mods");
		List<Loaded> loaded = new ArrayList<>();
		List<String> later = new ArrayList<>();
		boolean assets = false;
		boolean canNow = now;
		for (Report r : batch) if (r.total().ordinal() > Verdict.RISKY.ordinal()) canNow = false;
		for (Report r : batch) {
			if (r.total() == Verdict.BLOCKED) continue;
			Path dest;
			try {
				Files.createDirectories(mods);
				dest = r.jar.startsWith(mods) ? r.jar : unique(mods, r.jar.getFileName().toString());
				if (!dest.equals(r.jar)) Files.copy(r.jar, dest, StandardCopyOption.COPY_ATTRIBUTES);
			} catch (IOException e) {
				loaded.add(new Loaded(r.id, r.name, r.version, false, e.getMessage(), 0));
				continue;
			}
			if (!canNow) {
				later.add(r.name);
				continue;
			}
			for (Report n : flatten(r)) loaded.add(loadOne(n, n == r ? dest : n.jar));
			assets |= r.anyAssets();
		}
		if (!loaded.isEmpty()) net.aurora.boost.gui.ModConfigs.invalidate();
		return new Result(loaded, later, assets);
	}

	private static List<Report> flatten(Report r) {
		List<Report> out = new ArrayList<>();
		for (Report n : r.nested) out.addAll(flatten(n));
		out.add(r);
		return out;
	}

	private static Path unique(Path dir, String file) {
		Path p = dir.resolve(file);
		String base = file.endsWith(".jar") ? file.substring(0, file.length() - 4) : file;
		for (int i = 2; Files.exists(p) || Files.exists(dir.resolve(p.getFileName() + ".disabled")); i++) p = dir.resolve(base + "-" + i + ".jar");
		return p;
	}

	private static Loaded loadOne(Report r, Path path) {
		long t0 = System.nanoTime();
		try {
			var m = (net.fabricmc.loader.impl.metadata.LoaderModMetadata) r.meta;
			var loader = net.fabricmc.loader.impl.FabricLoaderImpl.INSTANCE;
			net.fabricmc.loader.impl.launch.FabricLauncherBase.getLauncher().addToClassPath(path);

			Class<?> candCls = Class.forName("net.fabricmc.loader.impl.discovery.ModCandidateImpl");
			Method createPlain = candCls.getDeclaredMethod("createPlain", List.class, net.fabricmc.loader.impl.metadata.LoaderModMetadata.class, boolean.class, Collection.class);
			createPlain.setAccessible(true);
			Object cand = createPlain.invoke(null, List.of(path), m, false, List.of());
			Constructor<?> ctor = net.fabricmc.loader.impl.ModContainerImpl.class.getDeclaredConstructor(candCls);
			ctor.setAccessible(true);
			var container = (net.fabricmc.loader.impl.ModContainerImpl) ctor.newInstance(cand);

			@SuppressWarnings("unchecked") List<net.fabricmc.loader.impl.ModContainerImpl> mods = (List<net.fabricmc.loader.impl.ModContainerImpl>) field(loader, "mods");
			try {
				mods.add(container);
			} catch (UnsupportedOperationException e) {
				List<net.fabricmc.loader.impl.ModContainerImpl> copy = new ArrayList<>(mods);
				copy.add(container);
				setField(loader, "mods", copy);
			}
			@SuppressWarnings("unchecked") Map<String, net.fabricmc.loader.impl.ModContainerImpl> map = (Map<String, net.fabricmc.loader.impl.ModContainerImpl>) field(loader, "modMap");
			map.put(m.getId(), container);
			for (String alias : m.getProvides()) map.putIfAbsent(alias, container);

			var storage = (net.fabricmc.loader.impl.entrypoint.EntrypointStorage) field(loader, "entrypointStorage");
			Map<String, LanguageAdapter> adapters = adapters();
			for (String key : m.getEntrypointKeys()) for (var em : m.getEntrypoints(key)) storage.add(container, key, em, adapters);

			active = true;
			try {
				for (var em : m.getEntrypoints("main")) adapters.get(em.getAdapter()).create(container, em.getValue(), ModInitializer.class).onInitialize();
				for (var em : m.getEntrypoints("client")) adapters.get(em.getAdapter()).create(container, em.getValue(), ClientModInitializer.class).onInitializeClient();
			} finally {
				active = false;
			}
			long ms = (System.nanoTime() - t0) / 1_000_000;
			AuroraBoost.LOGGER.info("Hot-Load: {} {} in {} ms geladen", r.id, r.version, ms);
			Loaded l = new Loaded(r.id, r.name, r.version, true, null, ms);
			LOADED.add(l);
			return l;
		} catch (Throwable t) {
			Throwable root = t instanceof java.lang.reflect.InvocationTargetException ite && ite.getCause() != null ? ite.getCause() : t;
			AuroraBoost.LOGGER.error("Hot-Load: {} konnte nicht geladen werden", r.id, root);
			String msg = root.getClass().getSimpleName() + (root.getMessage() == null ? "" : ": " + root.getMessage());
			Loaded l = new Loaded(r.id, r.name, r.version, false, msg.length() > 160 ? msg.substring(0, 160) + "…" : msg, (System.nanoTime() - t0) / 1_000_000);
			LOADED.add(l);
			return l;
		}
	}

	public static void addKey(KeyMapping k) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options == null) return;
		KeyMapping[] old = mc.options.keyMappings;
		for (KeyMapping o : old) if (o == k) return;
		KeyMapping[] next = Arrays.copyOf(old, old.length + 1);
		next[old.length] = k;
		((net.aurora.boost.mixin.OptionsKeysAccessor) mc.options).aurora$setKeyMappings(next);
		KeyMapping.resetMapping();
		AuroraBoost.LOGGER.info("Hot-Load: Tastenbelegung {} hinzugefuegt", k.getName());
	}

	public static void reloadAssets(Minecraft mc) {
		mc.reloadResourcePacks();
	}

	private static Object field(Object o, String name) throws ReflectiveOperationException {
		Field f = o.getClass().getDeclaredField(name);
		f.setAccessible(true);
		return f.get(o);
	}

	private static void setField(Object o, String name, Object v) throws ReflectiveOperationException {
		Field f = o.getClass().getDeclaredField(name);
		f.setAccessible(true);
		f.set(o, v);
	}


	static final class Bytecode {
		private static final Set<String> OWNERS = Set.of("net/minecraft/core/Registry", "net/minecraft/world/item/Items", "net/minecraft/world/level/block/Blocks");

		private Bytecode() {
		}

		static boolean registersContent(byte[] b) {
			if (b.length < 10 || u4(b, 0) != 0xCAFEBABE) return false;
			int n = u2(b, 8);
			int[] tag = new int[n];
			int[] a = new int[n];
			int[] c = new int[n];
			String[] utf = new String[n];
			int p = 10;
			for (int i = 1; i < n; i++) {
				if (p >= b.length) return false;
				int t = b[p] & 0xFF;
				tag[i] = t;
				switch (t) {
					case 1 -> {
						int len = u2(b, p + 1);
						utf[i] = new String(b, p + 3, len, StandardCharsets.UTF_8);
						p += 3 + len;
					}
					case 7, 8, 16, 19, 20 -> {
						a[i] = u2(b, p + 1);
						p += 3;
					}
					case 3, 4 -> p += 5;
					case 5, 6 -> {
						p += 9;
						i++;
					}
					case 9, 10, 11, 12, 17, 18 -> {
						a[i] = u2(b, p + 1);
						c[i] = u2(b, p + 3);
						p += 5;
					}
					case 15 -> p += 4;
					default -> {
						return false;
					}
				}
			}
			for (int i = 1; i < n; i++) {
				if (tag[i] != 10 && tag[i] != 11) continue;
				int cls = a[i], nat = c[i];
				if (cls <= 0 || cls >= n || nat <= 0 || nat >= n || tag[cls] != 7 || tag[nat] != 12) continue;
				String owner = utf[a[cls]];
				String name = utf[a[nat]];
				if (owner != null && name != null && OWNERS.contains(owner) && name.startsWith("register")) return true;
			}
			return false;
		}

		private static int u2(byte[] b, int p) {
			return (b[p] & 0xFF) << 8 | b[p + 1] & 0xFF;
		}

		private static int u4(byte[] b, int p) {
			return u2(b, p) << 16 | u2(b, p + 2);
		}
	}
}
