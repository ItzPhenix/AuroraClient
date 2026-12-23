package net.aurora.boost.feature;

import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;

public final class AutoBoost {
	private static final long DOWN_COOLDOWN_MS = 4_000;
	private static final long UP_COOLDOWN_MS = 10_000;
	private static final long UP_BLOCK_MS = 60_000;

	private static long lastSample;
	private static long lastChange;
	private static long lastIncrease;
	private static long upBlockedUntil;
	private static int lowSeconds;
	private static int highSeconds;
	private static final int[] samples = new int[3];
	private static int sampleIdx;
	private static String lastAction = "";

	private AutoBoost() {
	}

	public static void tick(Minecraft mc) {
		AuroraConfig cfg = AuroraConfig.get();
		if (!cfg.autoBoost || mc.level == null || mc.player == null) {
			lowSeconds = highSeconds = sampleIdx = 0;
			return;
		}
		long now = System.currentTimeMillis();
		if (now - lastSample < 1000) return;
		lastSample = now;

		if (!mc.isWindowActive() || mc.isPaused() || net.aurora.boost.compat.Compat.screen(mc) != null) {
			lowSeconds = highSeconds = sampleIdx = 0;
			return;
		}
		samples[sampleIdx++ % samples.length] = mc.getFps();
		if (sampleIdx < samples.length) return;
		int avg = 0;
		for (int s : samples) avg += s;
		avg /= samples.length;

		Options options = mc.options;
		int target = cfg.autoBoostTargetFps;
		int limit = options.framerateLimit().get();
		int cap = limit >= 260 ? Integer.MAX_VALUE : limit;
		if (options.enableVsync().get()) {
			int refresh = refreshRate(mc);
			if (refresh > 0) cap = Math.min(cap, refresh);
		}
		double highMark = Math.min(target * 1.3, cap * 0.97);
		double lowMark = Math.min(target, cap) * 0.9;

		int rd = options.renderDistance().get();
		int min = cfg.autoBoostMinDistance;
		int max = Math.max(min, cfg.autoBoostMaxDistance);

		if (avg < lowMark) {
			lowSeconds++;
			highSeconds = 0;
		} else if (avg >= highMark) {
			highSeconds++;
			lowSeconds = 0;
		} else {
			lowSeconds = 0;
			highSeconds = 0;
		}

		if (rd > max) {
			apply(mc, max, "max");
		} else if (rd < min) {
			apply(mc, min, "min");
		} else if (lowSeconds >= 2 && rd > min && now - lastChange > DOWN_COOLDOWN_MS) {
			if (now - lastIncrease < 30_000) upBlockedUntil = now + UP_BLOCK_MS;
			apply(mc, rd - 1, "down (" + avg + " fps)");
		} else if (highSeconds >= 8 && rd < max && now - lastChange > UP_COOLDOWN_MS && now > upBlockedUntil) {
			lastIncrease = now;
			apply(mc, rd + 1, "up (" + avg + " fps)");
		}
	}

	private static int refreshRate(Minecraft mc) {
		var monitor = mc.getWindow().findBestMonitor();
		return monitor == null ? 0 : monitor.getCurrentMode().getRefreshRate();
	}

	private static void apply(Minecraft mc, int distance, String reason) {
		lastChange = System.currentTimeMillis();
		lowSeconds = highSeconds = 0;
		setClamped(mc.options.renderDistance(), distance);
		if (AuroraConfig.get().autoBoostSimulation) {
			setClamped(mc.options.simulationDistance(), Math.min(distance, 12));
		}
		lastAction = reason;
		AuroraBoost.LOGGER.debug("Auto-Boost: Renderdistanz {} ({})", mc.options.renderDistance().get(), reason);
	}

	public static void setClamped(OptionInstance<Integer> option, int value) {
		value = Math.max(net.aurora.boost.compat.Compat.intMin(option, value), Math.min(net.aurora.boost.compat.Compat.intMax(option, value), value));
		option.set(value);
	}

	public static String lastAction() {
		return lastAction;
	}
}
