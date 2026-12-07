package net.aurora.boost.gui;

import java.util.function.Supplier;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.Font;
import net.aurora.boost.gfx.GuiGraphicsExtractor;

public final class UiLabel extends UiWidget {
	private final Supplier<String> text;
	private final int color;
	private final boolean centered;

	public UiLabel(Supplier<String> text, int color, boolean centered) {
		this.text = text;
		this.color = color;
		this.centered = centered;
		this.h = 11;
		this.fullWidth = true;
	}

	public UiLabel(String text) {
		this(() -> text, Theme.TEXT, false);
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, int mx, int my, float time) {
		String s = text.get();
		if (centered) g.centeredText(font, s, x + w / 2, y + 1, color);
		else g.text(font, s, x, y + 1, color, false);
	}
}
