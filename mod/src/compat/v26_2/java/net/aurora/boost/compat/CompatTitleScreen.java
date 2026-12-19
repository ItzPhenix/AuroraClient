package net.aurora.boost.compat;

import java.lang.invoke.MethodHandle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;

public class CompatTitleScreen extends TitleScreen {
	private static final MethodHandle BASE_RENDER = BaseRender.find(TitleScreen.class, GuiGraphicsExtractor.class, int.class, int.class, float.class);

	public CompatTitleScreen() {
		super();
	}

	protected void renderWidgets(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		try {
			BASE_RENDER.invoke((TitleScreen) this, g, mouseX, mouseY, a);
		} catch (Throwable t) {
			throw new IllegalStateException(t);
		}
	}
}
