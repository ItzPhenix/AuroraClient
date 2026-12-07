package net.aurora.boost.gui;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class UiToggle extends UiWidget {
	private final String label;
	private final BooleanSupplier getter;
	private final Consumer<Boolean> setter;
	private float anim = -1;
	private long lastNanos;

	public UiToggle(String label, BooleanSupplier getter, Consumer<Boolean> setter) {
		this.label = label;
		this.getter = getter;
		this.setter = setter;
	}

	@Override
	public String label() {
		return label;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, int mx, int my, float time) {
		boolean on = getter.getAsBoolean();
		if (anim < 0) anim = on ? 1 : 0;
		boolean hover = hovered(mx, my);
		if (Theme.clean) {
			renderClean(g, font, on, hover);
			return;
		}
		anim += ((on ? 1 : 0) - anim) * 0.35F;
		Draw.rounded(g, x, y, x + w, y + h, hover ? Theme.PANEL_LIGHT : 0xC01A1A28);
		g.text(font, fit(font, label, w - 6 - 22 - 12), x + 6, y + (h - 8) / 2, Theme.TEXT, false);
		int sw = 22, sh = 10;
		int sx = x + w - sw - 6, sy = y + (h - sh) / 2;
		Draw.rounded(g, sx, sy, sx + sw, sy + sh, Theme.lerp(0xFF3A3A50, Theme.VIOLET, anim));
		if (anim > 0.02F) Draw.accentBar(g, sx + 1, sy + 1, (int) (sx + 1 + (sw - 2) * anim), sy + sh - 1, anim);
		int knob = (int) (sx + 1 + (sw - sh) * anim);
		Draw.rounded(g, knob, sy + 1, knob + sh - 2, sy + sh - 1, 0xFFFFFFFF);
	}

	private void renderClean(GuiGraphicsExtractor g, Font font, boolean on, boolean hover) {
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - lastNanos) / 1e9F);
		lastNanos = now;
		anim += ((on ? 1 : 0) - anim) * (1 - (float) Math.exp(-dt * 16));
		hoverGlow(g, hover);
		g.text(font, fit(font, label, w - 46), x + 8, y + (h - 8) / 2, Theme.TEXT, false);
		float sw = 24, sh = 13;
		float sx = x + w - sw - 8, sy = y + (h - sh) / 2F;
		net.aurora.boost.util.Glass.tile(g, sx, sy, sx + sw, sy + sh, sh / 2, Theme.lerp(net.aurora.boost.util.Theme.ink(0x2A), Theme.VIOLET, anim), 0.7F);
		float d = sh - 4, kx = sx + 2 + (sw - 4 - d) * anim;
		net.aurora.boost.util.Glass.shadow(g, kx, sy + 2, kx + d, sy + 2 + d, d / 2, 2.5F, 0x60000000);
		net.aurora.boost.util.Glass.fill(g, kx, sy + 2, kx + d, sy + 2 + d, d / 2, Theme.lerp(0xFFD5DDEA, net.aurora.boost.util.Theme.mono ? 0xFF0A0A0A : 0xFFFFFFFF, anim));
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
