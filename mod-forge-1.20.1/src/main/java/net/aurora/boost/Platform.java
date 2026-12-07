package net.aurora.boost;

import java.nio.file.Path;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

public final class Platform {
	private Platform() {
	}

	public static Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	public static String version() {
		return ModList.get().getModContainerById(AuroraBoost.MOD_ID).map(c -> c.getModInfo().getVersion().toString()).orElse("dev");
	}
}
