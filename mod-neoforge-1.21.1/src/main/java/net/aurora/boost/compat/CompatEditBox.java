package net.aurora.boost.compat;

import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class CompatEditBox extends EditBox {
	public CompatEditBox(Font font, int x, int y, int w, int h, Component label) {
		super(font, x, y, w, h, label);
	}

	@Override
	public final void renderWidget(GuiGraphics g, int mx, int my, float a) {
		extractWidgetRenderState(new GuiGraphicsExtractor(g), mx, my, a);
	}

	public void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		super.renderWidget(g.g, mx, my, a);
	}
}
