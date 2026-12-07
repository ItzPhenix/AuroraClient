package net.aurora.boost;

import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class Platform {
	private Platform() {
	}

	public static Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	public static String version() {
		return FabricLoader.getInstance().getModContainer(AuroraBoost.MOD_ID).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");
	}
}
