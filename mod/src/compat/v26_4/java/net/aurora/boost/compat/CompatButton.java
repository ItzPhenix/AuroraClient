package net.aurora.boost.compat;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public abstract class CompatButton extends Button {
	protected CompatButton(int x, int y, int w, int h, Component label, OnPress action) {
		super(x, y, w, h, label, action, DEFAULT_NARRATION);
	}

	@Override
	protected final void extractContents(GuiGraphicsExtractor g) {
		extractContents(g, g.mouseX(), g.mouseY(), g.partialTicks());
	}

	protected abstract void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float a);

	public boolean isHoveredOrFocused() {
		return isHovered() || isFocused();
	}
}
