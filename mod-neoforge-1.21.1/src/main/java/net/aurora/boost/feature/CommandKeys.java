package net.aurora.boost.feature;

import com.mojang.blaze3d.platform.InputConstants;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class CommandKeys {
	public static final int SLOTS = 8;
	public static final KeyMapping[] KEYS = new KeyMapping[SLOTS];
	private static final long COOLDOWN_MS = 1000;
	private static long last;

	private CommandKeys() {
	}

	public static void register(java.util.function.UnaryOperator<KeyMapping> register, String category) {
		for (int i = 0; i < SLOTS; i++) KEYS[i] = register.apply(new KeyMapping("key.aurora_boost.cmd" + (i + 1), InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));
	}

	public static void tick(Minecraft mc) {
		for (int i = 0; i < SLOTS; i++) {
			boolean pressed = false;
			while (KEYS[i].consumeClick()) pressed = true;
			if (pressed && net.aurora.boost.compat.Compat.screen(mc) == null) run(mc, i);
		}
	}

	public static void run(Minecraft mc, int slot) {
		String text = AuroraConfig.get().commandSlots.get(slot).trim();
		var conn = mc.getConnection();
		if (conn == null || text.isEmpty() || System.currentTimeMillis() - last < COOLDOWN_MS) return;
		last = System.currentTimeMillis();
		if (text.startsWith("/")) conn.sendCommand(text.substring(1));
		else conn.sendChat(text);
	}
}
