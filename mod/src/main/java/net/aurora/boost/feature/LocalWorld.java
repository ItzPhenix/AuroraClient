package net.aurora.boost.feature;

import net.aurora.boost.config.AuroraConfig;

public final class LocalWorld {
	private LocalWorld() {
	}

	public static boolean timeOn() {
		return AuroraConfig.get().localTime >= 0;
	}

	public static long time() {
		return AuroraConfig.get().localTime;
	}

	public static float rain(float original) {
		return switch (AuroraConfig.get().localWeather) {
			case "clear" -> 0F;
			case "rain", "thunder" -> 1F;
			default -> original;
		};
	}

	public static float thunder(float original) {
		return switch (AuroraConfig.get().localWeather) {
			case "clear", "rain" -> 0F;
			case "thunder" -> 1F;
			default -> original;
		};
	}
}
