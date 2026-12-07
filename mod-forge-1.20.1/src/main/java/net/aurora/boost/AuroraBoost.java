package net.aurora.boost;

import com.mojang.blaze3d.platform.InputConstants;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.CpsCounter;
import net.aurora.boost.feature.Crosshair;
import net.aurora.boost.feature.Zoom;
import net.aurora.boost.gui.AuroraScreen;
import net.aurora.boost.hud.HudManager;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(AuroraBoost.MOD_ID)
public final class AuroraBoost {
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

	public AuroraBoost() {
		if (!net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) return;
		AuroraConfig.load();
		var modBus = FMLJavaModLoadingContext.get().getModEventBus();
		modBus.addListener(AuroraBoost::registerKeys);
		modBus.addListener(AuroraBoost::registerOverlays);
		MinecraftForge.EVENT_BUS.register(new ForgeEvents());
		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			AuroraConfig.saveNow();
			net.aurora.boost.map.Waypoints.saveNow();
			net.aurora.boost.map.MapStore.saveNow();
		}, "aurora-boost-save"));
		LOGGER.info("Aurora Boost {} geladen (Forge 1.20.1)", VERSION);
	}

	private static void registerKeys(RegisterKeyMappingsEvent e) {
		menuKey = new KeyMapping("key.aurora_boost.menu", InputConstants.KEY_RSHIFT, CATEGORY);
		zoomKey = new KeyMapping("key.aurora_boost.zoom", InputConstants.KEY_C, CATEGORY);
		fullbrightKey = new KeyMapping("key.aurora_boost.fullbright", InputConstants.UNKNOWN.getValue(), CATEGORY);
		hudKey = new KeyMapping("key.aurora_boost.hud", InputConstants.UNKNOWN.getValue(), CATEGORY);
		e.register(menuKey);
		e.register(zoomKey);
		e.register(fullbrightKey);
		e.register(hudKey);
	}

	private static void registerOverlays(RegisterGuiOverlaysEvent e) {
		e.registerAboveAll("aurora_hud", (gui, graphics, partialTick, width, height) -> HudManager.render(new GuiGraphicsExtractor(graphics), partialTick));
	}

	public static final class ForgeEvents {
		@SubscribeEvent
		public void tick(TickEvent.ClientTickEvent e) {
			if (e.phase != TickEvent.Phase.END) return;
			Minecraft mc = Minecraft.getInstance();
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
		}

		@SubscribeEvent
		public void fov(ViewportEvent.ComputeFov e) {
			float f = Zoom.factor();
			if (f > 1.0001F) e.setFOV(e.getFOV() / f);
		}

		@SubscribeEvent
		public void overlay(RenderGuiOverlayEvent.Pre e) {
			if (e.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id()) && Crosshair.active()) e.setCanceled(true);
		}

		@SubscribeEvent
		public void mouse(InputEvent.MouseButton.Pre e) {
			if (e.getAction() == 1 && Minecraft.getInstance().screen == null) CpsCounter.click(e.getButton());
		}

		@SubscribeEvent
		public void scroll(InputEvent.MouseScrollingEvent e) {
			if (Zoom.onScroll(e.getScrollDelta())) e.setCanceled(true);
		}

		@SubscribeEvent
		public void screenInit(ScreenEvent.Init.Post e) {
			net.aurora.boost.gui.SocialButtons.install(Minecraft.getInstance(), e.getScreen(), e::addListener);
			if (e.getScreen() instanceof OptionsScreen screen) {
				int bw = 150;
				e.addListener(net.minecraft.client.gui.components.Button.builder(
					net.minecraft.network.chat.Component.literal("\u2726 " + net.aurora.boost.util.Tr.get("sp.open")),
					btn -> Minecraft.getInstance().setScreen(new net.aurora.boost.gui.SettingsProfileScreen(screen))).bounds(screen.width - bw - 6, 6, bw, 20).build());
			}
		}
	}

	@SuppressWarnings("unchecked")
	private static void applyFullbright(Minecraft mc, boolean on) {
		OptionInstance<Double> gamma = mc.options.gamma();
		if (on) {
			if (Double.isNaN(savedGamma)) savedGamma = gamma.get();
			setValue(gamma, Math.max(1.0D, AuroraConfig.get().fullbrightLevel / 100.0D));
		} else if (!Double.isNaN(savedGamma)) {
			setValue(gamma, savedGamma);
			savedGamma = Double.NaN;
		}
	}

	private static java.lang.reflect.Field valueField;

	private static void setValue(OptionInstance<Double> opt, double v) {
		try {
			if (valueField == null) {
				for (var f : OptionInstance.class.getDeclaredFields()) {
					if (f.getType() == Object.class && !java.lang.reflect.Modifier.isFinal(f.getModifiers()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
						f.setAccessible(true);
						valueField = f;
						break;
					}
				}
			}
			if (valueField != null) valueField.set(opt, v);
		} catch (ReflectiveOperationException | RuntimeException ex) {
			LOGGER.warn("Fullbright nicht moeglich: {}", ex.toString());
		}
	}
}
