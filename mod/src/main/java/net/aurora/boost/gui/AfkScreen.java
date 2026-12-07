package net.aurora.boost.gui;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.AfkMode;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class AfkScreen extends AuroraBaseScreen {
	public AfkScreen() {
		super(Component.literal("AFK"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		g.fill(0, 0, width, height, 0xFF000000);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		extractBackground(g, mx, my, a);
		long s = Math.max(0, (System.currentTimeMillis() - AfkMode.since()) / 1000);
		String time = String.format("%02d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60);
		g.centeredText(font, "AFK", width / 2, height / 2 - 26, Theme.CYAN);
		g.centeredText(font, time, width / 2, height / 2 - 10, 0xFFFFFFFF);
		g.centeredText(font, Tr.get("afk.hint"), width / 2, height / 2 + 8, 0xFF6F7390);
		g.centeredText(font, Tr.get("afk.info", AuroraConfig.get().afkFps), width / 2, height / 2 + 22, 0xFF3F4258);
	}

	private void wake() {
		AfkMode.leave(minecraft);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		wake();
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		wake();
		return true;
	}
}
