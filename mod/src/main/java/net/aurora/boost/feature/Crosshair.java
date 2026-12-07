package net.aurora.boost.feature;

import net.aurora.boost.compat.Compat;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Crosshair {
	public static final int CROSS = 0;
	public static final int DOT = 1;
	public static final int CIRCLE = 2;
	public static final int T_SHAPE = 3;
	public static final int STYLES = 4;

	private Crosshair() {
	}

	public static boolean active() {
		return AuroraConfig.get().crosshairCustom;
	}

	public static void renderHud(GuiGraphicsExtractor g, Minecraft mc) {
		if (!active() || mc.player == null || Compat.screen(mc) != null) return;
		if (!mc.options.getCameraType().isFirstPerson()) return;
		double speed = Math.hypot(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().z);
		int extra = AuroraConfig.get().crosshairDynamic ? (int) Math.min(6, Math.round(speed * 14)) + (mc.player.onGround() ? 0 : 2) : 0;
		draw(g, g.guiWidth() / 2, g.guiHeight() / 2, extra);
	}

	public static void draw(GuiGraphicsExtractor g, int cx, int cy, int extra) {
		float sc = Math.max(10, Math.min(300, AuroraConfig.get().crosshairScale)) / 100F;
		if (sc == 1F) {
			drawRaw(g, cx, cy, extra);
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().scale(sc, sc);
		drawRaw(g, 0, 0, extra);
		g.pose().popMatrix();
	}

	private static void drawRaw(GuiGraphicsExtractor g, int cx, int cy, int extra) {
		AuroraConfig c = AuroraConfig.get();
		int alpha = Math.max(10, Math.min(100, c.crosshairAlpha)) * 255 / 100;
		int color = (alpha << 24) | (clamp(c.crosshairR) << 16) | (clamp(c.crosshairG) << 8) | clamp(c.crosshairB);
		int outline = (alpha << 24);
		int size = Math.max(1, c.crosshairSize);
		int t = Math.max(1, c.crosshairThickness);
		int gap = Math.max(0, c.crosshairGap) + extra;
		int lo = t / 2;
		int hi = cx - lo + t;
		int vi = cy - lo + t;
		switch (c.crosshairStyle) {
			case DOT -> box(g, cx - lo, cy - lo, t, t, color, outline, c.crosshairOutline);
			case CIRCLE -> ring(g, cx, cy, size + extra, t, color, outline, c.crosshairOutline);
			case T_SHAPE -> {
				box(g, cx - lo - gap - size, cy - lo, size, t, color, outline, c.crosshairOutline);
				box(g, hi + gap, cy - lo, size, t, color, outline, c.crosshairOutline);
				box(g, cx - lo, vi + gap, t, size, color, outline, c.crosshairOutline);
			}
			default -> {
				box(g, cx - lo - gap - size, cy - lo, size, t, color, outline, c.crosshairOutline);
				box(g, hi + gap, cy - lo, size, t, color, outline, c.crosshairOutline);
				box(g, cx - lo, cy - lo - gap - size, t, size, color, outline, c.crosshairOutline);
				box(g, cx - lo, vi + gap, t, size, color, outline, c.crosshairOutline);
			}
		}
		if (c.crosshairDot && c.crosshairStyle != DOT) box(g, cx - lo, cy - lo, t, t, color, outline, c.crosshairOutline);
	}

	private static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int color, int outline, boolean withOutline) {
		if (withOutline) g.fill(x - 1, y - 1, x + w + 1, y + h + 1, outline);
		g.fill(x, y, x + w, y + h, color);
	}

	private static void ring(GuiGraphicsExtractor g, int cx, int cy, int r, int t, int color, int outline, boolean withOutline) {
		int ro = r + 1;
		for (int dy = -ro - 1; dy <= ro + 1; dy++) {
			for (int dx = -ro - 1; dx <= ro + 1; dx++) {
				double d = Math.sqrt(dx * dx + dy * dy);
				boolean in = d <= r + 0.5 && d >= r - t + 0.5;
				if (in) g.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
				else if (withOutline && d <= r + 1.5 && d >= r - t - 0.5) g.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, outline);
			}
		}
	}

	private static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}
}
