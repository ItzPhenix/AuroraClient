package net.aurora.boost.feature;

import net.minecraft.client.Minecraft;

public final class ServerRules {
	private ServerRules() {
	}

	public static boolean allowed(String key) {
		return true;
	}

	public static boolean deny(Minecraft mc, String key) {
		return false;
	}
}
