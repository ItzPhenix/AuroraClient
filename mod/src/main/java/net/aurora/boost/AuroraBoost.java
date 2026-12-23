package net.aurora.boost;

import com.mojang.blaze3d.platform.InputConstants;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.AutoBoost;
import net.aurora.boost.feature.Comfort;
import net.aurora.boost.gui.AuroraScreen;
import net.aurora.boost.hud.HudManager;
import net.aurora.boost.util.Theme;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AuroraBoost implements ClientModInitializer {
	public static final String MOD_ID = "aurora_boost";
	public static final Logger LOGGER = LoggerFactory.getLogger("AuroraBoost");
	public static final String VERSION = FabricLoader.getInstance().getModContainer(MOD_ID)
		.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");

	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
	public static KeyMapping menuKey;
	public static KeyMapping spawnOverlayKey;
	public static KeyMapping zoomKey;
	public static KeyMapping fullbrightKey;
	public static KeyMapping hudKey;
	public static KeyMapping friendsKey;
	public static KeyMapping waypointsKey;
	public static KeyMapping waypointAddKey;
	public static KeyMapping blockMarkKey;
	public static KeyMapping afkKey;
	public static KeyMapping freecamKey;
	public static KeyMapping emoteKey;
	public static KeyMapping voiceMuteKey;
	public static KeyMapping voiceDeafKey;
	public static KeyMapping mapZoomInKey;
	public static KeyMapping mapZoomOutKey;
	public static KeyMapping mapBigKey;
	public static KeyMapping notesKey;
	public static KeyMapping toolsKey;
	public static KeyMapping stopwatchKey;
	public static KeyMapping plusKey;
	public static KeyMapping discordKey;

	public static boolean isTestRun() {
		for (Object k : System.getProperties().keySet()) if (String.valueOf(k).startsWith("aurora.boost.")) return true;
		return false;
	}

	public static boolean launchedByAurora() {
		return System.getProperty("aurora.launcher") != null;
	}

	@Override
	public void onInitializeClient() {
		AuroraConfig.load();
		net.aurora.boost.gui.AuroraMenus.register();
		net.aurora.boost.gui.TitleBackdrop.preload();
		net.aurora.boost.feature.HotLoad.cleanup();

		menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.menu", InputConstants.KEY_RSHIFT, CATEGORY));
		zoomKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.zoom", InputConstants.KEY_C, CATEGORY));
		fullbrightKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.fullbright", InputConstants.UNKNOWN.getValue(), CATEGORY));
		hudKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.hud", InputConstants.UNKNOWN.getValue(), CATEGORY));

		friendsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.friends", InputConstants.KEY_O, CATEGORY));

		waypointsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.waypoints", InputConstants.KEY_M, CATEGORY));
		waypointAddKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.waypoint_add", InputConstants.KEY_B, CATEGORY));
		blockMarkKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.block_mark", InputConstants.KEY_V, CATEGORY));
		afkKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.afk", InputConstants.KEY_END, CATEGORY));
		freecamKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.freecam", InputConstants.KEY_F4, CATEGORY));
		spawnOverlayKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.spawn_overlay", InputConstants.KEY_F7, CATEGORY));
		emoteKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.emote", InputConstants.KEY_H, CATEGORY));
		voiceMuteKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.voice_mute", InputConstants.KEY_COMMA, CATEGORY));
		voiceDeafKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.voice_deaf", InputConstants.KEY_PERIOD, CATEGORY));
		mapZoomInKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.map_zoom_in", InputConstants.KEY_PAGEUP, CATEGORY));
		mapZoomOutKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.map_zoom_out", InputConstants.KEY_PAGEDOWN, CATEGORY));
		mapBigKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.map_big", InputConstants.KEY_Z, CATEGORY));

		notesKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.notes", InputConstants.KEY_N, CATEGORY));
		toolsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.tools", InputConstants.UNKNOWN.getValue(), CATEGORY));
		stopwatchKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.stopwatch", InputConstants.UNKNOWN.getValue(), CATEGORY));
		discordKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.discord", InputConstants.KEY_J, CATEGORY));
		plusKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.aurora_boost.plus", InputConstants.UNKNOWN.getValue(), CATEGORY));
		net.aurora.boost.feature.CommandKeys.register(KeyMappingHelper::registerKeyMapping, CATEGORY);

		net.aurora.boost.feature.ServerRules.init();
		net.aurora.boost.feature.ChatAlerts.init();
		net.aurora.boost.feature.Tooltips.init();
		net.aurora.boost.feature.HudTweaks.init();
		net.aurora.boost.feature.SecureChat.init();
		ClientTickEvents.END_CLIENT_TICK.register(net.aurora.boost.feature.SecureChat::tick);
		net.aurora.boost.compat.Compat.hud(Identifier.fromNamespaceAndPath(MOD_ID, "hud"), HudManager::render);
		net.aurora.boost.compat.Compat.hud(Identifier.fromNamespaceAndPath(MOD_ID, "world_loading"), (g, d) -> net.aurora.boost.gui.WorldLoadingFx.hud(g));
		ClientTickEvents.END_CLIENT_TICK.register(AuroraBoost::tick);
		ClientTickEvents.END_CLIENT_TICK.register(net.aurora.boost.feature.AutoRelog::tick);
		ClientTickEvents.END_CLIENT_TICK.register(net.aurora.boost.feature.HitStats::tick);
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> net.aurora.boost.feature.AutoRelog.joined());
		ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
			mc.updateTitle();
			separateEmoteKey(mc);
			net.aurora.boost.feature.AfkMode.recover(mc);
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
			AuroraConfig.saveNow();
			net.aurora.boost.map.Waypoints.saveNow();
			net.aurora.boost.map.MapStore.flush();
		});
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			net.aurora.boost.gui.ChatTabBar.install(mc, screen);
			net.aurora.boost.feature.ScrollTooltip.install(screen);
			if (screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen) {
				net.aurora.boost.compat.Compat.afterExtract(screen, (s, g, mx, my, delta) -> net.aurora.boost.feature.AutoRelog.render(g, mc, s));
			}
			if (screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> cs) {
				net.aurora.boost.compat.Compat.afterExtract(screen, (s, g, mx, my, delta) -> net.aurora.boost.feature.ShulkerPreview.render(g, mc, cs, mx, my));
			}
			if (screen instanceof TitleScreen || screen instanceof PauseScreen) {
				ScreenKeyboardEvents.afterKeyPress(screen).register((s, event) -> {
					if (menuKey.matches(event) && net.aurora.boost.compat.Compat.screen(mc) == s) net.aurora.boost.compat.Compat.setScreen(mc, new AuroraScreen(s));
					else if (friendsKey.matches(event) && net.aurora.boost.compat.Compat.screen(mc) == s) net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.FriendsScreen(s));
				});
			}
			if (screen instanceof net.minecraft.client.gui.screens.options.OptionsScreen) {
				var buttons = net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(screen);
				int bw = 150;
				buttons.add(net.minecraft.client.gui.components.Button.builder(net.minecraft.network.chat.Component.literal("✦ " + net.aurora.boost.util.Tr.get("sp.open")), btn -> net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.SettingsProfileScreen(screen)))
					.bounds(w - bw - 6, 6, bw, 20).build());
			}
			if (screen instanceof PauseScreen) {
				var buttons = net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(screen);
				int bottom = 0;
				for (var b : buttons) if (b.getY() + b.getHeight() > bottom) bottom = b.getY() + b.getHeight();
				if (bottom > 0 && bottom + 26 < h) {
					buttons.add(net.minecraft.client.gui.components.Button.builder(net.minecraft.network.chat.Component.literal("✦ " + net.aurora.boost.util.Tr.get("pause.aurora")), btn -> net.aurora.boost.compat.Compat.setScreen(mc, new AuroraScreen(screen)))
						.bounds(w / 2 - 102, bottom + 6, 204, 20).build());
				}
			}
			if (screen instanceof TitleScreen && !AuroraConfig.get().setupDone && !isTestRun()) {
				mc.execute(() -> {
					if (net.aurora.boost.compat.Compat.screen(mc) == screen) net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.SetupGuideScreen(screen));
				});
			}
			if (screen instanceof TitleScreen) {
				net.aurora.boost.gui.FriendsPanel.install(mc, screen);
				net.aurora.boost.compat.Compat.afterExtract(screen, (s, g, mx, my, delta) -> {
					if (!AuroraConfig.get().titleScreenLabel || s instanceof net.aurora.boost.gui.AuroraTitleScreen) return;
					String label = "Aurora Boost v" + VERSION;
					int x = 4;
					int y = 4;
					if (Theme.clean) {
						var f = net.aurora.boost.gui.Fonts.ui();
						net.aurora.boost.util.Glass.tile(g, x, y, x + f.width(label) + 14, y + 16, 8, 0x900B1424, 0.8F);
						g.text(f, label, x + 7, y + 4, Theme.TEXT, false);
						return;
					}
					g.fill(x, y + 10, x + net.aurora.boost.gui.Fonts.ui().width(label), y + 11, Theme.withAlpha(Theme.CYAN, 0.6F));
					g.text(net.aurora.boost.gui.Fonts.ui(), label, x, y, Theme.lerp(Theme.VIOLET, 0xFFFFFFFF, 0.55F), true);
				});
			}
		});

		if (Boolean.getBoolean("aurora.boost.selftest")) SelfTest.install();
		if (Boolean.getBoolean("aurora.boost.clicktest")) ClickTest.install();
		if (Boolean.getBoolean("aurora.boost.socialtest")) SocialTest.install();
		if (System.getProperty("aurora.boost.mptest") != null) MpTest.install();
		if (Boolean.getBoolean("aurora.boost.menutest")) MenuTest.install();
		if (System.getProperty("aurora.boost.styletest") != null) StyleTest.install();
		if (System.getProperty("aurora.boost.openworld") != null) WorldTest.install();
		LOGGER.info("Aurora Boost {} geladen{}", VERSION, launchedByAurora() ? " (Aurora Client)" : "");
	}

	private static void separateEmoteKey(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		if (c.emoteKeyMoved) return;
		c.emoteKeyMoved = true;
		AuroraConfig.markDirty();
		if (!emoteKey.saveString().equals("key.keyboard.b") || !waypointAddKey.saveString().equals("key.keyboard.b")) return;
		emoteKey.setKey(emoteKey.getDefaultKey());
		KeyMapping.resetMapping();
		mc.options.save();
	}

	private static void tick(Minecraft mc) {
		while (menuKey.consumeClick()) {
			if (net.aurora.boost.compat.Compat.screen(mc) == null) net.aurora.boost.compat.Compat.setScreen(mc, new AuroraScreen(null));
		}
		while (friendsKey.consumeClick()) {
			if (net.aurora.boost.compat.Compat.screen(mc) == null) net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.FriendsScreen(null));
		}
		while (waypointsKey.consumeClick()) {
			if (net.aurora.boost.compat.Compat.screen(mc) == null && mc.player != null && !net.aurora.boost.feature.ServerRules.deny(mc, "worldmap")) net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.map.WorldMapScreen(null));
		}
		while (waypointAddKey.consumeClick()) {
			if (net.aurora.boost.compat.Compat.screen(mc) == null && mc.player != null) {
				var p = mc.player.blockPosition();
				net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.map.WaypointEditScreen(null, null, p.getX(), p.getY(), p.getZ()));
			}
		}
		while (blockMarkKey.consumeClick()) {
			if (net.aurora.boost.compat.Compat.screen(mc) == null && mc.player != null && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult bhr && bhr.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
				var bp = bhr.getBlockPos();
				var w = net.aurora.boost.map.Waypoints.toggleBlock(mc, bp.getX(), bp.getY(), bp.getZ());
				mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§b[Aurora] §f" + net.aurora.boost.util.Tr.get(w != null ? "wp.block_set" : "wp.block_removed") + " " + bp.getX() + " " + bp.getY() + " " + bp.getZ()));
			}
		}
		while (afkKey.consumeClick()) {
			if (net.aurora.boost.compat.Compat.screen(mc) == null) net.aurora.boost.feature.AfkMode.enter(mc);
		}
		while (freecamKey.consumeClick()) {
			if (net.aurora.boost.compat.Compat.screen(mc) == null && !net.aurora.boost.feature.ServerRules.deny(mc, "freecam")) net.aurora.boost.feature.Freecam.toggle(mc);
		}
		net.aurora.boost.feature.Freecam.tick(mc);
		while (emoteKey.consumeClick()) {
			if (net.aurora.boost.compat.Compat.screen(mc) == null && mc.player != null) net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.EmoteWheelScreen());
		}
		net.aurora.boost.feature.Emotes.tick(mc);
		while (spawnOverlayKey.consumeClick()) {
			if (net.aurora.boost.compat.Compat.screen(mc) == null && !net.aurora.boost.feature.ServerRules.deny(mc, "spawnoverlay")) net.aurora.boost.map.SpawnOverlay.toggle(mc);
		}
		net.aurora.boost.map.SpawnOverlay.tick(mc);
		net.aurora.boost.feature.Alerts.tick(mc);
		net.aurora.boost.feature.AfkMode.tick(mc);
		while (voiceMuteKey.consumeClick()) net.aurora.boost.social.Social.voiceCmd("mute");
		while (voiceDeafKey.consumeClick()) net.aurora.boost.social.Social.voiceCmd("deaf");
		while (mapZoomInKey.consumeClick()) zoomMap(-1);
		while (mapZoomOutKey.consumeClick()) zoomMap(1);
		while (fullbrightKey.consumeClick()) {
			if (net.aurora.boost.feature.ServerRules.deny(mc, "fullbright")) continue;
			AuroraConfig.get().fullbright = !AuroraConfig.get().fullbright;
			AuroraConfig.markDirty();
		}
		while (hudKey.consumeClick()) {
			AuroraConfig.get().hudEnabled = !AuroraConfig.get().hudEnabled;
			AuroraConfig.markDirty();
		}
		while (notesKey.consumeClick()) {
			if (net.aurora.boost.compat.Compat.screen(mc) == null) net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.NotesScreen(null));
		}
		while (toolsKey.consumeClick()) {
			if (net.aurora.boost.compat.Compat.screen(mc) == null) net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.ToolsScreen(null));
		}
		while (plusKey.consumeClick()) {
			if (net.aurora.boost.compat.Compat.screen(mc) == null) net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.PlusStyleScreen(null));
		}
		while (discordKey.consumeClick()) net.aurora.boost.feature.DiscordVoice.toggle();
		while (stopwatchKey.consumeClick()) net.aurora.boost.feature.Timers.toggleWatch();
		net.aurora.boost.feature.CommandKeys.tick(mc);
		net.aurora.boost.feature.Timers.tick(mc);
		net.aurora.boost.feature.CombatWatch.tick(mc);
		net.aurora.boost.hud.elements.PickupHud.tick(mc);
		net.aurora.boost.social.Social.tick(mc);
		net.aurora.boost.feature.Cosmetics.tick();
		net.aurora.boost.feature.CosmeticFx.tick(mc);
		net.aurora.boost.feature.StreamMode.tick(mc);
		net.aurora.boost.feature.Presets.tick(mc);
		AutoBoost.tick(mc);
		net.aurora.boost.feature.MediaInfo.tick();
		net.aurora.boost.feature.HitColor.apply();
		Comfort.tick(mc);
		AuroraConfig.tick();
		net.aurora.boost.map.Waypoints.tick();
		net.aurora.boost.map.MapStore.tick(mc);
	}

	private static final int[] RANGES = {16, 24, 32, 48, 64, 96, 128, 192};

	private static void zoomMap(int dir) {
		AuroraConfig c = AuroraConfig.get();
		int idx = 0;
		for (int i = 0; i < RANGES.length; i++) if (RANGES[i] <= c.minimapRange) idx = i;
		c.minimapRange = RANGES[Math.max(0, Math.min(RANGES.length - 1, idx + dir))];
		AuroraConfig.markDirty();
	}
}
