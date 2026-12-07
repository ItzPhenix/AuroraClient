package net.aurora.boost;

import com.mojang.blaze3d.platform.InputConstants;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.gui.AuroraScreen;
import net.aurora.boost.hud.HudManager;
import net.aurora.boost.mixin.OptionInstanceAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AuroraBoost implements ClientModInitializer {
	public static final String MOD_ID = "aurora_boost";
	public static final Logger LOGGER = LoggerFactory.getLogger("AuroraBoost");
	public static final String VERSION = Platform.version();
	private static final String CATEGORY = "key.categories.aurora_boost";

	public static KeyMapping menuKey;
	public static KeyMapping zoomKey;
	public static KeyMapping fullbrightKey;
	public static KeyMapping hudKey;
	private static double savedGamma = Double.NaN;

	public static boolean launchedByAurora() {
		return System.getProperty("aurora.launcher") != null;
	}

	@Override
	public void onInitializeClient() {
		AuroraConfig.load();
		menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.aurora_boost.menu", InputConstants.Type.KEYSYM, InputConstants.KEY_RSHIFT, CATEGORY));
		zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.aurora_boost.zoom", InputConstants.Type.KEYSYM, InputConstants.KEY_C, CATEGORY));
		fullbrightKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.aurora_boost.fullbright", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), CATEGORY));
		hudKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.aurora_boost.hud", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), CATEGORY));
		HudRenderCallback.EVENT.register((graphics, tickDelta) -> HudManager.render(new GuiGraphicsExtractor(graphics), tickDelta));
		ClientTickEvents.END_CLIENT_TICK.register(AuroraBoost::tick);
		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			net.aurora.boost.gui.SocialButtons.install(mc, screen, net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen)::add);
			if (screen instanceof net.minecraft.client.gui.screens.OptionsScreen) {
				int bw = 150;
				net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(net.minecraft.client.gui.components.Button.builder(
					net.minecraft.network.chat.Component.literal("✦ " + net.aurora.boost.util.Tr.get("sp.open")),
					btn -> mc.setScreen(new net.aurora.boost.gui.SettingsProfileScreen(screen))).bounds(w - bw - 6, 6, bw, 20).build());
			}
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
			AuroraConfig.saveNow();
			net.aurora.boost.map.Waypoints.saveNow();
			net.aurora.boost.map.MapStore.saveNow();
		});
		LOGGER.info("Aurora Boost {} geladen (1.20.1)", VERSION);
	}

	private static void tick(Minecraft mc) {
		while (menuKey.consumeClick()) {
			if (mc.screen == null) mc.setScreen(new AuroraScreen(null));
		}
		while (fullbrightKey.consumeClick()) {
			AuroraConfig.get().fullbright = !AuroraConfig.get().fullbright;
			AuroraConfig.markDirty();
		}
		while (hudKey.consumeClick()) {
			AuroraConfig.get().hudEnabled = !AuroraConfig.get().hudEnabled;
			AuroraConfig.markDirty();
		}
		applyFullbright(mc, AuroraConfig.get().fullbright);
		net.aurora.boost.feature.HitStats.tick(mc);
		AuroraConfig.tick();
		net.aurora.boost.map.Waypoints.tick();
		net.aurora.boost.map.MapStore.tick(mc);
		net.aurora.boost.social.Social.tick(mc);
		net.aurora.boost.feature.Cosmetics.tick();
	}

	@SuppressWarnings("unchecked")
	private static void applyFullbright(Minecraft mc, boolean on) {
		var gamma = mc.options.gamma();
		if (on) {
			if (Double.isNaN(savedGamma)) savedGamma = gamma.get();
			((OptionInstanceAccessor<Double>) (Object) gamma).aurora$setValue(Math.max(1.0D, AuroraConfig.get().fullbrightLevel / 100.0D));
		} else if (!Double.isNaN(savedGamma)) {
			((OptionInstanceAccessor<Double>) (Object) gamma).aurora$setValue(savedGamma);
			savedGamma = Double.NaN;
		}
	}
}
