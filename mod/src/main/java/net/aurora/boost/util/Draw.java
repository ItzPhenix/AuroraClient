package net.aurora.boost.util;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Draw {
	private Draw() {
	}

	public static void rounded(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
		if (Theme.clean) {
			Glass.fill(g, x0, y0, x1, y1, radius(x1 - x0, y1 - y0), color);
			return;
		}
		if (x1 - x0 < 3 || y1 - y0 < 3) {
			g.fill(x0, y0, x1, y1, color);
			return;
		}
		g.fill(x0 + 1, y0, x1 - 1, y0 + 1, color);
		g.fill(x0, y0 + 1, x1, y1 - 1, color);
		g.fill(x0 + 1, y1 - 1, x1 - 1, y1, color);
	}

	public static float radius(float w, float h) {
		return Math.min(7F, Math.min(w, h) * 0.36F);
	}

	public static void tile(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
		rounded(g, x0, y0, x1, y1, color);
		if (Theme.clean) Glass.sheen(g, x0, y0, x1, y1, radius(x1 - x0, y1 - y0), 0.75F);
	}

	public static void panel(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color, int accent) {
		if (Theme.clean) {
			Glass.panel(g, x0, y0, x1, y1, 12);
			return;
		}
		g.fill(x0, y0, x1, y1, color);
		g.fill(x0, y0, x1, y0 + 2, accent);
	}

	public static void backdrop(GuiGraphicsExtractor g, int w, int h, int color) {
		if (!Theme.clean) g.fill(0, 0, w, h, color);
	}

	public static void dot(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
		if (Theme.clean) Glass.fill(g, x0, y0, x1, y1, (x1 - x0) / 2F, color);
		else g.fill(x0, y0, x1, y1, color);
	}

	public static void marker(GuiGraphicsExtractor g, int half, int inner, int rim, int color) {
		if (Theme.clean) {
			Glass.marker(g, half, inner, rim, color);
			return;
		}
		g.fill(-half, -half, half, half, rim);
		g.fill(-inner, -inner, inner, inner, color);
	}

	public static void accentBar(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, float alpha) {
		int w = x1 - x0;
		if (w <= 0) return;
		if (Theme.clean) {
			Glass.fill(g, x0, y0, x1, y1, radius(w, y1 - y0), Theme.withAlpha(Theme.VIOLET, alpha));
			return;
		}
		int steps = Math.max(1, Math.min(w, 32));
		for (int i = 0; i < steps; i++) {
			int a = x0 + w * i / steps;
			int b = x0 + w * (i + 1) / steps;
			g.fill(a, y0, b, y1, Theme.withAlpha(Theme.accent(i / (float) Math.max(1, steps - 1)), alpha));
		}
	}

	public static void border(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
		if (Theme.clean) {
			Glass.ring(g, x0, y0, x1, y1, radius(x1 - x0, y1 - y0), color);
			return;
		}
		g.fill(x0, y0, x1, y0 + 1, color);
		g.fill(x0, y1 - 1, x1, y1, color);
		g.fill(x0, y0 + 1, x0 + 1, y1 - 1, color);
		g.fill(x1 - 1, y0 + 1, x1, y1 - 1, color);
	}

	public static void arrow(GuiGraphicsExtractor g, double x, double y, double ang, double tip, double back, double halfWidth, int fill, int outline) {
		if (Theme.clean) {
			Glass.arrow(g, x, y, ang, tip, back, halfWidth, fill, outline);
			return;
		}
		double cos = Math.cos(ang);
		double sin = Math.sin(ang);
		int r = (int) Math.ceil(Math.max(tip, Math.abs(back)) + halfWidth + 3);
		for (int pass = 0; pass < 2; pass++) {
			double grow = pass == 0 ? 1.4 : 0;
			for (int py = -r; py <= r; py++) {
				for (int pxl = -r; pxl <= r; pxl++) {
					double lx = pxl * cos + py * sin;
					double ly = -pxl * sin + py * cos;
					double t = tip + grow;
					double b = back - grow;
					if (lx > t || lx < b) continue;
					double hw = (t - lx) / (t - b) * (halfWidth + grow);
					if (Math.abs(ly) <= hw) {
						int fx = (int) Math.round(x + pxl);
						int fy = (int) Math.round(y + py);
						g.fill(fx, fy, fx + 1, fy + 1, pass == 0 ? outline : fill);
					}
				}
			}
		}
	}
}
