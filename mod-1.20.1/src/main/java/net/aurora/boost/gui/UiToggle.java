package net.aurora.boost.gui;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.Font;
import net.aurora.boost.gfx.GuiGraphicsExtractor;

public final class UiToggle extends UiWidget {
	private final String label;
	private final BooleanSupplier getter;
	private final Consumer<Boolean> setter;
	private float anim = -1;

	public UiToggle(String label, BooleanSupplier getter, Consumer<Boolean> setter) {
		this.label = label;
		this.getter = getter;
		this.setter = setter;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, int mx, int my, float time) {
		boolean on = getter.getAsBoolean();
		if (anim < 0) anim = on ? 1 : 0;
		anim += ((on ? 1 : 0) - anim) * 0.35F;
		boolean hover = hovered(mx, my);
		Draw.rounded(g, x, y, x + w, y + h, hover ? Theme.PANEL_LIGHT : 0xC01A1A28);
		g.text(font, fit(font, label, w - 6 - 22 - 12), x + 6, y + (h - 8) / 2, Theme.TEXT, false);
		int sw = 22, sh = 10;
		int sx = x + w - sw - 6, sy = y + (h - sh) / 2;
		Draw.rounded(g, sx, sy, sx + sw, sy + sh, Theme.lerp(0xFF3A3A50, Theme.VIOLET, anim));
		if (anim > 0.02F) Draw.accentBar(g, sx + 1, sy + 1, (int) (sx + 1 + (sw - 2) * anim), sy + sh - 1, anim);
		int knob = (int) (sx + 1 + (sw - sh) * anim);
		Draw.rounded(g, knob, sy + 1, knob + sh - 2, sy + sh - 1, 0xFFFFFFFF);
	}

	@Override
	public String debugValue() {
		return String.valueOf(getter.getAsBoolean());
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button != LEFT || !hovered(mx, my)) return false;
		setter.accept(!getter.getAsBoolean());
		return true;
	}
}
