package net.aurora.boost.feature;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;

public final class ChatStyle {
	public static final java.util.List<String> STYLES = java.util.List.of("vanilla", "glass", "solid", "minimal");

	private ChatStyle() {
	}

	public static boolean custom() {
		return !"vanilla".equals(AuroraConfig.get().chatStyle);
	}

	public static int background(int vanillaColor, float vanillaOpacity) {
		AuroraConfig c = AuroraConfig.get();
		int a = vanillaColor >>> 24;
		float fade = vanillaOpacity > 0.01F ? Math.min(1F, a / (vanillaOpacity * 255F)) : 1F;
		float op = c.chatOpacity / 100F;
		return switch (c.chatStyle) {
			case "minimal" -> 0;
			case "solid" -> Theme.withAlpha(Theme.frost ? 0xFFF4F7FB : 0xFF000000, Math.min(1F, op) * fade);
			default -> Theme.withAlpha(Theme.frost ? 0xFFF4F7FB : Theme.mono ? 0xFF0A0A0A : 0xFF0B1424, op * fade);
		};
	}

	public static int bar(int vanillaColor, float vanillaOpacity) {
		AuroraConfig c = AuroraConfig.get();
		if (c.chatAccentBar == 0 || "vanilla".equals(c.chatStyle)) return 0;
		int a = vanillaColor >>> 24;
		float fade = vanillaOpacity > 0.01F ? Math.min(1F, a / (vanillaOpacity * 255F)) : 1F;
		return Theme.withAlpha(Theme.VIOLET, fade);
	}

	public static float vanillaOpacity() {
		return Minecraft.getInstance().options.textBackgroundOpacity().get().floatValue();
	}
}
