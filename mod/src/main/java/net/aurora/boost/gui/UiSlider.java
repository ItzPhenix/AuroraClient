package net.aurora.boost.gui;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class UiSlider extends UiWidget {
	private final String label;
	private final int min;
	private final int max;
	private final int step;
	private final IntSupplier getter;
	private final IntConsumer setter;
	private final IntFunction<String> format;
	private boolean dragging;

	public UiSlider(String label, int min, int max, int step, IntSupplier getter, IntConsumer setter, IntFunction<String> format) {
		this.label = label;
		this.min = min;
		this.max = max;
		this.step = Math.max(1, step);
		this.getter = getter;
		this.setter = setter;
		this.format = format;
		this.h = 24;
	}

	@Override
	public String label() {
		return label;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, int mx, int my, float time) {
		boolean hover = hovered(mx, my) || dragging;
		if (Theme.clean) {
			renderClean(g, font, hover);
			return;
		}
		Draw.rounded(g, x, y, x + w, y + h, hover ? Theme.PANEL_LIGHT : 0xC01A1A28);
		int value = getter.getAsInt();
		String v = format.apply(value);
		g.text(font, fit(font, label, w - 18 - font.width(v)), x + 6, y + 3, Theme.TEXT, false);
		g.text(font, v, x + w - 6 - font.width(v), y + 3, Theme.CYAN, false);
		int tx0 = x + 6, tx1 = x + w - 6, ty = y + h - 7;
		g.fill(tx0, ty, tx1, ty + 2, 0xFF34344A);
		float t = (Math.max(min, Math.min(max, value)) - min) / (float) Math.max(1, max - min);
		int kx = tx0 + Math.round((tx1 - tx0) * t);
		Draw.accentBar(g, tx0, ty, kx, ty + 2, 1F);
		Draw.rounded(g, kx - 3, ty - 3, kx + 3, ty + 5, hover ? 0xFFFFFFFF : 0xFFDADAE8);
	}

	private void renderClean(GuiGraphicsExtractor g, Font font, boolean hover) {
		hoverGlow(g, hover);
		int value = getter.getAsInt();
		String v = format.apply(value);
		g.text(font, fit(font, label, w - 22 - font.width(v)), x + 8, y + 4, Theme.TEXT, false);
		g.text(font, v, x + w - 8 - font.width(v), y + 4, Theme.CYAN, false);
		int tx0 = x + 8, tx1 = x + w - 8;
		float ty = y + h - 8;
		float t = (Math.max(min, Math.min(max, value)) - min) / (float) Math.max(1, max - min);
		float d = hover ? 9 : 8, kx = tx0 + d / 2 + (tx1 - tx0 - d) * t;
		net.aurora.boost.util.Glass.fill(g, tx0, ty, tx1, ty + 3, 1.5F, net.aurora.boost.util.Theme.ink(0x30));
		net.aurora.boost.util.Glass.fill(g, tx0, ty, kx, ty + 3, 1.5F, Theme.VIOLET);
		float ky = ty + 1.5F - d / 2;
		net.aurora.boost.util.Glass.shadow(g, kx - d / 2, ky, kx + d / 2, ky + d, d / 2, 2.5F, 0x70000000);
		net.aurora.boost.util.Glass.fill(g, kx - d / 2, ky, kx + d / 2, ky + d, d / 2, 0xFFFFFFFF);
	}

	@Override
	public String debugValue() {
		return String.valueOf(getter.getAsInt());
	}

	private void update(double mx) {
		int pad = Theme.clean ? 12 : 6;
		int tx0 = x + pad, tx1 = x + w - pad;
		float t = (float) ((mx - tx0) / Math.max(1, tx1 - tx0));
		t = Math.max(0, Math.min(1, t));
		int v = min + Math.round(t * (max - min) / step) * step;
		v = Math.max(min, Math.min(max, v));
		if (v != getter.getAsInt()) setter.accept(v);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button != LEFT || !hovered(mx, my)) return false;
		dragging = true;
		update(mx);
		return true;
	}

	@Override
	public void mouseDragged(double mx, double my) {
		if (dragging) update(mx);
	}

	@Override
	public void mouseReleased() {
		dragging = false;
	}
}
