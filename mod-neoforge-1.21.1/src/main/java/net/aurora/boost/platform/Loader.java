package net.aurora.boost.platform;

import java.nio.file.Path;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

public final class Loader {
	private Loader() {
	}

	public static Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	public static Path gameDir() {
		return FMLPaths.GAMEDIR.get();
	}

	public static Path modsDir() {
		return FMLPaths.MODSDIR.get();
	}

	public static boolean isLoaded(String id) {
		return ModList.get() != null && ModList.get().isLoaded(id);
	}

	public static String version(String id) {
		if (ModList.get() == null) return "dev";
		return ModList.get().getModContainerById(id).map(c -> c.getModInfo().getVersion().toString()).orElse("dev");
	}
}
