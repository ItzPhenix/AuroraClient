package net.aurora.boost.feature;

import java.util.List;
import java.util.Locale;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

public final class Visuals {
	public static final List<String> OUTLINE_COLORS = List.of("black", "white", "violet", "cyan", "green", "yellow", "orange", "red", "pink", "rainbow");
	private static final int[] RGB = {0x000000, 0xFFFFFF, 0xA78BFA, 0x22D3EE, 0x4ADE80, 0xFACC15, 0xFB923C, 0xEF4444, 0xF472B6, 0};

	private Visuals() {
	}

	public static boolean outlineOn() {
		return AuroraConfig.get().outlineCustom;
	}

	public static int outlineColor() {
		AuroraConfig c = AuroraConfig.get();
		int i = Math.max(0, OUTLINE_COLORS.indexOf(c.outlineColor));
		int rgb = RGB[i];
		if ("rainbow".equals(c.outlineColor)) rgb = java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 4000) / 4000F, 0.75F, 1F) & 0xFFFFFF;
		int a = Math.round(c.outlineAlpha * 2.55F);
		return (Math.max(0, Math.min(255, a)) << 24) | rgb;
	}

	public static float outlineWidth(float vanilla) {
		return vanilla * AuroraConfig.get().outlineWidth / 100F;
	}

	public static Component healthTag(LivingEntity e, double distSq) {
		AuroraConfig c = AuroraConfig.get();
		if (!c.healthTags || e instanceof ArmorStand || e.isInvisible() || e.isDeadOrDying()) return null;
		if (e instanceof Player && !c.healthTagsPlayers) return null;
		if (distSq > (double) c.healthTagDistance * c.healthTagDistance) return null;
		float hp = e.getHealth() + e.getAbsorptionAmount(), max = e.getMaxHealth();
		if (max <= 0) return null;
		float f = Math.min(1F, e.getHealth() / max);
		ChatFormatting col = f > 0.66F ? ChatFormatting.GREEN : f > 0.33F ? ChatFormatting.YELLOW : ChatFormatting.RED;
		MutableComponent out = Component.literal("❤ ").withStyle(ChatFormatting.RED).append(Component.literal(num(hp)).withStyle(col));
		out.append(Component.literal("/" + num(max)).withStyle(ChatFormatting.WHITE));
		return out;
	}

	private static String num(float v) {
		return Math.abs(v - Math.round(v)) < 0.05F ? String.valueOf(Math.round(v)) : String.format(Locale.ROOT, "%.1f", v);
	}

	public static int pingColor(int ms) {
		return ms < 0 ? 0xFF9CA3AF : ms < 80 ? 0xFF4ADE80 : ms < 150 ? 0xFFA3E635 : ms < 300 ? 0xFFFACC15 : ms < 600 ? 0xFFFB923C : 0xFFEF4444;
	}
}
