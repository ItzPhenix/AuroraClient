package net.aurora.boost.feature;

import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;

public final class FpsLimiter {
	private FpsLimiter() {
	}

	public static int adjust(int limit) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.getWindow() == null) return limit;
		AuroraConfig cfg = AuroraConfig.get();
		if (AfkMode.active()) return Math.max(1, cfg.afkFps);
		if (cfg.backgroundFpsLimit && !mc.getWindow().isFocused()) {
			return Math.min(limit, cfg.backgroundFps);
		}
		if (cfg.pauseFpsLimit && mc.gui != null && net.aurora.boost.compat.Compat.screen(mc) instanceof PauseScreen) {
			return Math.min(limit, cfg.pauseFps);
		}
		return limit;
	}
}
