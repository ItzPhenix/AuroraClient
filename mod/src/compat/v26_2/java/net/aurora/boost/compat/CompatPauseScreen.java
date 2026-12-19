package net.aurora.boost.compat;

import java.lang.invoke.MethodHandle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;

public class CompatPauseScreen extends PauseScreen {
	private static final MethodHandle BASE_RENDER = BaseRender.find(PauseScreen.class, GuiGraphicsExtractor.class, int.class, int.class, float.class);

	public CompatPauseScreen(boolean showPauseMenu) {
		super(showPauseMenu);
	}

	protected void renderWidgets(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		try {
			BASE_RENDER.invoke((PauseScreen) this, g, mouseX, mouseY, a);
		} catch (Throwable t) {
			throw new IllegalStateException(t);
		}
	}
}
