package net.aurora.boost.compat;

import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.ResourceLocation;

public final class Compat {
	private Compat() {
	}

	public static Screen screen(Minecraft mc) {
		return mc.screen;
	}

	public static void setScreen(Minecraft mc, Screen s) {
		mc.setScreen(s);
	}

	public static void openPath(Path p) {
		net.minecraft.Util.getPlatform().openFile(p.toFile());
	}

	public static int intMax(OptionInstance<Integer> opt, int fallback) {
		var o = Minecraft.getInstance().options;
		return opt == o.renderDistance() || opt == o.simulationDistance() ? 32 : fallback;
	}

	public static int intMin(OptionInstance<Integer> opt, int fallback) {
		var o = Minecraft.getInstance().options;
		return opt == o.renderDistance() ? 2 : opt == o.simulationDistance() ? 5 : fallback;
	}

	public static net.minecraft.client.renderer.texture.TextureAtlasSprite mobEffectSprite(net.minecraft.world.effect.MobEffect effect) {
		return Minecraft.getInstance().getMobEffectTextures().get(effect);
	}

	public static boolean publish(IntegratedServer srv, int port) {
		return srv.publishServer(srv.getDefaultGameType(), false, port);
	}

	public static void unpublish(IntegratedServer srv) {
	}
}
