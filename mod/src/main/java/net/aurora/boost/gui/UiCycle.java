package net.aurora.boost.gui;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class UiCycle<T> extends UiWidget {
	private final String label;
	private final List<T> values;
	private final Supplier<T> getter;
	private final Consumer<T> setter;
	private final Function<T, String> format;

	public UiCycle(String label, List<T> values, Supplier<T> getter, Consumer<T> setter, Function<T, String> format) {
		this.label = label;
		this.values = values;
		this.getter = getter;
		this.setter = setter;
		this.format = format;
	}

	@Override
	public String label() {
		return label;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, int mx, int my, float time) {
		boolean hover = hovered(mx, my);
		if (Theme.clean) {
			renderClean(g, font, hover);
			return;
		}
		Draw.rounded(g, x, y, x + w, y + h, hover ? Theme.PANEL_LIGHT : 0xC01A1A28);
		String v = "‹ " + format.apply(getter.get()) + " ›";
		g.text(font, fit(font, label, w - 18 - font.width(v)), x + 6, y + (h - 8) / 2, Theme.TEXT, false);
		g.text(font, v, x + w - 6 - font.width(v), y + (h - 8) / 2, Theme.CYAN, false);
	}

	private void renderClean(GuiGraphicsExtractor g, Font font, boolean hover) {
		hoverGlow(g, hover);
		String v = fitValue(font, format.apply(getter.get()), w / 2 - 30);
		int pw = Math.max(70, font.width(v) + 30);
		int px = x + w - 7 - pw, py = y + (h - 16) / 2;
		net.aurora.boost.util.Glass.tile(g, px, py, px + pw, py + 16, 8, hover ? net.aurora.boost.util.Theme.ink(0x2C) : net.aurora.boost.util.Theme.ink(0x1A), 0.6F);
		g.text(font, v, px + (pw - font.width(v)) / 2, py + 4, Theme.CYAN, false);
		Fonts.icon(g, Fonts.Icon.LEFT.text, px + 8, py + 8, Theme.TEXT_DIM);
		Fonts.icon(g, Fonts.Icon.RIGHT.text, px + pw - 8, py + 8, Theme.TEXT_DIM);
		g.text(font, fit(font, label, w - pw - 22), x + 8, y + (h - 8) / 2, Theme.TEXT, false);
	}

	private static String fitValue(Font font, String s, int max) {
		if (font.width(s) <= max) return s;
		int end = s.length();
		while (end > 0 && font.width(s.substring(0, end) + "…") > max) end--;
		return s.substring(0, end) + "…";
	}

	@Override
	public String debugValue() {
		return String.valueOf(getter.get());
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (!hovered(mx, my) || (button != LEFT && button != RIGHT)) return false;
		int i = values.indexOf(getter.get());
		int n = values.size();
		setter.accept(values.get(((i < 0 ? 0 : i) + (button == LEFT ? 1 : n - 1)) % n));
		return true;
	}
}
