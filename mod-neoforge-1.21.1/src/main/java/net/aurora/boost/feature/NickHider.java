package net.aurora.boost.feature;

import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;

public final class NickHider {
	private NickHider() {
	}

	private static String own;

	public static boolean active() {
		AuroraConfig c = AuroraConfig.get();
		return c.nickHider && c.nickName != null && !c.nickName.isBlank();
	}

	public static String apply(String s) {
		if (s == null || s.isEmpty() || !active()) return s;
		if (own == null) {
			Minecraft mc = Minecraft.getInstance();
			if (mc == null || mc.getUser() == null) return s;
			own = mc.getUser().getName();
		}
		if (own.isEmpty() || s.indexOf(own) < 0) return s;
		return s.replace(own, AuroraConfig.get().nickName);
	}

	public static boolean hideSkin(String name) {
		if (!active() || !AuroraConfig.get().nickHideSkin) return false;
		Minecraft mc = Minecraft.getInstance();
		return mc.getUser() != null && mc.getUser().getName().equalsIgnoreCase(name);
	}
}
