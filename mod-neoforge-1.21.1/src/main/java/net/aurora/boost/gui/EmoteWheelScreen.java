package net.aurora.boost.gui;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.feature.Cosmetics;
import net.aurora.boost.feature.Emotes;
import net.aurora.boost.feature.Outfits;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.gfx.KeyEvent;
import net.aurora.boost.gfx.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class EmoteWheelScreen extends AuroraBaseScreen {
	private static final int SLOTS = 8;
	private final List<String> emotes = Cosmetics.mine("emote", Emotes.ids());
	private List<String> list = emotes;
	private List<Outfits.Outfit> looks = List.of();
	private boolean outfits;
	private int tab = -1;
	private int page;
	private int hover = -1;
	private final long opened = System.currentTimeMillis();

	public EmoteWheelScreen() {
		super(Component.literal("Emotes"));
	}

	@Override
	protected boolean glassBackground() {
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	public void show(boolean wantOutfits) {
		outfits = wantOutfits;
		page = 0;
		hover = -1;
		if (!outfits) {
			list = emotes;
			return;
		}
		looks = Outfits.load();
		list = new ArrayList<>();
		for (Outfits.Outfit o : looks) list.add(o.name());
		list.add(Tr.get("outfit.random"));
		if (looks.size() < Outfits.MAX) list.add(Tr.get("outfit.save"));
	}

	private String label(int i) {
		return outfits ? list.get(i) : Tr.get("emote." + list.get(i));
	}

	private void tabs(GuiGraphicsExtractor g, int cx, int top, int mx, int my) {
		String[] names = {"Emotes", "Outfits"};
		int w = 58, x0 = cx - w, h = 18;
		Glass.fill(g, x0 - 3, top - 3, cx + w + 3, top + h + 3, 12, Theme.withAlpha(Theme.PANEL, 0.92F));
		tab = -1;
		for (int i = 0; i < 2; i++) {
			int x = x0 + i * w;
			boolean on = outfits == (i == 1), over = mx >= x && mx < x + w && my >= top - 3 && my < top + h + 3;
			if (over) tab = i;
			if (on || over) Glass.fill(g, x, top, x + w, top + h, 9, on ? Theme.VIOLET : Theme.ink(0x1C));
			g.text(font, names[i], x + (w - font.width(names[i])) / 2, top + 5, on ? Theme.onAccent() : Theme.TEXT, false);
		}
	}

	private int pages() {
		return Math.max(1, (list.size() + SLOTS - 1) / SLOTS);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		int cx = width / 2, cy = height / 2;
		float in = Math.min(1F, (System.currentTimeMillis() - opened) / 140F);
		float R = 112 * (0.85F + 0.15F * in), r = 32;
		g.fill(0, 0, width, height, Theme.withAlpha(0xFF000000, 0.28F * in));
		Glass.shadow(g, cx - R - 10, cy - R - 10, cx + R + 10, cy + R + 10, R + 10, 18, 0x60000000);
		Glass.fill(g, cx - R - 10, cy - R - 10, cx + R + 10, cy + R + 10, R + 10, Theme.withAlpha(Theme.PANEL, 0.92F));
		Glass.ring(g, cx - R - 10, cy - R - 10, cx + R + 10, cy + R + 10, R + 10, Theme.ink(0x30));
		double dx = mx - cx, dy = my - cy;
		int n = Math.min(SLOTS, list.size() - page * SLOTS);
		tabs(g, cx, (int) (cy - R - 40), mx, my);
		hover = -1;
		if (n > 0 && tab < 0 && Math.hypot(dx, dy) > r) {
			double ang = (Math.toDegrees(Math.atan2(dx, -dy)) + 360 + 180.0 / SLOTS) % 360;
			int i = (int) (ang / (360.0 / SLOTS));
			if (i < n) hover = i;
		}
		for (int i = 0; i < SLOTS; i++) {
			double ang = Math.toRadians(i * 360.0 / SLOTS);
			float x = (float) (cx + Math.sin(ang) * (R - 30)), y = (float) (cy - Math.cos(ang) * (R - 30));
			boolean on = i == hover;
			if (i >= n) {
				Glass.fill(g, x - 3, y - 3, x + 3, y + 3, 3, Theme.ink(0x18));
				continue;
			}
			float s = on ? 29 : 26;
			Glass.fill(g, x - s, y - s, x + s, y + s, s, on ? Theme.VIOLET : Theme.ink(0x1C));
			String label = label(page * SLOTS + i);
			var f = on ? Fonts.bold() : font;
			int lw = f.width(label);
			if (lw > 54) label = f.plainSubstrByWidth(label, 52) + "\u2026";
			g.text(f, label, (int) (x - Math.min(lw, 56) / 2F), (int) (y - 4), on ? Theme.onAccent() : Theme.TEXT, false);
		}
		Glass.fill(g, cx - r, cy - r, cx + r, cy + r, r, Theme.withAlpha(Theme.BG, 0.95F));
		String mid = hover >= 0 ? label(page * SLOTS + hover) : list.isEmpty() ? Tr.get("emote.none") : outfits ? "Outfits" : "Emotes";
		if (Fonts.bold().width(mid) > 58) mid = Fonts.bold().plainSubstrByWidth(mid, 54) + "\u2026";
		g.text(Fonts.bold(), mid, cx - Fonts.bold().width(mid) / 2, cy - (pages() > 1 ? 7 : 4), Theme.TEXT, false);
		if (pages() > 1) {
			String pg = (page + 1) + " / " + pages();
			g.text(font, pg, cx - font.width(pg) / 2, cy + 5, Theme.TEXT_DIM, false);
		}
		String hint = Tr.get(outfits ? "outfit.hint" : "emote.hint");
		g.text(font, hint, cx - font.width(hint) / 2, (int) (cy + R + 18), Theme.withAlpha(0xFFFFFFFF, 0.75F), true);
	}

	private void choose() {
		if (tab >= 0) {
			show(tab == 1);
			return;
		}
		if (hover >= 0 && minecraft != null) {
			int i = page * SLOTS + hover;
			if (!outfits) Emotes.play(minecraft, list.get(i));
			else if (i < looks.size()) Outfits.wear(looks.get(i).look());
			else if (i == looks.size()) Outfits.random();
			else if (Outfits.saveCurrent()) {
				show(true);
				page = looks.size() / SLOTS;
				return;
			}
		}
		onClose();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			choose();
			return true;
		}
		if (event.button() == 1) {
			onClose();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		if (sy != 0) page = Math.floorMod(page + (sy < 0 ? 1 : -1), pages());
		return true;
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		if (AuroraBoost.emoteKey != null && AuroraBoost.emoteKey.matches(event.key(), event.scancode())) {
			if (System.currentTimeMillis() - opened > 180) choose();
			return true;
		}
		return super.keyReleased(event);
	}

	@Override
	public void onClose() {
		Compat.setScreen(minecraft, null);
	}
}
