package net.aurora.boost.gui;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class UiButton extends UiWidget {
	private final Supplier<String> label;
	private final Runnable action;
	private final BooleanSupplier accent;
	private BooleanSupplier enabled = () -> true;

	public UiButton enabledWhen(BooleanSupplier e) {
		this.enabled = e;
		return this;
	}

	public UiButton(Supplier<String> label, BooleanSupplier accent, Runnable action) {
		this.label = label;
		this.action = action;
		this.accent = accent;
	}

	public UiButton(Supplier<String> label, boolean accent, Runnable action) {
		this(label, () -> accent, action);
	}

	public UiButton(String label, boolean accent, Runnable action) {
		this(() -> label, accent, action);
	}

	@Override
	public String label() {
		return label.get();
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, int mx, int my, float time) {
		boolean accent = this.accent.getAsBoolean();
		boolean on = enabled.getAsBoolean();
		boolean hover = on && hovered(mx, my);
		if (Theme.clean) {
			Ui.drawButton(g, accent ? Fonts.bold() : font, label.get(), x, y, w, h, hover, accent, on);
			return;
		}
		if (!on) {
			Draw.rounded(g, x, y, x + w, y + h, 0xFF1A1A26);
			g.centeredText(font, label.get(), x + w / 2, y + (h - 8) / 2, 0xFF6A6A7C);
			return;
		}
		if (accent) {
			Draw.rounded(g, x, y, x + w, y + h, Theme.VIOLET);
			Draw.accentBar(g, x + 1, y + 1, x + w - 1, y + h - 1, hover ? 1F : 0.8F);
		} else {
			Draw.rounded(g, x, y, x + w, y + h, hover ? 0xFF2E2E44 : 0xFF222234);
			if (hover) Draw.border(g, x, y, x + w, y + h, Theme.withAlpha(Theme.CYAN, 0.6F));
		}
		g.centeredText(font, label.get(), x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
	}

	@Override
	public String debugValue() {
		return String.valueOf(accent.getAsBoolean());
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button != LEFT || !hovered(mx, my) || !enabled.getAsBoolean()) return false;
		action.run();
		return true;
	}
}
