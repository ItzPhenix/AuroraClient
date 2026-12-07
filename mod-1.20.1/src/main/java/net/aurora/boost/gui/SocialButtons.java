package net.aurora.boost.gui;

import java.util.function.Consumer;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.social.Social;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

public final class SocialButtons {
	private SocialButtons() {
	}

	public static void install(Minecraft mc, Screen screen, Consumer<AbstractWidget> add) {
		if (!AuroraConfig.get().socialEnabled) return;
		if (!(screen instanceof TitleScreen) && !(screen instanceof PauseScreen)) return;
		int w = 150;
		int x = 6;
		int y = 6;
		add.accept(Button.builder(Component.literal("✦ " + Tr.get("friends.menu")), b -> mc.setScreen(new FriendsScreen(screen))).bounds(x, y, w, 20).build());
		if (screen instanceof PauseScreen && mc.getSingleplayerServer() != null) {
			Button host = Button.builder(Component.empty(), b -> {
				if (Social.hosting()) {
					Social.stopHosting(mc);
				} else {
					String err = Social.startHosting(mc);
					if (err != null && mc.player != null) mc.player.sendSystemMessage(Component.literal("§b[Aurora] §c" + err));
				}
				b.setMessage(label());
			}).bounds(x, y + 24, w, 20).build();
			host.setMessage(label());
			add.accept(host);
		}
	}

	private static Component label() {
		return Component.literal(Social.hosting() ? Tr.get("host.stop") : Tr.get("host.start"));
	}
}
