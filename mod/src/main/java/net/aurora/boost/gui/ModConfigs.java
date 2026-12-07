package net.aurora.boost.gui;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import net.aurora.boost.AuroraBoost;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.client.gui.screens.Screen;

public final class ModConfigs {
	public record Entry(String id, String name, Function<Screen, Screen> factory) {
	}

	public static volatile boolean bypass;
	public static volatile boolean inForeignFlow;
	private static final java.util.Set<Screen> ALLOWED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

	public static boolean isAllowed(Screen s) {
		return ALLOWED.contains(s);
	}
	private static List<Entry> cache;

	private ModConfigs() {
	}

	public static synchronized void invalidate() {
		cache = null;
		rows = null;
	}

	public static synchronized List<Entry> list() {
		if (cache != null) return cache;
		List<Entry> out = new ArrayList<>();
		try {
			for (EntrypointContainer<Object> c : FabricLoader.getInstance().getEntrypointContainers("modmenu", Object.class)) {
				String id = c.getProvider().getMetadata().getId();
				if (id.equals(AuroraBoost.MOD_ID) || id.equals("modmenu")) continue;
				try {
					Object api = c.getEntrypoint();
					Object factory = api.getClass().getMethod("getModConfigScreenFactory").invoke(api);
					if (factory == null) continue;
					Method create = findCreate(factory.getClass());
					if (create == null) continue;
					out.add(new Entry(id, c.getProvider().getMetadata().getName(), parent -> {
						try {
							return (Screen) create.invoke(factory, parent);
						} catch (ReflectiveOperationException e) {
							AuroraBoost.LOGGER.warn("Konfig von {} nicht oeffenbar", id, e);
							return null;
						}
					}));
				} catch (Throwable t) {
					AuroraBoost.LOGGER.debug("Mod-Konfig {} uebersprungen: {}", id, t.toString());
				}
			}
		} catch (Throwable t) {
			AuroraBoost.LOGGER.warn("Mod-Konfigs nicht ermittelbar", t);
		}
		addSodium(out);
		out.sort(Comparator.comparing(e -> e.name().toLowerCase(java.util.Locale.ROOT)));
		cache = out;
		return out;
	}

	private static void addSodium(List<Entry> out) {
		if (out.stream().anyMatch(e -> e.id().equals("sodium")) || !FabricLoader.getInstance().isModLoaded("sodium")) return;
		try {
			Method m = Class.forName("net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen").getMethod("createScreen", Screen.class);
			out.add(new Entry("sodium", "Sodium", parent -> {
				try {
					return (Screen) m.invoke(null, parent);
				} catch (ReflectiveOperationException e) {
					AuroraBoost.LOGGER.warn("Sodium-Menue nicht oeffenbar", e);
					return null;
				}
			}));
		} catch (ReflectiveOperationException | LinkageError e) {
			AuroraBoost.LOGGER.debug("Sodium-Menue nicht gefunden: {}", e.toString());
		}
	}

	public record ModRow(String id, String name, Entry screen, java.nio.file.Path file) {
		public boolean editable() {
			return screen != null || file != null;
		}
	}

	private static final java.util.Set<String> SKIP_PREFIX = java.util.Set.of("fabric-", "fabricloader", "java", "minecraft", "mixinextras", "modmenu", "aurora_boost", "sodium-extra-");
	private static final String[] EXT = {".json", ".json5", ".toml", ".properties", ".cfg", ".conf", ".yml", ".yaml", ".txt"};
	private static List<ModRow> rows;

	public static synchronized List<ModRow> rows() {
		if (rows != null) return rows;
		List<ModRow> out = new ArrayList<>();
		java.nio.file.Path dir = FabricLoader.getInstance().getConfigDir();
		for (net.fabricmc.loader.api.ModContainer m : FabricLoader.getInstance().getAllMods()) {
			String id = m.getMetadata().getId();
			if (m.getContainingMod().isPresent()) continue;
			boolean skip = false;
			for (String p : SKIP_PREFIX) if (id.equals(p) || id.startsWith(p)) skip = true;
			if (id.equals("fabric-api")) skip = false;
			if (skip || m.getMetadata().getType().equals("builtin")) continue;
			Entry screen = null;
			for (Entry e : list()) if (e.id().equals(id)) screen = e;
			java.nio.file.Path file = screen == null ? findConfigFile(dir, id, m.getMetadata().getName()) : null;
			out.add(new ModRow(id, m.getMetadata().getName(), screen, file));
		}
		out.sort(Comparator.comparing((ModRow r) -> !r.editable()).thenComparing(r -> r.name().toLowerCase(java.util.Locale.ROOT)));
		rows = out;
		return out;
	}

	private static java.nio.file.Path findConfigFile(java.nio.file.Path dir, String id, String name) {
		String[] bases = {id, id.replace('_', '-'), id.replace('-', '_'), name == null ? id : name.toLowerCase(java.util.Locale.ROOT).replace(' ', '-')};
		for (String b : bases) {
			for (String ext : EXT) {
				java.nio.file.Path p = dir.resolve(b + ext);
				if (java.nio.file.Files.isRegularFile(p)) return p;
			}
			java.nio.file.Path d = dir.resolve(b);
			if (java.nio.file.Files.isDirectory(d)) return d;
		}
		return null;
	}

	public static synchronized void invalidateRows() {
		rows = null;
	}

	private static Method findCreate(Class<?> cls) {
		for (Method m : cls.getMethods()) {
			if (m.getName().equals("create") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isAssignableFrom(Screen.class)) {
				m.setAccessible(true);
				return m;
			}
		}
		return null;
	}

	public static void open(net.minecraft.client.Minecraft mc, Entry e, Screen parent) {
		Screen s = e.factory().apply(parent);
		if (s == null) return;
		ALLOWED.add(s);
		bypass = true;
		try {
			net.aurora.boost.compat.Compat.setScreen(mc, s);
		} finally {
			bypass = false;
		}
	}
}
