package net.aurora.boost.compat;

import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public abstract class CompatButton extends Button {
	protected CompatButton(int x, int y, int w, int h, Component label, OnPress action) {
		super(x, y, w, h, label, action, DEFAULT_NARRATION);
	}

	@Override
	public final void renderWidget(GuiGraphics g, int mx, int my, float a) {
		extractContents(new GuiGraphicsExtractor(g), mx, my, a);
	}

	protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float a) {
		super.renderWidget(g.g, mx, my, a);
	}

	protected void extractDefaultSprite(GuiGraphicsExtractor g) {
		g.g.blitSprite(SPRITES.get(this.active, this.isHoveredOrFocused()), getX(), getY(), getWidth(), getHeight());
	}
}
