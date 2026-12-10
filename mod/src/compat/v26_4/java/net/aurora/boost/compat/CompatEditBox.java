package net.aurora.boost.compat;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class CompatEditBox extends EditBox {
	public CompatEditBox(Font font, int x, int y, int w, int h, Component label) {
		super(font, x, y, w, h, label);
	}

	@Override
	public final void extractWidgetRenderState(GuiGraphicsExtractor g) {
		extractWidgetRenderState(g, g.mouseX(), g.mouseY(), g.partialTicks());
	}

	public void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		super.extractWidgetRenderState(g);
	}
}
