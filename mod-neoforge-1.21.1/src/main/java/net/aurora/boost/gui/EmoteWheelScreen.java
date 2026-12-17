package net.aurora.boost.gui;

import java.util.List;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.feature.Cosmetics;
import net.aurora.boost.feature.Emotes;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.gfx.KeyEvent;
import net.aurora.boost.gfx.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class EmoteWheelScreen extends AuroraBaseScreen {
	private static final int SLOTS = 8;
	private final List<String> list = Cosmetics.mine("emote", Emotes.ids());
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
		hover = -1;
		if (n > 0 && Math.hypot(dx, dy) > r) {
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
			String id = list.get(page * SLOTS + i);
			float s = on ? 29 : 26;
			Glass.fill(g, x - s, y - s, x + s, y + s, s, on ? Theme.VIOLET : Theme.ink(0x1C));
			String label = Tr.get("emote." + id);
			var f = on ? Fonts.bold() : font;
			int lw = f.width(label);
			if (lw > 54) label = f.plainSubstrByWidth(label, 52) + "\u2026";
			g.text(f, label, (int) (x - Math.min(lw, 56) / 2F), (int) (y - 4), on ? Theme.onAccent() : Theme.TEXT, false);
		}
		Glass.fill(g, cx - r, cy - r, cx + r, cy + r, r, Theme.withAlpha(Theme.BG, 0.95F));
		String mid = hover >= 0 ? Tr.get("emote." + list.get(page * SLOTS + hover)) : list.isEmpty() ? Tr.get("emote.none") : "Emotes";
		g.text(Fonts.bold(), mid, cx - Fonts.bold().width(mid) / 2, cy - (pages() > 1 ? 7 : 4), Theme.TEXT, false);
		if (pages() > 1) {
			String pg = (page + 1) + " / " + pages();
			g.text(font, pg, cx - font.width(pg) / 2, cy + 5, Theme.TEXT_DIM, false);
		}
		String hint = Tr.get("emote.hint");
		g.text(font, hint, cx - font.width(hint) / 2, (int) (cy + R + 18), Theme.withAlpha(0xFFFFFFFF, 0.75F), true);
	}

	private void choose() {
		if (hover >= 0 && minecraft != null) Emotes.play(minecraft, list.get(page * SLOTS + hover));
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
