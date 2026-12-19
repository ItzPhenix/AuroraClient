package net.aurora.boost.gui;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.PlayerSkinWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class MenuChrome {
	public static final int PANEL_W = 172;
	public static final int BTN_H = 16;
	public static final int GAP = 3;
	public static final int TITLE_H = 24;
	public static final int TITLE_GAP = 7;
	private static final java.util.Set<String> GROUP_BEFORE = java.util.Set.of("menu.options", "menu.disconnect", "menu.returnToMenu", "menu.quit", "menu.sendFeedback", "menu.shareToLan", "menu.server_links", "menu.playerReporting");

	private MenuChrome() {
	}

	public record Layout(int x, int y, int w, int h, int contentTop, boolean tight, int titleY) {
	}

	static String key(AbstractWidget w) {
		Component c = w.getMessage();
		return c != null && c.getContents() instanceof TranslatableContents t ? t.getKey() : "";
	}

	static boolean essential(AbstractWidget w) {
		return w.getClass().getName().startsWith("gg.essential.");
	}

	static boolean ours(AbstractWidget w) {
		return w instanceof PlayerSkinWidget || w instanceof StringWidget || w instanceof PlainTextButton || essential(w);
	}

	public static Layout layout(Screen s) {
		List<AbstractWidget> main = new ArrayList<>();
		List<AbstractWidget> icons = new ArrayList<>();
		for (GuiEventListener e : s.children()) {
			if (!(e instanceof AbstractWidget w) || !net.aurora.boost.compat.Compat.visible(w) || ours(w)) continue;
			if (w.getWidth() <= 24 && w.getHeight() <= 24) icons.add(w);
			else if (w instanceof AbstractButton) main.add(w);
		}
		int groups = 0;
		for (int i = 1; i < main.size(); i++) if (GROUP_BEFORE.contains(key(main.get(i))) && !GROUP_BEFORE.contains(key(main.get(i - 1)))) groups++;
		int bh = BTN_H, gap = GAP, groupGap = 6, iconGap = 24, pad = 8;
		int titleH = TITLE_H, titleGap = TITLE_GAP;
		int body = main.size() * (bh + gap) - gap + groups * groupGap + (icons.isEmpty() ? 0 : iconGap);
		int h = body + pad * 2;
		int avail = s.height - 16;
		if (h + titleH + titleGap > avail) {
			gap = 2;
			groupGap = 4;
			iconGap = 24;
			pad = 7;
			titleH = 16;
			titleGap = 5;
			body = main.size() * (bh + gap) - gap + groups * groupGap + (icons.isEmpty() ? 0 : iconGap);
			h = body + pad * 2;
		}
		boolean tight = h + titleH + titleGap > avail;
		if (tight) {
			titleH = 0;
			titleGap = 0;
			groupGap = 0;
			body = main.size() * (bh + gap) - gap + (icons.isEmpty() ? 0 : iconGap);
			h = body + pad * 2;
		}
		int half = s.width / 2;
		int pw = Math.max(150, Math.min(PANEL_W, half - 24));
		int bw = pw - pad * 2;
		int x = Math.max(8, half / 2 - pw / 2);
		int total = titleH + titleGap + h;
		int top = Math.max(8, (s.height - total) / 2);
		int y = top + titleH + titleGap;
		if (y + h > s.height - 8) y = Math.max(8, s.height - 8 - h);
		int cy = y + pad;
		for (int i = 0; i < main.size(); i++) {
			AbstractWidget w = main.get(i);
			if (i > 0 && GROUP_BEFORE.contains(key(w)) && !GROUP_BEFORE.contains(key(main.get(i - 1)))) cy += groupGap;
			w.setX(x + pad);
			w.setY(cy);
			w.setWidth(bw);
			w.setHeight(bh);
			cy += bh + gap;
		}
		if (!icons.isEmpty()) {
			cy += iconGap - 22;
			int iw = 0;
			for (AbstractWidget w : icons) iw += w.getWidth() + 4;
			int ix = x + pw / 2 - (iw - 4) / 2;
			for (AbstractWidget w : icons) {
				w.setX(ix);
				w.setY(cy);
				ix += w.getWidth() + 4;
			}
		}
		return new Layout(x, y, pw, Math.min(s.height - 16, h), y + pad, tight, top);
	}

	public static void backdrop(GuiGraphicsExtractor g, int w, int h, boolean world) {
		if (world) {
			g.fillGradient(0, 0, w, h, 0x66050712, 0xA0050712);
		} else {
			g.fillGradient(0, 0, w, h, 0x40070A18, 0xB0050610);
		}
		int sw = Math.max(120, w / 3);
		for (int i = 0; i < 8; i++) g.fill(0, 0, sw - i * sw / 9, h, 0x0B050712);
	}

	public static void panel(GuiGraphicsExtractor g, Layout l, String title, String sub) {
		panel(g, l, title, sub, false);
	}

	public static void panel(GuiGraphicsExtractor g, Layout l, String title, String sub, boolean glass) {
		float x0 = l.x(), y0 = l.y(), x1 = l.x() + l.w(), y1 = l.y() + l.h();
		float rad = 11;
		if (net.aurora.boost.util.LiquidGlass.active()) net.aurora.boost.util.LiquidGlass.card(g, x0, y0, x1, y1, rad, 0x5C0A1322);
		else if (glass) {
			Glass.shadow(g, x0, y0, x1, y1, rad, 14, 0x50000814);
			TitleBackdrop.glass(g, x0, y0, x1, y1, rad);
			Glass.fill(g, x0, y0, x1, y1, rad, 0x5A0A1322);
			Glass.sheen(g, x0, y0, x1, y1, rad, 0.85F);
			Glass.ring(g, x0, y0, x1, y1, rad, 0x38FFFFFF);
		} else {
			Glass.shadow(g, x0, y0, x1, y1, rad, 14, 0x60000814);
			Glass.fill(g, x0, y0, x1, y1, rad, 0x9A0A1322);
			Glass.sheen(g, x0, y0, x1, y1, rad, 0.7F);
			Glass.ring(g, x0, y0, x1, y1, rad, 0x30FFFFFF);
		}
		if (l.tight()) return;
		int ty = l.titleY();
		int th = l.y() - TITLE_GAP + 2 - ty;
		if (th >= 20) {
			Glass.logo(g, l.x() + 1, ty - 1, 25);
			g.text(Fonts.title(), title, l.x() + 31, ty + 2, Theme.TEXT, true);
			if (sub != null && !sub.isEmpty()) g.text(Fonts.small(), fit(sub, l.w() - 34), l.x() + 31, ty + 14, 0xD8FFFFFF, true);
		} else {
			Glass.logo(g, l.x() + 2, ty, 13);
			g.text(Fonts.bold(), title, l.x() + 19, ty + 3, Theme.TEXT, true);
		}
	}

	static String fit(String s, int max) {
		var f = Fonts.small();
		if (f.width(s) <= max) return s;
		int end = s.length();
		while (end > 0 && f.width(s.substring(0, end) + "…") > max) end--;
		return s.substring(0, end) + "…";
	}

	public static boolean enabled() {
		return AuroraConfig.get().auroraMenus;
	}
}
