package net.aurora.boost.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import net.aurora.boost.AuroraBoost;
import net.fabricmc.loader.api.FabricLoader;

public final class AuroraConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aurora_boost.json");
	private static AuroraConfig instance = new AuroraConfig();
	private static long dirtySince = -1;

	public boolean autoBoost = false;
	public int autoBoostTargetFps = 60;
	public int autoBoostMinDistance = 4;
	public int autoBoostMaxDistance = 16;
	public boolean autoBoostSimulation = false;

	public boolean backgroundFpsLimit = true;
	public int backgroundFps = 10;
	public boolean pauseFpsLimit = false;
	public int pauseFps = 30;

	public boolean particleLimiter = false;
	public int particleDensity = 60;
	public int particleDistance = 32;

	public boolean entityLimiter = false;
	public int entityDistance = 64;
	public int decorationDistance = 32;

	public boolean durabilityAlert = true;
	public int durabilityAlertPercent = 10;
	public boolean durabilityAlertSound = true;
	public boolean lowHealthWarning = true;
	public int lowHealthHearts = 3;
	public boolean spawnOverlay = false;
	public boolean outlineCustom = false;
	public String outlineColor = "cyan";
	public int outlineAlpha = 80;
	public int outlineWidth = 200;
	public boolean handView = false;
	public int handScale = 100;
	public int handX = 0;
	public int handY = 0;
	public int handZ = 0;
	public boolean healthTags = false;
	public boolean healthTagsPlayers = true;
	public int healthTagDistance = 24;
	public boolean tabPingNumbers = true;
	public boolean chatStack = true;
	public int spawnOverlayRadius = 16;

	public boolean blockEntityLimiter = false;
	public int blockEntityDistance = 48;

	public boolean hideSky = false;
	public boolean hideStars = false;
	public boolean hideWeather = false;
	public int fireOverlayLower = 0;
	public boolean hideWaterOverlay = false;

	public boolean hudEnabled = true;
	public float hudScale = 0.8F;
	public boolean hudScaleMigrated = false;
	public boolean hudAutoFit = true;
	public String hudDesign = "airy";
	public int accentRgb = -1;
	public boolean setupDone = false;
	public String chatStyle = "vanilla";
	public int chatOpacity = 55;
	public int chatAccentBar = 1;
	public boolean screenshotToast = true;
	public int screenshotToastSeconds = 5;
	public int hudBackgroundOpacity = 55;
	public boolean hudTextShadow = true;
	public boolean hudShowLowFps = true;
	public boolean hudShowBiome = true;
	public boolean hudShowDirection = true;
	public Map<String, HudElementConfig> hudElements = new LinkedHashMap<>();

	public boolean zoomEnabled = true;
	public float zoomFactor = 4.0F;
	public boolean zoomSmooth = true;
	public boolean zoomScroll = true;
	public boolean zoomReduceSensitivity = true;
	public boolean fullbright = false;
	public int fullbrightLevel = 800;
	public boolean deathCoordinates = true;
	public boolean chatTimestamps = false;
	public boolean screenshotHint = true;

	public boolean emoteKeyMoved;
	public boolean hudBelowMinimap;
	public String launcherPreset = "";

	public String guiStyle = "clean";

	public boolean windowTitleBranding = true;
	public boolean titleScreenLabel = true;

	public boolean socialEnabled = true;
	public boolean showAuroraBadge = true;
	public boolean replaceVideoSettings = true;
	public boolean auroraLoading = true;
	public boolean chatTabs = true;
	public boolean discordOverlay = true;
	public boolean discordOverlayShown = true;
	public boolean chatHeads = true;
	public boolean nickHider = false;
	public String nickName = "";
	public boolean nickHideSkin = false;
	public boolean hitColorCustom = false;
	public int hitColor = 0x8B5CF6;
	public int hitColorAlpha = 70;
	public int hitParticles = 1;
	public int localTime = -1;
	public String localWeather = "off";
	public boolean scoreboardHide = false;
	public int scoreboardScale = 100;
	public boolean scoreboardHideNumbers = false;
	public boolean bossbarHide = false;
	public int bossbarScale = 100;
	public boolean titleHide = false;
	public int titleScale = 100;
	public boolean scrollTooltips = true;
	public boolean auroraMenus = true;
	public boolean auroraMenuMedia = true;
	public boolean auroraMenuSkin = true;
	public boolean titleImage = true;
	public boolean liquidGlass = true;
	public int titleSkyTime = 0;
	public int titleClouds = 2;
	public boolean titleFriendsPanel = true;
	public int minimapSize = 96;
	public int minimapRange = 48;
	public boolean minimapCoords = true;
	public boolean minimapRound = true;
	public boolean minimapRotate = true;
	public boolean minimapPlayers = true;
	public boolean minimapMobs = true;
	public boolean minimapItems = true;
	public int minimapOpacity = 100;
	public int minimapIcons = 1;
	public boolean minimapTextures = true;
	public boolean minimapHostile = true;
	public boolean minimapPassive = true;
	public boolean minimapHeights = true;
	public boolean minimapNames = false;
	public boolean minimapWaypoints = true;
	public boolean minimapCaves = true;
	public boolean minimapCone = true;
	public boolean minimapNight = true;
	public boolean minimapCardinals = true;
	public boolean minimapAutoZoom = true;
	public boolean minimapTrail = false;
	public boolean minimapGrid = false;
	public boolean minimapSlime = false;
	public boolean minimapContours = false;
	public boolean minimapBiome = false;
	public boolean minimapTime = false;
	public boolean minimapLight = false;
	public boolean minimapPortal = false;
	public String cosCape = "";
	public String cosTitle = "";
	public String cosColor = "";
	public String cosWings = "";
	public String cosHalo = "";
	public String cosWing3 = "";
	public String cosHat = "";
	public String cosTrail = "";
	public String cosPet = "";
	public String cosAura = "";
	public String cosBack = "";
	public String cosFace = "";
	public int cosFlap = 100;
	public boolean elytraCosmetics = true;
	public int freecamSpeed = 5;
	public boolean waypointMarkers = true;
	public int waypointMaxDist = 5_000_000;
	public boolean waypointDistRaised = false;
	public int waypointScale = 100;
	public boolean waypointBeam = true;
	public boolean waypointDistance = true;
	public boolean waypointOutlineOccluded = true;
	public boolean shulkerPreview = true;
	public boolean autoRelog = true;
	public int afkFps = 1;
	public int afkAutoMinutes = 0;
	public boolean afkMute = true;
	public boolean crosshairCustom = false;
	public int crosshairStyle = 0;
	public int crosshairSize = 6;
	public int crosshairThickness = 2;
	public int crosshairGap = 2;
	public int crosshairScale = 100;
	public int crosshairR = 255;
	public int crosshairG = 255;
	public int crosshairB = 255;
	public int crosshairAlpha = 100;
	public boolean crosshairOutline = false;
	public boolean crosshairOutlineOff = false;
	public boolean crosshairDot = false;
	public boolean crosshairDynamic = false;
	public boolean deathWaypoint = true;

	public boolean tooltipDurability = true;
	public boolean tooltipFood = true;
	public boolean tooltipFuel = true;
	public boolean tooltipEnchants = true;
	public boolean damageNumbers = true;
	public boolean mentionAlert = true;
	public boolean mentionSound = true;
	public String mentionKeywords = "";
	public String chatBlockWords = "";
	public java.util.List<String> commandSlots = new java.util.ArrayList<>();
	public int timerMinutes = 10;
	public boolean timerSound = true;
	public String cosFont = "";
	public String cosColor1 = "A78BFA";
	public String cosColor2 = "22D3EE";
	public String cosStatus = "";
	public String cosKillFx = "";
	public boolean cosStar = true;

	public static final class HudElementConfig {
		public boolean enabled;
		public HudAnchor anchor;
		public int x;
		public int y;
		public float scale = 1F;

		public HudElementConfig() {
			this(false, HudAnchor.TOP_LEFT, 4, 4);
		}

		public HudElementConfig(boolean enabled, HudAnchor anchor, int x, int y) {
			this.enabled = enabled;
			this.anchor = anchor;
			this.x = x;
			this.y = y;
		}
	}

	public static AuroraConfig get() {
		return instance;
	}

	public HudElementConfig hud(String id, boolean enabled, HudAnchor anchor, int x, int y) {
		HudElementConfig c = hudElements.computeIfAbsent(id, k -> new HudElementConfig(enabled, anchor, x, y));
		if (c.anchor == null) c.anchor = anchor;
		return c;
	}

	private void below(String id, int from, int to) {
		HudElementConfig c = hudElements.get(id);
		if (c != null && c.anchor == HudAnchor.TOP_RIGHT && c.x == 4 && c.y == from) c.y = to;
	}

	private void sanitize() {
		if (!hudBelowMinimap) {
			HudElementConfig map = hudElements.get("minimap");
			if (map != null && map.enabled && map.anchor == HudAnchor.TOP_RIGHT && map.x == 6 && map.y == 6) {
				below("effects", 54, 106);
				below("voice", 60, 160);
				below("stream", 40, 200);
			}
			hudBelowMinimap = true;
		}
		if (!crosshairOutlineOff) {
			crosshairOutline = false;
			crosshairOutlineOff = true;
		}
		autoBoostTargetFps = clamp(autoBoostTargetFps, 20, 360);
		autoBoostMinDistance = clamp(autoBoostMinDistance, 2, 32);
		autoBoostMaxDistance = clamp(autoBoostMaxDistance, autoBoostMinDistance, 32);
		backgroundFps = clamp(backgroundFps, 1, 120);
		pauseFps = clamp(pauseFps, 5, 240);
		particleDensity = clamp(particleDensity, 0, 100);
		particleDistance = clamp(particleDistance, 4, 128);
		blockEntityDistance = clamp(blockEntityDistance, 8, 256);
		durabilityAlertPercent = clamp(durabilityAlertPercent, 1, 50);
		lowHealthHearts = clamp(lowHealthHearts, 1, 10);
		spawnOverlayRadius = clamp(spawnOverlayRadius, 4, 32);
		outlineAlpha = clamp(outlineAlpha, 10, 100);
		outlineWidth = clamp(outlineWidth, 50, 500);
		handScale = clamp(handScale, 30, 150);
		handX = clamp(handX, -60, 60);
		handY = clamp(handY, -60, 60);
		handZ = clamp(handZ, -60, 60);
		healthTagDistance = clamp(healthTagDistance, 4, 64);
		entityDistance = clamp(entityDistance, 8, 256);
		decorationDistance = clamp(decorationDistance, 8, 256);
		fireOverlayLower = clamp(fireOverlayLower, 0, 100);
		if (!hudScaleMigrated) {
			if (Math.abs(hudScale - 1.0F) < 0.001F) hudScale = 0.8F;
			hudScaleMigrated = true;
		}
		hudScale = Math.max(0.4F, Math.min(2.0F, hudScale));
		if (hudDesign == null || !(hudDesign.equals("airy") || hudDesign.equals("classic"))) hudDesign = "airy";
		chatOpacity = clamp(chatOpacity, 0, 100);
		if (chatStyle == null || !java.util.List.of("vanilla", "glass", "solid", "minimal").contains(chatStyle)) chatStyle = "vanilla";
		chatAccentBar = clamp(chatAccentBar, 0, 1);
		screenshotToastSeconds = clamp(screenshotToastSeconds, 2, 15);
		hudBackgroundOpacity = clamp(hudBackgroundOpacity, 0, 100);
		zoomFactor = Math.max(1.5F, Math.min(50F, zoomFactor));
		fullbrightLevel = clamp(fullbrightLevel, 100, 1500);
		if (!net.aurora.boost.util.Theme.ALL.contains(guiStyle)) guiStyle = "clean";
		if (!waypointDistRaised) {
			if (waypointMaxDist == 1500 || waypointMaxDist == 5000) waypointMaxDist = 5_000_000;
			waypointDistRaised = true;
		}
		waypointMaxDist = clamp(waypointMaxDist, 100, 5_000_000);
		waypointScale = clamp(waypointScale, 50, 200);
		minimapSize = clamp(minimapSize, 64, 192);
		minimapRange = clamp(minimapRange, 16, 192);
		minimapOpacity = clamp(minimapOpacity, 30, 100);
		minimapIcons = clamp(minimapIcons, 0, 2);
		timerMinutes = clamp(timerMinutes, 1, 600);
		if (commandSlots == null) commandSlots = new java.util.ArrayList<>();
		while (commandSlots.size() < 8) commandSlots.add("");
		commandSlots.replaceAll(s -> s == null ? "" : s);
		if (mentionKeywords == null) mentionKeywords = "";
		if (chatBlockWords == null) chatBlockWords = "";
		if (hudElements == null) hudElements = new LinkedHashMap<>();
		hudElements.values().removeIf(v -> v == null);
		for (HudElementConfig v : hudElements.values()) v.scale = Math.max(0.4F, Math.min(3F, v.scale <= 0 ? 1F : v.scale));
	}

	private static int clamp(int v, int min, int max) {
		return Math.max(min, Math.min(max, v));
	}

	public static void load() {
		if (Files.exists(FILE)) {
			try (Reader r = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
				AuroraConfig loaded = GSON.fromJson(r, AuroraConfig.class);
				if (loaded != null) instance = loaded;
			} catch (IOException | JsonParseException e) {
				AuroraBoost.LOGGER.warn("Konnte {} nicht lesen, nutze Standardwerte: {}", FILE, e.toString());
				net.aurora.boost.util.SafeFile.keepBroken(FILE);
			}
		}
		instance.sanitize();
		net.aurora.boost.util.Theme.apply(instance.guiStyle);
	}

	public static void markDirty() {
		if (dirtySince < 0) dirtySince = System.currentTimeMillis();
	}

	public static void tick() {
		if (dirtySince >= 0 && System.currentTimeMillis() - dirtySince > 1000) saveNow();
	}

	public static void saveNow() {
		dirtySince = -1;
		instance.sanitize();
		try {
			Files.createDirectories(FILE.getParent());
			Path tmp = FILE.resolveSibling("aurora_boost.json.tmp");
			try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
				GSON.toJson(instance, w);
			}
			Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			AuroraBoost.LOGGER.warn("Konnte {} nicht speichern: {}", FILE, e.toString());
		}
	}
}
