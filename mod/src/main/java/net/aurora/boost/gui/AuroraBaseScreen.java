package net.aurora.boost.gui;

import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class AuroraBaseScreen extends Screen {
	protected AuroraBaseScreen(Component title) {
		super(Minecraft.getInstance(), Fonts.ui(), title);
	}

	protected boolean glassBackground() {
		return true;
	}

	@Override
	protected void extractBlurredBackground(GuiGraphicsExtractor g) {
		if (!Theme.clean) super.extractBlurredBackground(g);
		else if (glassBackground() && !Theme.mono) Glass.blur(g);
	}

	@Override
	protected void extractMenuBackground(GuiGraphicsExtractor g) {
		if (!Theme.clean) super.extractMenuBackground(g);
		else if (glassBackground()) {
			if (Theme.mono) g.fillGradient(0, 0, width, height, 0xB0000000, 0xD0000000);
			else if (Theme.frost) g.fillGradient(0, 0, width, height, 0x50E6ECF5, 0x80DCE4EF);
			else g.fillGradient(0, 0, width, height, 0x38050B18, 0x66050B18);
		}
	}
}
