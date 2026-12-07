package net.aurora.boost.feature;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class Alerts {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final long SHOW_MS = 3500;
	private static final String[] warned = new String[SLOTS.length];
	private static ItemStack shown = ItemStack.EMPTY;
	private static int shownPct;
	private static long shownAt;
	private static int ticks;

	private Alerts() {
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null) {
			java.util.Arrays.fill(warned, null);
			return;
		}
		if (++ticks % 5 != 0) return;
		AuroraConfig c = AuroraConfig.get();
		if (!c.durabilityAlert || mc.player.isCreative() || mc.player.isSpectator()) return;
		for (int i = 0; i < SLOTS.length; i++) {
			ItemStack s = mc.player.getItemBySlot(SLOTS[i]);
			if (s.isEmpty() || !s.isDamageableItem() || s.getMaxDamage() <= 0) {
				warned[i] = null;
				continue;
			}
			int pct = Math.round(100F * (s.getMaxDamage() - s.getDamageValue()) / s.getMaxDamage());
			String key = s.getItem() + "|" + s.getHoverName().getString();
			if (pct > c.durabilityAlertPercent + 3) {
				if (key.equals(warned[i])) warned[i] = null;
				continue;
			}
			if (pct > c.durabilityAlertPercent || key.equals(warned[i])) continue;
			warned[i] = key;
			shown = s.copy();
			shownPct = pct;
			shownAt = System.currentTimeMillis();
			if (c.durabilityAlertSound) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 0.6F, 0.9F));
		}
	}

	public static void render(GuiGraphicsExtractor g, Minecraft mc) {
		if (mc.player == null) return;
		AuroraConfig c = AuroraConfig.get();
		if (c.lowHealthWarning) lowHealth(g, mc, c);
		long age = System.currentTimeMillis() - shownAt;
		if (!shown.isEmpty() && age < SHOW_MS) durability(g, mc, age);
	}

	private static void lowHealth(GuiGraphicsExtractor g, Minecraft mc, AuroraConfig c) {
		if (mc.player.isCreative() || mc.player.isSpectator() || mc.player.isDeadOrDying()) return;
		float hp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
		float limit = c.lowHealthHearts * 2F;
		if (hp > limit) return;
		float k = 1F - Math.max(0F, hp - 1F) / Math.max(1F, limit);
		double speed = 1.2 + 2.2 * k;
		float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 1000.0 * Math.PI * 2 * speed));
		float a = (0.18F + 0.34F * k) * (0.65F + 0.35F * pulse);
		int w = g.guiWidth(), h = g.guiHeight();
		int band = Math.max(18, Math.min(w, h) / 6);
		int col = 0xC81E1E;
		int solid = ((int) (a * 255) << 24) | col;
		int clear = col;
		g.fillGradient(0, 0, w, band, solid, clear);
		g.fillGradient(0, h - band, w, h, clear, solid);
		int steps = 12;
		for (int i = 0; i < steps; i++) {
			int ai = (int) (a * 255 * (1F - (float) i / steps));
			int x0 = band * i / steps, x1 = band * (i + 1) / steps;
			g.fill(x0, band, x1, h - band, (ai << 24) | col);
			g.fill(w - x1, band, w - x0, h - band, (ai << 24) | col);
		}
	}

	private static void durability(GuiGraphicsExtractor g, Minecraft mc, long age) {
		float in = Math.min(1F, age / 180F);
		float out = Math.min(1F, (SHOW_MS - age) / 400F);
		float a = Math.min(in, out);
		Font f = Fonts.hud();
		String title = Tr.get("alert.durability", shownPct);
		String name = shown.getHoverName().getString();
		int tw = Math.max(f.width(title), f.width(name));
		int w = tw + 36, h = 30;
		int x = (g.guiWidth() - w) / 2;
		int y = g.guiHeight() / 4 - (int) ((1F - in) * 8);
		int bg = ((int) (a * 0xC8) << 24) | 0x140A0A;
		g.fill(x, y, x + w, y + h, bg);
		int accent = ((int) (a * 255) << 24) | (shownPct <= 5 ? 0xEF4444 : 0xF59E0B);
		g.fill(x, y, x + 2, y + h, accent);
		g.fill(x + 2, y + h - 2, x + 2 + (int) ((w - 2) * Math.max(0.02F, shownPct / 100F)), y + h, accent);
		if (a > 0.3F) g.item(shown, x + 8, y + 7);
		g.text(f, title, x + 30, y + 6, ((int) (a * 255) << 24) | (accent & 0xFFFFFF), true);
		g.text(f, name, x + 30, y + 17, ((int) (a * 255) << 24) | (Theme.TEXT & 0xFFFFFF), true);
	}
}
