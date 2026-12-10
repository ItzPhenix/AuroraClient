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
	public static final int PANEL_W = 236;
	public static final int BTN_H = 20;
	public static final int GAP = 4;
	private static final java.util.Set<String> GROUP_BEFORE = java.util.Set.of("menu.options", "menu.disconnect", "menu.returnToMenu", "menu.quit", "menu.sendFeedback", "menu.shareToLan", "menu.server_links", "menu.playerReporting");

	private MenuChrome() {
	}

	public record Layout(int x, int y, int w, int h, int contentTop, boolean tight) {
	}

	static String key(AbstractWidget w) {
		Component c = w.getMessage();
		return c != null && c.getContents() instanceof TranslatableContents t ? t.getKey() : "";
	}

	static boolean ours(AbstractWidget w) {
		return w instanceof PlayerSkinWidget || w instanceof StringWidget || w instanceof PlainTextButton;
	}

	public static Layout layout(Screen s, int headerH, boolean center) {
		return layout(s, headerH, center, 0.42F);
	}

	public static Layout layout(Screen s, int headerH, boolean center, float narrowFrac) {
		List<AbstractWidget> main = new ArrayList<>();
		List<AbstractWidget> icons = new ArrayList<>();
		for (GuiEventListener e : s.children()) {
			if (!(e instanceof AbstractWidget w) || !net.aurora.boost.compat.Compat.visible(w) || ours(w)) continue;
			if (w.getWidth() <= 24 && w.getHeight() <= 24) icons.add(w);
			else if (w instanceof AbstractButton) main.add(w);
		}
		int groups = 0;
		for (int i = 1; i < main.size(); i++) if (GROUP_BEFORE.contains(key(main.get(i))) && !GROUP_BEFORE.contains(key(main.get(i - 1)))) groups++;
		int gap = GAP, groupGap = 8, iconGap = 30, padTop = 14, padBottom = 16;
		int body = main.size() * (BTN_H + gap) - gap + groups * groupGap + (icons.isEmpty() ? 0 : iconGap);
		int h = headerH + body + padTop + padBottom;
		boolean compact = h > s.height - 16;
		if (compact) {
			gap = 2;
			groupGap = 4;
			iconGap = 26;
			padTop = 10;
			padBottom = 10;
			body = main.size() * (BTN_H + gap) - gap + groups * groupGap + (icons.isEmpty() ? 0 : iconGap);
			h = headerH + body + padTop + padBottom;
		}
		boolean tight = h > s.height - 16;
		if (tight) {
			headerH = 22;
			groupGap = 0;
			padTop = 8;
			padBottom = 6;
			body = main.size() * (BTN_H + gap) - gap + (icons.isEmpty() ? 0 : iconGap);
			h = headerH + body + padTop + padBottom;
		}
		int pw = s.width < 560 ? Math.max(170, Math.min(PANEL_W, (int) (s.width * narrowFrac))) : PANEL_W;
		int bw = pw - 28;
		int x = compact || s.width < 560 ? Math.max(8, Math.min(40, s.width / 40)) : Math.max(12, Math.min(40, s.width / 28));
		int y = center ? Math.max(8, (s.height - h) / 2) : Math.max(8, s.height / 2 - h / 2);
		if (h > s.height - 16) y = 8;
		int cy = y + headerH + padTop;
		for (int i = 0; i < main.size(); i++) {
			AbstractWidget w = main.get(i);
			if (i > 0 && GROUP_BEFORE.contains(key(w)) && !GROUP_BEFORE.contains(key(main.get(i - 1)))) cy += groupGap;
			w.setX(x + 14);
			w.setY(cy);
			w.setWidth(bw);
			w.setHeight(BTN_H);
			cy += BTN_H + gap;
		}
		int ix = x + 14;
		if (!icons.isEmpty()) cy += iconGap - 24;
		for (AbstractWidget w : icons) {
			w.setX(ix);
			w.setY(cy);
			ix += w.getWidth() + 4;
		}
		return new Layout(x, y, pw, Math.min(s.height - 16, h), y + headerH, tight);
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
		if (glass) {
			float x0 = l.x(), y0 = l.y(), x1 = l.x() + l.w(), y1 = l.y() + l.h();
			Glass.shadow(g, x0, y0, x1, y1, 16, 16, 0x60000814);
			TitleBackdrop.glass(g, x0, y0, x1, y1, 16);
			Glass.fill(g, x0, y0, x1, y1, 16, 0x6A0A1322);
			Glass.sheen(g, x0, y0, x1, y1, 16, 1.0F);
			Glass.ring(g, x0, y0, x1, y1, 16, 0x40FFFFFF);
		} else Glass.panel(g, l.x(), l.y(), l.x() + l.w(), l.y() + l.h(), 16);
		if (l.tight()) {
			Glass.logo(g, l.x() + 12, l.y() + 7, 16);
			g.text(Fonts.bold(), title, l.x() + 34, l.y() + 11, Theme.TEXT, false);
			g.fill(l.x() + 14, l.contentTop() + 3, l.x() + l.w() - 14, l.contentTop() + 4, Theme.ink(0x18));
			return;
		}
		Glass.logo(g, l.x() + 14, l.y() + 14, 26);
		g.text(Fonts.title(), title, l.x() + 48, l.y() + 15, Theme.TEXT, false);
		if (sub != null && !sub.isEmpty()) g.text(Fonts.small(), fit(sub, l.w() - 62), l.x() + 48, l.y() + 29, Theme.TEXT_DIM, false);
		g.fill(l.x() + 14, l.contentTop() + 4, l.x() + l.w() - 14, l.contentTop() + 5, Theme.ink(0x18));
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
