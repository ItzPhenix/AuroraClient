package net.aurora.boost.util;

import net.aurora.boost.compat.SceneTexture;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class LiquidGlass {
	private static boolean wanted;
	private static boolean ownBlur;

	private LiquidGlass() {
	}

	public static boolean enabled() {
		return AuroraConfig.get().liquidGlass && !Theme.mono && !Theme.frost && SceneTexture.usable();
	}

	public static boolean capture(GuiGraphicsExtractor g) {
		if (wanted) return true;
		if (!enabled() || !SceneTexture.ensure()) return false;
		g.nextStratum();
		try {
			g.blurBeforeThisStratum();
			ownBlur = true;
		} catch (IllegalStateException e) {
			ownBlur = false;
		}
		wanted = true;
		return true;
	}

	public static boolean active() {
		return wanted;
	}

	public static boolean take() {
		boolean w = wanted;
		wanted = false;
		return w;
	}

	public static void endFrame() {
		wanted = false;
	}

	public static boolean ownBlur() {
		return ownBlur;
	}

	public static void lens(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float radius) {
		lens(g, x0, y0, x1, y1, radius, 1F);
	}

	public static void lens(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float radius, float strength) {
		if (!wanted || SceneTexture.PIPELINE == null) return;
		double s = Glass.scale(g);
		int px0 = (int) Math.round(x0 * s), py0 = (int) Math.round(y0 * s), px1 = (int) Math.round(x1 * s), py1 = (int) Math.round(y1 * s);
		int w = px1 - px0, h = py1 - py0;
		if (w < 6 || h < 6) return;
		int r = Math.max(0, Math.min(255, Math.min((int) Math.round(radius * s), Math.min(w, h) / 2)));
		int bez = (int) Math.round(Math.max(6 * s, Math.min(Math.max(r, 10 * s) * 1.7, Math.min(w, h) * 0.44)));
		bez = Math.max(2, Math.min(255, Math.min(bez, Math.min(w, h) / 2)));
		int amt = Math.max(0, Math.min(255, Math.round(105 * strength)));
		int color = amt << 24 | r << 16 | bez << 8 | 0x40;
		int mx = px0 + w / 2, my = py0 + h / 2;
		int lw = mx - px0, rw = px1 - mx, th = my - py0, bh = py1 - my;
		g.pose().pushMatrix();
		g.pose().scale((float) (1 / s), (float) (1 / s));
		quad(g, px0, py0, lw, th, 0, 0, lw, th, color);
		quad(g, mx, py0, rw, th, rw, 0, -rw, th, color);
		quad(g, px0, my, lw, bh, 0, bh, lw, -bh, color);
		quad(g, mx, my, rw, bh, rw, bh, -rw, -bh, color);
		g.pose().popMatrix();
	}

	private static void quad(GuiGraphicsExtractor g, int x, int y, int w, int h, int u, int v, int rw, int rh, int color) {
		if (w <= 0 || h <= 0) return;
		g.blit(SceneTexture.PIPELINE, SceneTexture.ID, x, y, u, v, w, h, rw, rh, 1, 1, color);
	}

	public static void card(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float radius, int tint) {
		Glass.shadow(g, x0, y0, x1, y1, radius, 14, 0x50000814);
		lens(g, x0, y0, x1, y1, radius);
		Glass.fill(g, x0, y0, x1, y1, radius, tint);
		Glass.sheen(g, x0, y0, x1, y1, radius, 0.75F);
		Glass.ring(g, x0, y0, x1, y1, radius, 0x3CFFFFFF);
	}
}
