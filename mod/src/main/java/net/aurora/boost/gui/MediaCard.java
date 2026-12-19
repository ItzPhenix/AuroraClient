package net.aurora.boost.gui;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.MediaInfo;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class MediaCard {
	public static final int W = 212;
	public static final int H = 56;
	private int x;
	private int y;
	private int w = W;
	private boolean shown;
	public boolean glass;

	public void hide() {
		shown = false;
	}

	public boolean active() {
		if (!enabled()) return false;
		MediaInfo.Track t = MediaInfo.track();
		return t != null && !t.title().isBlank();
	}

	public boolean enabled() {
		return AuroraConfig.get().auroraMenuMedia && MediaInfo.supported();
	}

	private int[] btn(int i) {
		int size = 16;
		int bx = x + H + i * 20;
		return new int[] {bx, y + H - size - 5, size, size};
	}

	private static boolean in(int[] r, double mx, double my) {
		return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
	}

	public void draw(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
		draw(g, x, y, W, mx, my);
	}

	public void draw(GuiGraphicsExtractor g, int x, int y, int width, int mx, int my) {
		this.w = width;
		this.x = x;
		this.y = y;
		shown = false;
		if (!enabled()) return;
		MediaInfo.Track t = MediaInfo.track();
		if (t == null || t.title().isBlank()) return;
		shown = true;
		if (net.aurora.boost.util.LiquidGlass.active()) net.aurora.boost.util.LiquidGlass.card(g, x, y, x + w, y + H, 14, 0x780B1020);
		else {
			Glass.shadow(g, x, y, x + w, y + H, 14, 12, 0x60000814);
			if (glass) TitleBackdrop.glass(g, x, y, x + w, y + H, 14);
			Glass.fill(g, x, y, x + w, y + H, 14, glass ? 0x700B1020 : 0xB00B1020);
			Glass.sheen(g, x, y, x + w, y + H, 14, glass ? 1.0F : 0.7F);
			Glass.ring(g, x, y, x + w, y + H, 14, glass ? 0x40FFFFFF : 0x22FFFFFF);
		}
		int cs = H - 16;
		var cover = MediaInfo.cover();
		if (cover != null) {
			g.blit(net.aurora.boost.compat.Compat.GUI_TEXTURED, cover, x + 8, y + 8, 0F, 0F, cs, cs, 128, 128, 128, 128);
			Glass.ring(g, x + 8, y + 8, x + 8 + cs, y + 8 + cs, cs * 0.14F, 0x30FFFFFF);
		} else {
			Glass.fill(g, x + 8, y + 8, x + 8 + cs, y + 8 + cs, 8, 0x40FFFFFF);
			Fonts.icon(g, Fonts.Icon.SPARKLES.text, x + 8 + cs / 2F, y + 8 + cs / 2F, 0xB0FFFFFF);
		}
		Font b = Fonts.bold();
		Font f = Fonts.small();
		int tx = x + 16 + cs;
		int tw = w - (tx - x) - 10;
		g.text(b, fit(b, t.title(), tw), tx, y + 8, Theme.TEXT, false);
		String sub = t.artist().isBlank() ? app(t.app()) : t.artist();
		g.text(f, fit(f, sub, tw), tx, y + 19, Theme.TEXT_DIM, false);
		if (t.dur() > 1) {
			double p = Math.max(0, Math.min(1, t.position() / t.dur()));
			int by = y + 30;
			Glass.fill(g, tx, by, tx + tw, by + 3, 1.5F, 0x30FFFFFF);
			Glass.fill(g, tx, by, tx + Math.max(3, (int) Math.round(tw * p)), by + 3, 1.5F, Theme.VIOLET);
			String time = clock(t.position()) + " / " + clock(t.dur());
			if (w >= 160) g.text(f, time, x + w - 10 - f.width(time), y + H - 15, Theme.TEXT_DIM, false);
		}
		for (int i = 0; i < 3; i++) {
			int[] r = btn(i);
			boolean hover = in(r, mx, my);
			boolean enabled = i == 1 || (i == 0 ? t.canPrev() : t.canNext());
			int col = !enabled ? 0x50FFFFFF : hover ? 0xFFFFFFFF : 0xD0E6E8F5;
			if (i == 1) {
				Glass.fill(g, r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1] + r[3] + 1, 9, hover ? Theme.lerp(Theme.VIOLET, 0xFFFFFFFF, 0.15F) : Theme.VIOLET);
				col = 0xFFFFFFFF;
			} else if (hover && enabled) Glass.fill(g, r[0], r[1], r[0] + r[2], r[1] + r[3], 8, 0x26FFFFFF);
			float cx = r[0] + r[2] / 2F, cy = r[1] + r[3] / 2F;
			if (i == 1) {
				if (t.playing()) {
					Glass.fill(g, cx - 3.5F, cy - 4, cx - 1.2F, cy + 4, 1, col);
					Glass.fill(g, cx + 1.2F, cy - 4, cx + 3.5F, cy + 4, 1, col);
				} else Glass.arrow(g, cx + 0.8, cy, 0, 4.2, -3.6, 4.4, col, 0);
			} else {
				double dir = i == 0 ? Math.PI : 0;
				double sx = i == 0 ? 1.2 : -1.2;
				Glass.arrow(g, cx + sx, cy, dir, 3.4, -2.8, 3.8, col, 0);
				float bx = i == 0 ? cx - 3.6F : cx + 2.4F;
				Glass.fill(g, bx, cy - 3.8F, bx + 1.4F, cy + 3.8F, 0.6F, col);
			}
		}
	}

	public boolean click(double mx, double my) {
		if (!shown) return false;
		String[] cmd = {"prev", "toggle", "next"};
		for (int i = 0; i < 3; i++) if (in(btn(i), mx, my)) {
			MediaInfo.command(cmd[i]);
			return true;
		}
		return mx >= x && mx < x + w && my >= y && my < y + H;
	}

	private static String app(String id) {
		if (id == null || id.isBlank()) return Tr.get("media.unknown");
		String s = id.toLowerCase(java.util.Locale.ROOT);
		if (s.contains("spotify")) return "Spotify";
		if (s.contains("chrome")) return "Chrome";
		if (s.contains("msedge")) return "Edge";
		if (s.contains("firefox")) return "Firefox";
		if (s.contains("zune") || s.contains("media")) return Tr.get("media.player");
		int i = id.lastIndexOf('!');
		String n = i >= 0 ? id.substring(i + 1) : id;
		n = n.replace(".exe", "");
		return n.isEmpty() ? id : Character.toUpperCase(n.charAt(0)) + n.substring(1);
	}

	private static String clock(double s) {
		int t = (int) Math.max(0, Math.round(s));
		return t / 60 + ":" + String.format("%02d", t % 60);
	}

	private static String clean(String s) {
		StringBuilder b = new StringBuilder(s.length());
		s.codePoints().forEach(cp -> {
			int t = Character.getType(cp);
			if (cp > 0xFFFF || t == Character.FORMAT || t == Character.SURROGATE || t == Character.PRIVATE_USE || cp >= 0xFE00 && cp <= 0xFE0F || cp == 0x20E3) return;
			b.appendCodePoint(cp);
		});
		return b.toString().replaceAll("\\s{2,}", " ").trim();
	}

	private static String fit(Font font, String s, int max) {
		s = clean(s);
		if (font.width(s) <= max) return s;
		int end = s.length();
		while (end > 0 && font.width(s.substring(0, end) + "…") > max) end--;
		return s.substring(0, end) + "…";
	}
}
