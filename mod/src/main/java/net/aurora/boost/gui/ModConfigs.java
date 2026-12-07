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
