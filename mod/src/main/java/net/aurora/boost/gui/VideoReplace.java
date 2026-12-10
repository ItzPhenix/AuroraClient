package net.aurora.boost.gui;

import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;

public final class VideoReplace {
	private VideoReplace() {
	}

	public static Screen replace(Screen current, Screen screen) {
		if (!net.aurora.boost.gui.ModConfigs.bypass) screen = AuroraMenus.replace(screen);
		if (net.aurora.boost.gui.ModConfigs.bypass) {
			net.aurora.boost.gui.ModConfigs.inForeignFlow = true;
			return screen;
		}
		if (net.aurora.boost.gui.ModConfigs.inForeignFlow) {
			if (screen == null || screen instanceof AuroraScreen || screen instanceof net.minecraft.client.gui.screens.TitleScreen
				|| screen instanceof net.minecraft.client.gui.screens.PauseScreen) {
				net.aurora.boost.gui.ModConfigs.inForeignFlow = false;
			}
			return screen;
		}
		if (screen != null && AuroraConfig.get().replaceVideoSettings
			&& (screen instanceof VideoSettingsScreen || isForeignVideo(screen.getClass().getName()))) {
			Screen parent = current;
			return new VideoScreen(parent);
		}
		return screen;
	}

	private static boolean isForeignVideo(String n) {
		return n.equals("net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen") || n.endsWith(".SodiumOptionsGUI") || n.endsWith(".SodiumVideoOptionsScreen");
	}
}
