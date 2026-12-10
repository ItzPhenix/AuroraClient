package net.aurora.boost.compat;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;

public class CompatPauseScreen extends PauseScreen {
	public CompatPauseScreen(boolean showPauseMenu) {
		super(showPauseMenu);
	}

	@Override
	public final void extractRenderState(GuiGraphicsExtractor g) {
		extractRenderState(g, g.mouseX(), g.mouseY(), g.partialTicks());
	}

	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		super.extractRenderState(g);
	}

	@Override
	public final void extractBackground(GuiGraphicsExtractor g) {
		extractBackground(g, g.mouseX(), g.mouseY(), g.partialTicks());
	}

	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		super.extractBackground(g);
	}

	protected void extractPanorama(GuiGraphicsExtractor g, float a) {
		extractPanorama(g);
	}
}
