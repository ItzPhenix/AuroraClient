package net.aurora.boost.feature;

import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;

public final class Zoom {
	private static float current = 1.0F;
	private static float scrollMultiplier = 1.0F;
	private static long lastNs;
	private static boolean forced;

	private Zoom() {
	}

	public static boolean isActive() {
		AuroraConfig cfg = AuroraConfig.get();
		if (!cfg.zoomEnabled || !ServerRules.allowed("zoom")) return false;
		Minecraft mc = Minecraft.getInstance();
		return forced || net.aurora.boost.compat.Compat.screen(mc) == null && AuroraBoost.zoomKey != null && AuroraBoost.zoomKey.isDown();
	}

	public static void setForced(boolean value) {
		forced = value;
	}

	private static float target() {
		if (!isActive()) {
			scrollMultiplier = 1.0F;
			return 1.0F;
		}
		return Math.max(1.0F, Math.min(64F, AuroraConfig.get().zoomFactor * scrollMultiplier));
	}

	public static float factor() {
		long now = System.nanoTime();
		float dt = lastNs == 0 ? 0.016F : Math.min(0.1F, (now - lastNs) / 1e9F);
		lastNs = now;
		float target = target();
		if (!AuroraConfig.get().zoomSmooth) {
			current = target;
		} else {
			float k = 1.0F - (float) Math.exp(-dt * 14.0);
			current += (target - current) * k;
			if (Math.abs(current - target) < 0.002F) current = target;
		}
		return current;
	}

	public static float currentFactor() {
		return current;
	}

	public static boolean onScroll(double amount) {
		if (!isActive() || !AuroraConfig.get().zoomScroll || amount == 0) return false;
		scrollMultiplier *= amount > 0 ? 1.15F : 1 / 1.15F;
		float base = AuroraConfig.get().zoomFactor;
		scrollMultiplier = Math.max(1.0F / base, Math.min(50F / base, scrollMultiplier));
		return true;
	}

	public static double sensitivityScale() {
		return AuroraConfig.get().zoomReduceSensitivity && current > 1.01F ? 1.0 / current : 1.0;
	}
}
