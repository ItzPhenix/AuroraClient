package net.aurora.boost.gui;

import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class AuroraBaseScreen extends net.aurora.boost.compat.CompatScreen {
	protected AuroraBaseScreen(Component title) {
		super(Minecraft.getInstance(), Fonts.ui(), title);
	}

	protected float ui = 1F;
	protected int vw;
	protected int vh;

	protected void fitUi(int panelW, int panelH) {
		float want = Math.min(1F, Math.min(width * 0.72F / panelW, height * 0.72F / panelH));
		double gs = Minecraft.getInstance().getWindow().getGuiScale();
		double k = Math.max(1, Math.floor(gs * want + 1e-6));
		ui = (float) Math.min(1.0, k / gs);
		vw = Math.round(width / ui);
		vh = Math.round(height / ui);
	}

	protected net.minecraft.client.input.MouseButtonEvent unscale(net.minecraft.client.input.MouseButtonEvent e) {
		if (ui == 1F) return e;
		return new net.minecraft.client.input.MouseButtonEvent(e.x() / ui, e.y() / ui, e.buttonInfo());
	}

	protected void withUi(GuiGraphicsExtractor g, Runnable draw) {
		if (ui == 1F) {
			draw.run();
			return;
		}
		g.pose().pushMatrix();
		g.pose().scale(ui, ui);
		Fonts.menuScale = ui;
		try {
			draw.run();
		} finally {
			Fonts.menuScale = 1F;
			g.pose().popMatrix();
		}
	}

	protected boolean glassBackground() {
		return true;
	}

	@Override
	protected void extractBlurredBackground(GuiGraphicsExtractor g) {
		if (!Theme.clean) super.extractBlurredBackground(g);
		else if (glassBackground() && !Theme.mono && !net.aurora.boost.util.LiquidGlass.capture(g)) Glass.blur(g);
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
