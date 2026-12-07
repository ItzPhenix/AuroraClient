package net.aurora.boost.gui;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.Font;
import net.aurora.boost.gfx.GuiGraphicsExtractor;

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
	public void render(GuiGraphicsExtractor g, Font font, int mx, int my, float time) {
		boolean hover = hovered(mx, my);
		Draw.rounded(g, x, y, x + w, y + h, hover ? Theme.PANEL_LIGHT : 0xC01A1A28);
		String v = "‹ " + format.apply(getter.get()) + " ›";
		g.text(font, fit(font, label, w - 18 - font.width(v)), x + 6, y + (h - 8) / 2, Theme.TEXT, false);
		g.text(font, v, x + w - 6 - font.width(v), y + (h - 8) / 2, Theme.CYAN, false);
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
