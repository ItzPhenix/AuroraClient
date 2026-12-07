package net.aurora.boost.gui;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.Font;
import net.aurora.boost.gfx.GuiGraphicsExtractor;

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
	public void render(GuiGraphicsExtractor g, Font font, int mx, int my, float time) {
		boolean hover = hovered(mx, my) || dragging;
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

	@Override
	public String debugValue() {
		return String.valueOf(getter.getAsInt());
	}

	private void update(double mx) {
		int tx0 = x + 6, tx1 = x + w - 6;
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
