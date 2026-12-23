package net.aurora.boost.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.social.Social;
import net.aurora.boost.feature.AutoBoost;
import net.aurora.boost.feature.Presets;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.HudManager;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.aurora.boost.compat.Compat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

public final class AuroraScreen extends AuroraBaseScreen {
	public static final Identifier LOGO = Identifier.fromNamespaceAndPath(AuroraBoost.MOD_ID, "textures/gui/logo.png");

	public enum Tab {
		PERFORMANCE, HUD, COMFORT, MAP, CROSSHAIR, COSMETICS, MODS, FRIENDS, ABOUT;

		String label() {
			return Tr.get("tab." + name().toLowerCase(java.util.Locale.ROOT));
		}

		Fonts.Icon icon() {
			return switch (this) {
				case PERFORMANCE -> Fonts.Icon.GAUGE;
				case HUD -> Fonts.Icon.HUD;
				case COMFORT -> Fonts.Icon.SPARKLES;
				case MAP -> Fonts.Icon.MAP;
				case CROSSHAIR -> Fonts.Icon.CROSSHAIR;
				case COSMETICS -> Fonts.Icon.SHIRT;
				case MODS -> Fonts.Icon.PUZZLE;
				case FRIENDS -> Fonts.Icon.USERS;
				case ABOUT -> Fonts.Icon.INFO;
			};
		}
	}

	private static Tab lastTab = Tab.PERFORMANCE;
	private final @Nullable Screen parent;
	private final List<UiWidget> widgets = new ArrayList<>();
	private Tab tab;
	private int px, py, pw, ph;
	private int contentTop, contentBottom;
	private double scroll;
	private int contentHeight;
	private @Nullable UiWidget active;
	private final long openedAt = System.currentTimeMillis();
	private @Nullable String lastTooltip;
	private int socialVersion = -1;
	private static final int SIDE_W = 132;
	private double sideScroll;
	private int sideTop, sideBottom;
	private int contentX;
	private int contentW;
	private int tabH;
	private final List<int[]> cards = new ArrayList<>();
	private net.minecraft.client.gui.components.@Nullable EditBox search;
	private String query = "";

	public AuroraScreen(@Nullable Screen parent) {
		super(Component.literal("Aurora Boost"));
		this.parent = parent;
		this.tab = lastTab;
	}

	public Tab tab() {
		return tab;
	}

	public void setTab(Tab t) {
		tab = lastTab = t;
		scroll = 0;
		if (sideBottom > sideTop) {
			int top = t.ordinal() * tabH;
			if (top < sideScroll) sideScroll = top;
			else if (top + tabH > sideScroll + sideBottom - sideTop) sideScroll = top + tabH - (sideBottom - sideTop);
			clampSide();
		}
		query = "";
		if (search != null && !search.getValue().isEmpty()) search.setValue("");
		build();
	}

	@Override
	protected void init() {
		net.aurora.boost.feature.AccountSwitch.refresh();
		if (Theme.clean) {
			initClean();
			return;
		}
		fitUi(500, 320);
		pw = Math.min(500, vw - 16);
		ph = Math.min(320, vh - 16);
		px = (vw - pw) / 2;
		py = (vh - ph) / 2;
		contentTop = py + 54;
		contentBottom = py + ph - 8;
		contentX = px + 10;
		contentW = pw - 26;
		build();
	}

	private void initClean() {
		fitUi(600, 340);
		pw = Math.min(600, vw - 24);
		ph = Math.min(340, vh - 24);
		px = (vw - pw) / 2;
		py = (vh - ph) / 2;
		contentTop = py + 38;
		contentBottom = py + ph - 8;
		contentX = px + SIDE_W + 12;
		contentW = px + pw - 16 - contentX;
		tabH = 25;
		sideTop = py + 42;
		sideBottom = py + ph - 96;
		clampSide();
		int sw = Math.min(130, contentW / 3);
		search = new Ui.GlassEditBox(Fonts.ui(), px + pw - 12 - sw, py + 10, sw, 20, 12);
		search.setMaxLength(40);
		search.setHint(Component.literal(Tr.get("search")));
		search.setValue(query);
		search.setResponder(v -> {
			if (query.equals(v)) return;
			query = v;
			scroll = 0;
			build();
		});
		addRenderableWidget(search);
		build();
	}

	private void clampSide() {
		int max = Math.max(0, Tab.values().length * tabH - (sideBottom - sideTop));
		sideScroll = Math.max(0, Math.min(max, sideScroll));
	}

	public int[] hudRect() {
		if (Theme.clean) return new int[] {px + 12, py + ph - 90, SIDE_W - 18, 26};
		int w = font.width(Tr.get("hud.edit")) + 14;
		int[] st = styleRect();
		return new int[] {st[0] - w - 6, py + 11, w, 15};
	}

	public int[] accRect() {
		if (Theme.clean) return new int[] {px + 12, py + ph - 30, SIDE_W - 18, 22};
		int[] h = hudRect();
		int w = font.width(minecraft.getUser().getName()) + 14;
		return new int[] {h[0] - w - 6, py + 11, w, 15};
	}

	private boolean accOpen;

	private static java.util.UUID parseUuid(String s) {
		try {
			return s.contains("-") ? java.util.UUID.fromString(s) : java.util.UUID.fromString(s.replaceFirst("(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)", "$1-$2-$3-$4-$5"));
		} catch (IllegalArgumentException e) {
			return new java.util.UUID(0, 0);
		}
	}

	private static void head(GuiGraphicsExtractor g, java.util.UUID id, int x, int y, int size) {
		try {
			net.aurora.boost.compat.Compat.face(g, id, x, y, size);
		} catch (RuntimeException | LinkageError e) {
			g.fill(x, y, x + size, y + size, Theme.ink(0x30));
		}
	}

	private int[] accItem(int i) {
		int[] r = accRect();
		int n = net.aurora.boost.feature.AccountSwitch.accounts().size();
		int w = Math.max(r[2], 120);
		int h = 20;
		int y = Theme.clean ? r[1] - 6 - (n - i) * (h + 2) : r[1] + r[3] + 4 + i * (h + 2);
		return new int[] {r[0], y, w, h};
	}

	private void drawAccounts(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		if (!net.aurora.boost.feature.AccountSwitch.available()) return;
		int[] r = accRect();
		boolean hover = in(r, mouseX, mouseY);
		String name = minecraft.getUser().getName();
		if (Theme.clean) {
			Glass.tile(g, r[0], r[1], r[0] + r[2], r[1] + r[3], r[3] / 2F, hover || accOpen ? Theme.ink(0x30) : Theme.ink(0x16), 0.5F);
			head(g, minecraft.getUser().getProfileId(), r[0] + 6, r[1] + (r[3] - 14) / 2, 14);
			g.text(font, Tr.ellipsize(font, name, r[2] - 46), r[0] + 26, r[1] + (r[3] - 8) / 2, Theme.TEXT, false);
			g.text(font, accOpen ? "▾" : "▴", r[0] + r[2] - 13, r[1] + (r[3] - 8) / 2, Theme.TEXT_DIM, false);
		} else {
			Draw.rounded(g, r[0], r[1], r[0] + r[2], r[1] + r[3], hover ? 0xFF2E2E44 : 0xFF222234);
			g.text(font, name, r[0] + 7, r[1] + 4, Theme.CYAN, false);
		}
		if (!accOpen) return;
		g.nextStratum();
		var list = net.aurora.boost.feature.AccountSwitch.accounts();
		for (int i = 0; i < list.size(); i++) {
			var a = list.get(i);
			int[] it = accItem(i);
			boolean cur = a.id().equals(net.aurora.boost.feature.AccountSwitch.current()) || a.name().equalsIgnoreCase(name);
			boolean over = in(it, mouseX, mouseY);
			if (Theme.clean) {
				Glass.shadow(g, it[0], it[1], it[0] + it[2], it[1] + it[3], 8, 6, 0x60000814);
				Glass.tile(g, it[0], it[1], it[0] + it[2], it[1] + it[3], 8, cur ? Theme.VIOLET : over ? Theme.lerp(Theme.BG | 0xFF000000, Theme.VIOLET, 0.35F) : (Theme.frost ? 0xF6FFFFFF : Theme.mono ? 0xF6141414 : 0xF0131E33), 0.9F);
			} else {
				Draw.rounded(g, it[0], it[1], it[0] + it[2], it[1] + it[3], cur ? Theme.VIOLET : over ? 0xFF2E2E44 : 0xFF1A1A28);
			}
			if (!a.uuid().isEmpty()) head(g, parseUuid(a.uuid()), it[0] + 6, it[1] + 3, 14);
			g.text(font, Tr.ellipsize(font, a.name(), it[2] - 34), it[0] + 26, it[1] + 6, cur ? Theme.onAccent() : Theme.TEXT, false);
		}
		String msg = net.aurora.boost.feature.AccountSwitch.message();
		if (!msg.isEmpty() && !"ok".equals(msg)) {
			int[] top = accItem(0);
			g.text(font, Tr.get("acc.msg." + msg), top[0], top[1] - 12, Theme.WARN, false);
		}
	}

	public int[] styleRect() {
		if (Theme.clean) return new int[] {px + 12, py + ph - 58, SIDE_W - 18, 20};
		int w = font.width(Tr.get("style.button")) + 14;
		return new int[] {px + pw - 18 - font.width("8888 FPS") - w, py + 11, w, 15};
	}

	public void setStyle(String style) {
		AuroraConfig c = AuroraConfig.get();
		if (c.guiStyle.equals(style)) return;
		c.guiStyle = style;
		Theme.apply(style);
		changed();
		AuroraScreen next = new AuroraScreen(parent);
		next.tab = tab;
		Compat.setScreen(minecraft, next);
	}


	public List<UiWidget> debugWidgets() {
		return widgets;
	}

	public void setScroll(double v) {
		scroll = v;
	}

	public double scroll() {
		return scroll;
	}

	public void search(String text) {
		if (search != null) search.setValue(text);
	}

	public int contentTop() {
		return contentTop;
	}

	public int contentBottom() {
		return contentBottom;
	}

	public @Nullable String lastTooltip() {
		return lastTooltip;
	}

	public int[] tabRect(Tab target) {
		if (Theme.clean) return new int[] {px + 12, (int) (sideTop + target.ordinal() * tabH - sideScroll), SIDE_W - 18, tabH - 3};
		int tx = px + 10;
		for (Tab t : Tab.values()) {
			int tw = font.width(t.label()) + tabPad();
			if (t == target) return new int[] {tx, py + 36, tw, 14};
			tx += tw + 2;
		}
		return new int[4];
	}


	private int tabPad() {
		int total = 0;
		for (Tab t : Tab.values()) total += font.width(t.label());
		int n = Tab.values().length;
		return Math.max(2, Math.min(12, (pw - 24 - total - 2 * (n - 1)) / n));
	}

	private void build() {
		widgets.clear();
		if (query.isBlank()) buildTab(tab);
		else buildSearch();
		layout();
	}

	private void buildSearch() {
		String q = query.trim().toLowerCase(java.util.Locale.ROOT);
		List<UiWidget> found = new ArrayList<>();
		for (Tab t : Tab.values()) {
			widgets.clear();
			buildTab(t);
			boolean first = true;
			for (UiWidget w : widgets) {
				if (w instanceof UiHeader || !matches(w, q)) continue;
				if (first) found.add(new UiHeader(t.label()));
				first = false;
				found.add(w);
			}
		}
		widgets.clear();
		widgets.addAll(found);
		if (found.isEmpty()) widgets.add(new UiLabel(() -> Tr.get("search.none"), Theme.TEXT_DIM, false));
	}

	private static boolean matches(UiWidget w, String q) {
		if (w instanceof UiRow r) return r.children().stream().anyMatch(c -> matches(c, q));
		String l = w.label();
		return l != null && l.toLowerCase(java.util.Locale.ROOT).contains(q);
	}

	private void buildTab(Tab tab) {
		switch (tab) {
			case PERFORMANCE -> buildPerformance();
			case HUD -> buildHud();
			case COMFORT -> buildComfort();
			case MAP -> buildMap();
			case CROSSHAIR -> buildCrosshair();
			case COSMETICS -> buildCosmetics();
			case MODS -> buildMods();
			case FRIENDS -> buildFriends();
			case ABOUT -> buildAbout();
		}
	}

	private static void changed() {
		AuroraConfig.markDirty();
	}

	private static IntFunction<String> suffix(String s) {
		return v -> v + s;
	}

	private void buildPerformance() {
		AuroraConfig c = AuroraConfig.get();
		Options o = minecraft.options;
		header("presets");
		widgets.add(new UiRow(
			preset(Presets.MAX_FPS), preset(Presets.BALANCED), preset(Presets.QUALITY)));

		header("autoboost");
		toggle("autoboost", () -> c.autoBoost, v -> c.autoBoost = v);
		slider("autoboost.target", 30, 240, 5, () -> c.autoBoostTargetFps, v -> c.autoBoostTargetFps = v, suffix(" FPS"));
		slider("autoboost.min", 2, 32, 1, () -> c.autoBoostMinDistance, v -> {
			c.autoBoostMinDistance = v;
			c.autoBoostMaxDistance = Math.max(v, c.autoBoostMaxDistance);
		}, suffix(" Chunks"));
		slider("autoboost.max", 2, 32, 1, () -> c.autoBoostMaxDistance, v -> {
			c.autoBoostMaxDistance = v;
			c.autoBoostMinDistance = Math.min(v, c.autoBoostMinDistance);
		}, suffix(" Chunks"));
		toggle("autoboost.simulation", () -> c.autoBoostSimulation, v -> c.autoBoostSimulation = v);

		header("fpslimit");
		toggle("bgfps", () -> c.backgroundFpsLimit, v -> c.backgroundFpsLimit = v);
		slider("bgfps.value", 1, 60, 1, () -> c.backgroundFps, v -> c.backgroundFps = v, suffix(" FPS"));
		toggle("pausefps", () -> c.pauseFpsLimit, v -> c.pauseFpsLimit = v);
		slider("pausefps.value", 5, 120, 5, () -> c.pauseFps, v -> c.pauseFps = v, suffix(" FPS"));

		header("entities");
		toggle("particles.limit", () -> c.particleLimiter, v -> c.particleLimiter = v);
		slider("particles.density", 0, 100, 5, () -> c.particleDensity, v -> c.particleDensity = v, suffix(" %"));
		slider("particles.distance", 4, 128, 4, () -> c.particleDistance, v -> c.particleDistance = v, suffix(" m"));
		toggle("entities.limit", () -> c.entityLimiter, v -> c.entityLimiter = v);
		slider("entities.distance", 8, 256, 8, () -> c.entityDistance, v -> c.entityDistance = v, suffix(" m"));
		slider("entities.decoration", 8, 256, 8, () -> c.decorationDistance, v -> c.decorationDistance = v, suffix(" m"));
		toggle("blockentities.limit", () -> c.blockEntityLimiter, v -> c.blockEntityLimiter = v);
		slider("blockentities.distance", 8, 256, 8, () -> c.blockEntityDistance, v -> c.blockEntityDistance = v, suffix(" m"));

		header("world");
		toggle("sky", () -> c.hideSky, v -> c.hideSky = v);
		toggle("stars", () -> c.hideStars, v -> c.hideStars = v);
		toggle("weather", () -> c.hideWeather, v -> c.hideWeather = v);
		slider("fire", 0, 100, 5, () -> c.fireOverlayLower, v -> c.fireOverlayLower = v, suffix(" %"));
		toggle("water", () -> c.hideWaterOverlay, v -> c.hideWaterOverlay = v);
		slider("hurtcam", 0, 100, 5, () -> (int) Math.round(o.damageTiltStrength().get() * 100), v -> o.damageTiltStrength().set(v / 100.0), suffix(" %"));
	}

	private static int maxOf(net.minecraft.client.OptionInstance<Integer> opt) {
		return net.aurora.boost.compat.Compat.intMax(opt, 32);
	}

	private UiWidget preset(Presets p) {
		UiButton b = new UiButton(() -> Tr.get(p.key()), () -> p.active(minecraft), () -> {
			p.apply(minecraft);
			AuroraBoost.LOGGER.info("Preset angewendet: {}", p);
		});
		b.tooltip(Tr.get(p.key() + ".tip"));
		b.id = "preset." + p.name();
		return b;
	}

	private void buildHud() {
		AuroraConfig c = AuroraConfig.get();
		header("hud.general");
		toggle("hud.enabled", () -> c.hudEnabled, v -> c.hudEnabled = v);
		toggle("hud.shadow", () -> c.hudTextShadow, v -> c.hudTextShadow = v);
		add(new UiCycle<>(Tr.get("opt.hud.design"), List.of("airy", "classic"), () -> c.hudDesign, v -> c.hudDesign = v, v -> Tr.get("hud.design." + v)), "hud.design");
		slider("hud.scale", 40, 200, 5, () -> Math.round(c.hudScale * 100), v -> c.hudScale = v / 100F, suffix(" %"));
		toggle("hud.autofit", () -> c.hudAutoFit, v -> c.hudAutoFit = v);
		slider("hud.opacity", 0, 100, 5, () -> c.hudBackgroundOpacity, v -> c.hudBackgroundOpacity = v, suffix(" %"));
		UiButton edit = new UiButton(Tr.get("hud.edit"), true, () -> net.aurora.boost.compat.Compat.setScreen(minecraft, new HudEditScreen(this)));
		edit.tooltip(Tr.get("hud.edit.tip"));
		edit.id = "hud.edit";
		widgets.add(edit.full());

		header("hud.elements");
		for (HudElement e : HudManager.ELEMENTS) {
			UiToggle t = new UiToggle(Tr.get(e.nameKey()), () -> e.config().enabled, v -> {
				e.config().enabled = v;
				changed();
			});
			t.id = "hud.element." + e.id;
			widgets.add(t);
		}

		header("hud.details");
		toggle("hud.lowfps", () -> c.hudShowLowFps, v -> c.hudShowLowFps = v);
		toggle("hud.direction", () -> c.hudShowDirection, v -> c.hudShowDirection = v);
		toggle("hud.biome", () -> c.hudShowBiome, v -> c.hudShowBiome = v);
	}

	private static final List<Integer> ACCENTS = List.of(-1, 0x2F7DFF, 0x8B5CF6, 0xEC4899, 0xEF4444, 0xF97316, 0xEAB308, 0x22C55E, 0x14B8A6);

	private static int accentChannel(int shift) {
		int rgb = AuroraConfig.get().accentRgb;
		if (rgb < 0) rgb = Theme.VIOLET & 0xFFFFFF;
		return rgb >> shift & 255;
	}

	private static void setAccent(int shift, int v) {
		AuroraConfig c = AuroraConfig.get();
		int rgb = c.accentRgb < 0 ? Theme.VIOLET & 0xFFFFFF : c.accentRgb;
		c.accentRgb = rgb & ~(255 << shift) | v << shift;
		Theme.apply(c.guiStyle);
	}

	private void buildComfort() {
		AuroraConfig c = AuroraConfig.get();
		Options o = minecraft.options;
		header("design");
		UiCycle<String> style = new UiCycle<>(Tr.get("opt.guistyle"), Theme.ALL, () -> c.guiStyle, this::setStyle, v -> Tr.get("style." + v));
		style.full();
		add(style, "guistyle");
		List<Integer> accents = new ArrayList<>(ACCENTS);
		if (!accents.contains(c.accentRgb)) accents.add(c.accentRgb);
		UiCycle<Integer> accent = new UiCycle<>(Tr.get("opt.accent"), accents, () -> c.accentRgb, v -> {
			c.accentRgb = v;
			Theme.apply(c.guiStyle);
		}, v -> v < 0 ? Tr.get("accent.default") : ACCENTS.contains(v) ? Tr.get("accent." + ACCENTS.indexOf(v)) : String.format("#%06X", v));
		accent.full();
		add(accent, "accent");
		slider("accent.r", 0, 255, 5, () -> accentChannel(16), v -> setAccent(16, v), v -> String.valueOf(v));
		slider("accent.g", 0, 255, 5, () -> accentChannel(8), v -> setAccent(8, v), v -> String.valueOf(v));
		slider("accent.b", 0, 255, 5, () -> accentChannel(0), v -> setAccent(0, v), v -> String.valueOf(v));
		header("zoom");
		toggle("zoom", () -> c.zoomEnabled, v -> c.zoomEnabled = v);
		slider("zoom.factor", 2, 20, 1, () -> Math.round(c.zoomFactor), v -> c.zoomFactor = v, v -> v + "x");
		toggle("zoom.smooth", () -> c.zoomSmooth, v -> c.zoomSmooth = v);
		toggle("zoom.scroll", () -> c.zoomScroll, v -> c.zoomScroll = v);
		toggle("zoom.sensitivity", () -> c.zoomReduceSensitivity, v -> c.zoomReduceSensitivity = v);
		widgets.add(new UiLabel(() -> Tr.get("zoom.key", AuroraBoost.zoomKey.getTranslatedKeyMessage().getString()), Theme.TEXT_DIM, false));

		header("movement");
		toggle("togglesprint", () -> o.toggleSprint().get(), v -> o.toggleSprint().set(v));
		toggle("togglesneak", () -> o.toggleCrouch().get(), v -> o.toggleCrouch().set(v));

		header("brightness");
		toggle("fullbright", () -> c.fullbright, v -> c.fullbright = v);
		slider("fullbright.level", 100, 1500, 50, () -> c.fullbrightLevel, v -> c.fullbrightLevel = v, suffix(" %"));

		header("alerts");
		toggle("durabilityalert", () -> c.durabilityAlert, v -> c.durabilityAlert = v);
		slider("durabilityalert.percent", 1, 50, 1, () -> c.durabilityAlertPercent, v -> c.durabilityAlertPercent = v, suffix(" %"));
		toggle("durabilityalert.sound", () -> c.durabilityAlertSound, v -> c.durabilityAlertSound = v);
		toggle("lowhealth", () -> c.lowHealthWarning, v -> c.lowHealthWarning = v);
		slider("lowhealth.hearts", 1, 10, 1, () -> c.lowHealthHearts, v -> c.lowHealthHearts = v, v -> v + " ❤");
		toggle("spawnoverlay", () -> c.spawnOverlay, v -> c.spawnOverlay = v);
		slider("spawnoverlay.radius", 4, 32, 1, () -> c.spawnOverlayRadius, v -> c.spawnOverlayRadius = v, suffix(" m"));

		header("visuals");
		toggle("outline", () -> c.outlineCustom, v -> c.outlineCustom = v);
		add(new UiCycle<>(Tr.get("opt.outline.color"), net.aurora.boost.feature.Visuals.OUTLINE_COLORS, () -> c.outlineColor, v -> c.outlineColor = v, v -> Tr.get("color." + v)), "outline.color");
		slider("outline.alpha", 10, 100, 5, () -> c.outlineAlpha, v -> c.outlineAlpha = v, suffix(" %"));
		slider("outline.width", 50, 500, 25, () -> c.outlineWidth, v -> c.outlineWidth = v, suffix(" %"));
		toggle("handview", () -> c.handView, v -> c.handView = v);
		slider("handview.scale", 30, 150, 5, () -> c.handScale, v -> c.handScale = v, suffix(" %"));
		slider("handview.x", -60, 60, 5, () -> c.handX, v -> c.handX = v, v -> String.valueOf(v));
		slider("handview.y", -60, 60, 5, () -> c.handY, v -> c.handY = v, v -> String.valueOf(v));
		slider("handview.z", -60, 60, 5, () -> c.handZ, v -> c.handZ = v, v -> String.valueOf(v));
		toggle("healthtags", () -> c.healthTags, v -> c.healthTags = v);
		toggle("healthtags.players", () -> c.healthTagsPlayers, v -> c.healthTagsPlayers = v);
		slider("healthtags.distance", 4, 64, 2, () -> c.healthTagDistance, v -> c.healthTagDistance = v, suffix(" m"));
		toggle("tabping", () -> c.tabPingNumbers, v -> c.tabPingNumbers = v);

		header("chat");
		toggle("chatstack", () -> c.chatStack, v -> c.chatStack = v);
		add(new UiCycle<>(Tr.get("opt.chatstyle"), net.aurora.boost.feature.ChatStyle.STYLES, () -> c.chatStyle, v -> c.chatStyle = v, v -> Tr.get("chatstyle." + v)), "chatstyle");
		slider("chatopacity", 0, 100, 5, () -> c.chatOpacity, v -> c.chatOpacity = v, suffix(" %"));
		toggle("chatbar", () -> c.chatAccentBar == 1, v -> c.chatAccentBar = v ? 1 : 0);
		widgets.add(new UiLabel(() -> Tr.get("chat.layout_hint"), Theme.TEXT_DIM, false));
		toggle("deathcoords", () -> c.deathCoordinates, v -> c.deathCoordinates = v);
		toggle("timestamps", () -> c.chatTimestamps, v -> c.chatTimestamps = v);
		toggle("screenshothint", () -> c.screenshotHint, v -> c.screenshotHint = v);
		toggle("chattabs", () -> c.chatTabs, v -> {
			c.chatTabs = v;
			net.aurora.boost.gui.ChatTabBar.refresh(minecraft);
		});
		toggle("chatheads", () -> c.chatHeads, v -> c.chatHeads = v);
		widgets.add(new UiLabel(() -> Tr.get("chattabs.hint"), Theme.TEXT_DIM, false));

		header("discord");
		toggle("discordoverlay", () -> c.discordOverlay, v -> c.discordOverlay = v);
		widgets.add(new UiLabel(() -> Tr.get("discord.hint", AuroraBoost.discordKey.getTranslatedKeyMessage().getString()), Theme.TEXT_DIM, false));

		header("nick");
		toggle("nickhider", () -> c.nickHider, v -> c.nickHider = v);
		screenButton("nick", () -> new NickScreen(this));
		toggle("nickskin", () -> c.nickHideSkin, v -> c.nickHideSkin = v);

		header("pvp");
		toggle("hitcolor", () -> c.hitColorCustom, v -> c.hitColorCustom = v);
		add(new UiCycle<>(Tr.get("opt.hitcolor.color"), HIT_COLORS, () -> c.hitColor, v -> c.hitColor = v, v -> Tr.get("hitcolor." + HIT_COLORS.indexOf(v))), "hitcolor.color");
		slider("hitcolor.alpha", 10, 100, 5, () -> c.hitColorAlpha, v -> c.hitColorAlpha = v, suffix(" %"));
		slider("hitparticles", 1, 5, 1, () -> c.hitParticles, v -> c.hitParticles = v, v -> v + "x");

		header("localworld");
		add(new UiCycle<>(Tr.get("opt.localtime"), LOCAL_TIMES, () -> c.localTime, v -> c.localTime = v, v -> Tr.get("localtime." + LOCAL_TIMES.indexOf(v))), "localtime");
		add(new UiCycle<>(Tr.get("opt.localweather"), List.of("off", "clear", "rain", "thunder"), () -> c.localWeather, v -> c.localWeather = v, v -> Tr.get("localweather." + v)), "localweather");

		header("hudtweaks");
		toggle("scoreboard.show", () -> !c.scoreboardHide, v -> c.scoreboardHide = !v);
		slider("scoreboard.scale", 50, 150, 5, () -> c.scoreboardScale, v -> c.scoreboardScale = v, suffix(" %"));
		toggle("scoreboard.numbers", () -> !c.scoreboardHideNumbers, v -> c.scoreboardHideNumbers = !v);
		toggle("bossbar.show", () -> !c.bossbarHide, v -> c.bossbarHide = !v);
		slider("bossbar.scale", 50, 150, 5, () -> c.bossbarScale, v -> c.bossbarScale = v, suffix(" %"));
		toggle("title.show", () -> !c.titleHide, v -> c.titleHide = !v);
		slider("title.scale", 30, 150, 5, () -> c.titleScale, v -> c.titleScale = v, suffix(" %"));

		toggle("mention", () -> c.mentionAlert, v -> c.mentionAlert = v);
		toggle("mention.sound", () -> c.mentionSound, v -> c.mentionSound = v);
		screenButton("chatfilter", () -> new ChatFilterScreen(this));

		header("tools");
		screenButton("gallery", () -> new ShotGalleryScreen(this));
		toggle("shottoast", () -> c.screenshotToast, v -> c.screenshotToast = v);
		slider("shottoast.seconds", 2, 15, 1, () -> c.screenshotToastSeconds, v -> c.screenshotToastSeconds = v, suffix(" s"));
		screenButton("notes", () -> new NotesScreen(this));
		screenButton("timer", () -> new ToolsScreen(this));
		screenButton("cmdkeys", () -> new CommandKeysScreen(this));
		toggle("timer.sound", () -> c.timerSound, v -> c.timerSound = v);
		toggle("damagenumbers", () -> c.damageNumbers, v -> c.damageNumbers = v);

		header("tooltips");
		toggle("tip.durability", () -> c.tooltipDurability, v -> c.tooltipDurability = v);
		toggle("tip.food", () -> c.tooltipFood, v -> c.tooltipFood = v);
		toggle("tip.fuel", () -> c.tooltipFuel, v -> c.tooltipFuel = v);
		toggle("tip.enchants", () -> c.tooltipEnchants, v -> c.tooltipEnchants = v);
		toggle("tip.scroll", () -> c.scrollTooltips, v -> c.scrollTooltips = v);

		toggle("replacevideo", () -> c.replaceVideoSettings, v -> c.replaceVideoSettings = v);
		header("menus");
		toggle("auroramenus", () -> c.auroraMenus, AuroraMenus::setEnabled);
		toggle("auroraloading", () -> c.auroraLoading, v -> c.auroraLoading = v);
		toggle("menumedia", () -> c.auroraMenuMedia, v -> c.auroraMenuMedia = v);
		toggle("menuskin", () -> c.auroraMenuSkin, v -> c.auroraMenuSkin = v);
		toggle("titleimage", () -> c.titleImage, v -> c.titleImage = v);
		toggle("liquidglass", () -> c.liquidGlass, v -> c.liquidGlass = v);
		add(new UiCycle<>(Tr.get("opt.skytime"), SKY_TIMES, () -> c.titleSkyTime, v -> {
			c.titleSkyTime = v;
			changed();
		}, v -> Tr.get("skytime." + v)), "skytime");
		add(new UiCycle<>(Tr.get("opt.skyclouds"), SKY_CLOUDS, () -> c.titleClouds, v -> {
			c.titleClouds = v;
			changed();
		}, v -> Tr.get("skyclouds." + v)), "skyclouds");
		header("branding");
		toggle("windowtitle", () -> c.windowTitleBranding, v -> {
			c.windowTitleBranding = v;
			minecraft.updateTitle();
		});
		toggle("menulabel", () -> c.titleScreenLabel, v -> c.titleScreenLabel = v);
	}

	private static final List<Integer> HIT_COLORS = List.of(0xFF0000, 0x8B5CF6, 0x22D3EE, 0x22C55E, 0xFACC15, 0xF472B6, 0xFFFFFF);
	private static final List<Integer> LOCAL_TIMES = List.of(-1, 0, 6000, 12000, 13000, 18000);
	private static final List<Integer> MAP_ICONS = List.of(0, 1, 2);
	private static final List<Integer> SKY_TIMES = List.of(0, 1, 2, 3, 4, 5, 6);
	private static final List<Integer> SKY_CLOUDS = List.of(0, 1, 2, 3);

	private static final int[] WP_DIST = {100, 200, 300, 500, 750, 1000, 1500, 2000, 3000, 5000, 7500, 10_000, 15_000, 20_000, 30_000, 50_000, 75_000, 100_000, 150_000, 200_000, 300_000, 500_000, 750_000, 1_000_000, 1_500_000, 2_000_000, 3_000_000, 4_000_000, 5_000_000};

	private static int distStep(int dist) {
		int best = 0;
		for (int i = 0; i < WP_DIST.length; i++) if (Math.abs((long) WP_DIST[i] - dist) < Math.abs((long) WP_DIST[best] - dist)) best = i;
		return best;
	}

	private void buildMap() {
		AuroraConfig c = AuroraConfig.get();
		header("minimap");
		HudElementConfigToggle();
		slider("minimap.size", 64, 192, 8, () -> c.minimapSize, v -> c.minimapSize = v, suffix(" px"));
		slider("minimap.range", 16, 192, 8, () -> c.minimapRange, v -> c.minimapRange = v, suffix(" m"));
		toggle("minimap.round", () -> c.minimapRound, v -> c.minimapRound = v);
		toggle("minimap.rotate", () -> c.minimapRotate, v -> c.minimapRotate = v);
		slider("minimap.opacity", 30, 100, 5, () -> c.minimapOpacity, v -> c.minimapOpacity = v, suffix(" %"));
		toggle("minimap.autozoom", () -> c.minimapAutoZoom, v -> c.minimapAutoZoom = v);
		toggle("minimap.cone", () -> c.minimapCone, v -> c.minimapCone = v);
		toggle("minimap.cardinals", () -> c.minimapCardinals, v -> c.minimapCardinals = v);
		header("minimap_layers");
		toggle("minimap.textures", () -> c.minimapTextures, v -> c.minimapTextures = v);
		toggle("minimap.night", () -> c.minimapNight, v -> c.minimapNight = v);
		toggle("minimap.caves", () -> c.minimapCaves, v -> c.minimapCaves = v);
		toggle("minimap.trail", () -> c.minimapTrail, v -> c.minimapTrail = v);
		toggle("minimap.contours", () -> c.minimapContours, v -> c.minimapContours = v);
		toggle("minimap.grid", () -> c.minimapGrid, v -> c.minimapGrid = v);
		toggle("minimap.slime", () -> c.minimapSlime, v -> c.minimapSlime = v);
		header("minimap_radar");
		toggle("minimap.waypoints", () -> c.minimapWaypoints, v -> c.minimapWaypoints = v);
		toggle("minimap.players", () -> c.minimapPlayers, v -> c.minimapPlayers = v);
		toggle("minimap.names", () -> c.minimapNames, v -> c.minimapNames = v);
		toggle("minimap.mobs", () -> c.minimapMobs, v -> c.minimapMobs = v);
		toggle("minimap.hostile", () -> c.minimapHostile, v -> c.minimapHostile = v);
		toggle("minimap.passive", () -> c.minimapPassive, v -> c.minimapPassive = v);
		toggle("minimap.items", () -> c.minimapItems, v -> c.minimapItems = v);
		add(new UiCycle<>(Tr.get("opt.minimap.icons"), MAP_ICONS, () -> c.minimapIcons, v -> {
			c.minimapIcons = v;
			changed();
		}, v -> Tr.get("minimap.icons." + v)), "minimap.icons");
		toggle("minimap.heights", () -> c.minimapHeights, v -> c.minimapHeights = v);
		header("minimap_info");
		toggle("minimap.coords", () -> c.minimapCoords, v -> c.minimapCoords = v);
		toggle("minimap.portal", () -> c.minimapPortal, v -> c.minimapPortal = v);
		toggle("minimap.biome", () -> c.minimapBiome, v -> c.minimapBiome = v);
		toggle("minimap.time", () -> c.minimapTime, v -> c.minimapTime = v);
		toggle("minimap.light", () -> c.minimapLight, v -> c.minimapLight = v);
		header("freecam");
		slider("freecam.speed", 1, 20, 1, () -> c.freecamSpeed, v -> c.freecamSpeed = v, suffix("x"));
		header("afk");
		UiButton afk = new UiButton(Tr.get("afk.start"), true, () -> {
			if (minecraft.player != null) {
				net.aurora.boost.compat.Compat.setScreen(minecraft, null);
				net.aurora.boost.feature.AfkMode.enter(minecraft);
			}
		});
		afk.id = "afk.start";
		widgets.add(afk);
		slider("afkfps", 1, 20, 1, () -> c.afkFps, v -> c.afkFps = v, suffix(" FPS"));
		slider("afkauto", 0, 60, 5, () -> c.afkAutoMinutes, v -> c.afkAutoMinutes = v, suffix(" min"));
		toggle("afkmute", () -> c.afkMute, v -> c.afkMute = v);
		header("waypoints");
		toggle("waypointmarkers", () -> c.waypointMarkers, v -> c.waypointMarkers = v);
		slider("waypointdist", 0, WP_DIST.length - 1, 1, () -> distStep(c.waypointMaxDist), v -> c.waypointMaxDist = WP_DIST[v], v -> String.format(Tr.get("wp.number_locale").equals("de") ? java.util.Locale.GERMANY : java.util.Locale.US, "%,d m", WP_DIST[v]));
		slider("waypointscale", 50, 200, 10, () -> c.waypointScale, v -> c.waypointScale = v, suffix(" %"));
		toggle("waypointbeam", () -> c.waypointBeam, v -> c.waypointBeam = v);
		toggle("waypointdistance", () -> c.waypointDistance, v -> c.waypointDistance = v);
		toggle("waypointoutline", () -> c.waypointOutlineOccluded, v -> c.waypointOutlineOccluded = v);
		toggle("shulkerpreview", () -> c.shulkerPreview, v -> c.shulkerPreview = v);
		toggle("autorelog", () -> c.autoRelog, v -> c.autoRelog = v);
		toggle("deathwaypoint", () -> c.deathWaypoint, v -> c.deathWaypoint = v);
		UiButton manage = new UiButton(Tr.get("map.manage"), true, () -> net.aurora.boost.compat.Compat.setScreen(minecraft, new net.aurora.boost.map.WaypointScreen(this)));
		manage.id = "map.manage";
		UiButton here = new UiButton(Tr.get("map.add_here"), false, () -> {
			if (minecraft.player != null) net.aurora.boost.map.Waypoints.addHere(minecraft, null);
		});
		here.id = "map.add";
		widgets.add(new UiRow(manage, here));
		widgets.add(new UiLabel(() -> Tr.get("map.hint"), Theme.TEXT_DIM, false));
	}

	private void HudElementConfigToggle() {
		var cfg = HudManager.ELEMENTS.stream().filter(e -> e.id.equals("minimap")).findFirst().orElseThrow().config();
		UiToggle t = new UiToggle(Tr.get("opt.minimap"), () -> cfg.enabled, v -> {
			cfg.enabled = v;
			changed();
		});
		t.id = "map.enabled";
		widgets.add(t);
	}

	private void buildCrosshair() {
		AuroraConfig c = AuroraConfig.get();
		header("crosshair");
		UiButton xh = new UiButton(Tr.get("crosshair.open"), true, () -> Compat.setScreen(minecraft, new CrosshairScreen(this)));
		xh.id = "crosshair.open";
		widgets.add(xh);
		toggle("crosshair", () -> c.crosshairCustom, v -> c.crosshairCustom = v);
		widgets.add(new UiLabel(() -> Tr.get("crosshair.hint"), Theme.TEXT_DIM, false));
	}

	private void buildCosmetics() {
		AuroraConfig c = AuroraConfig.get();
		var C = net.aurora.boost.feature.Cosmetics.class;
		header("cosmetics");
		UiButton plusStyle = new UiButton("\u2726 " + Tr.get("plus.open"), true, () -> Compat.setScreen(minecraft, new PlusStyleScreen(this)));
		plusStyle.id = "cosmetics.plus";
		widgets.add(plusStyle.full());
		widgets.add(new UiLabel(() -> Tr.get(net.aurora.boost.feature.Cosmetics.plus() ? "plus.active" : "plus.badges_locked"), Theme.TEXT_DIM, false));
		widgets.add(new UiGallery(Tr.get("opt.cos.cape"), net.aurora.boost.feature.Cosmetics.mine("cape", net.aurora.boost.feature.Cosmetics.CAPES), () -> net.aurora.boost.feature.Cosmetics.self().cape(), v -> {
			c.cosCape = v;
			changed();
		}, v -> Tr.get("cos.cape." + (v.isEmpty() ? "none" : v)), v -> v.isEmpty() ? null : net.aurora.boost.feature.CosmeticIcons.get("cape", v), null).tall());
		widgets.add(new UiGallery(Tr.get("opt.cos.title"), net.aurora.boost.feature.Cosmetics.mine("title", net.aurora.boost.feature.Cosmetics.TITLES), () -> net.aurora.boost.feature.Cosmetics.self().title(), v -> {
			c.cosTitle = v;
			changed();
		}, v -> Tr.get("cos.title." + (v.isEmpty() ? "none" : v)), null, (g, font, id, x, y, size, t) -> {
			if (id.isEmpty()) { g.text(font, "\u2014", x + size / 2 - 3, y + size / 2 - 4, Theme.TEXT_DIM, false); return; }
			Component badge = net.aurora.boost.social.Social.badge(id);
			int bw = font.width(badge);
			g.text(font, badge, x + (size - bw) / 2, y + size / 2 - 4, 0xFFFFFFFF, false);
		}));
		widgets.add(new UiGallery(Tr.get("opt.cos.color"), net.aurora.boost.feature.Cosmetics.mine("color", net.aurora.boost.feature.Cosmetics.COLORS), () -> net.aurora.boost.feature.Cosmetics.self().color(), v -> {
			c.cosColor = v;
			changed();
		}, v -> Tr.get("cos.color." + (v.isEmpty() ? "none" : v)), null, (g, font, id, x, y, size, t) -> {
			if (id.isEmpty()) { g.text(font, "\u2014", x + size / 2 - 3, y + size / 2 - 4, Theme.TEXT_DIM, false); return; }
			if ("custom".equals(id)) {
				var ex = net.aurora.boost.feature.Cosmetics.self().extra();
				for (int i = 0; i < 24; i++) g.fill(x + 8 + i, y + 8, x + 9 + i, y + size - 8, 0xFF000000 | net.aurora.boost.feature.Cosmetics.custom(ex, i / 2, t / 20.0));
			} else if (net.aurora.boost.feature.Cosmetics.isGradient(id)) {
				for (int i = 0; i < 24; i++) g.fill(x + 8 + i, y + 8, x + 9 + i, y + size - 8, 0xFF000000 | net.aurora.boost.feature.Cosmetics.gradient(id, i / 2, t / 20.0));
			} else {
				g.fill(x + 8, y + 8, x + size - 8, y + size - 8, 0xFF000000 | Math.max(0, net.aurora.boost.feature.Cosmetics.rgb(id)));
			}
		}));
		widgets.add(new UiGallery(Tr.get("opt.cos.wing3"), net.aurora.boost.feature.Cosmetics.mine("wing3", net.aurora.boost.feature.Cosmetics.WING3), () -> net.aurora.boost.feature.Cosmetics.self().wing3(), v -> {
			c.cosWing3 = v;
			changed();
		}, v -> Tr.get("cos.wing3." + (v.isEmpty() ? "none" : v)), v -> v.isEmpty() ? null : net.aurora.boost.feature.CosmeticIcons.get("wing3", v), null));
		widgets.add(new UiGallery(Tr.get("opt.cos.hat"), net.aurora.boost.feature.Cosmetics.mine("hat", net.aurora.boost.feature.Cosmetics.HATS), () -> net.aurora.boost.feature.Cosmetics.self().hat(), v -> {
			c.cosHat = v;
			changed();
		}, v -> Tr.get("cos.hat." + (v.isEmpty() ? "none" : v)), v -> v.isEmpty() ? null : net.aurora.boost.feature.CosmeticIcons.get("hat", v), null));
		for (String[] e : new String[][] {{"pet", "cosPet"}, {"aura", "cosAura"}, {"back", "cosBack"}, {"face", "cosFace"}}) {
			String kind = e[0];
			widgets.add(new UiGallery(Tr.get("opt.cos." + kind), net.aurora.boost.feature.Cosmetics.mine(kind, net.aurora.boost.feature.CosmeticModels.ids(kind)), () -> switch (kind) {
				case "pet" -> net.aurora.boost.feature.Cosmetics.self().pet();
				case "aura" -> net.aurora.boost.feature.Cosmetics.self().aura();
				case "back" -> net.aurora.boost.feature.Cosmetics.self().back();
				default -> net.aurora.boost.feature.Cosmetics.self().face();
			}, v -> {
				switch (kind) {
					case "pet" -> c.cosPet = v;
					case "aura" -> c.cosAura = v;
					case "back" -> c.cosBack = v;
					default -> c.cosFace = v;
				}
				changed();
			}, v -> Tr.get("cos." + kind + "." + (v.isEmpty() ? "none" : v)), v -> v.isEmpty() ? null : net.aurora.boost.feature.CosmeticIcons.get(kind, v), null));
		}
		widgets.add(new UiCycle<>(Tr.get("opt.cos.wings"), net.aurora.boost.feature.Cosmetics.mine("wings", net.aurora.boost.feature.Cosmetics.WINGS), () -> net.aurora.boost.feature.Cosmetics.self().wings(), v -> {
			c.cosWings = v;
			changed();
		}, v -> Tr.get("cos.wings." + (v.isEmpty() ? "none" : v))));
		widgets.add(new UiCycle<>(Tr.get("opt.cos.halo"), net.aurora.boost.feature.Cosmetics.mine("halo", net.aurora.boost.feature.Cosmetics.HALOS), () -> net.aurora.boost.feature.Cosmetics.self().halo(), v -> {
			c.cosHalo = v;
			changed();
		}, v -> Tr.get("cos.halo." + (v.isEmpty() ? "none" : v))));
		widgets.add(new UiCycle<>(Tr.get("opt.cos.trail"), net.aurora.boost.feature.Cosmetics.mine("trail", net.aurora.boost.feature.Cosmetics.TRAILS), () -> net.aurora.boost.feature.Cosmetics.self().trail(), v -> {
			c.cosTrail = v;
			changed();
		}, v -> Tr.get("cos.trail." + (v.isEmpty() ? "none" : v))));
		slider("phoenixflap", 0, net.aurora.boost.feature.Cosmetics.FLAP_MAX, 5, () -> c.cosFlap, v -> c.cosFlap = v, v -> v + " %");
		toggle("elytracosmetics", () -> c.elytraCosmetics, v -> c.elytraCosmetics = v);
		widgets.add(new UiLabel(() -> Tr.get("cos.hint"), Theme.TEXT_DIM, false));
	}

	private void buildMods() {
		header("hotload");
		UiButton hl = new UiButton(Tr.get("hot.open"), true, () -> Compat.setScreen(minecraft, new HotLoadScreen(this)));
		hl.id = "hotload.open";
		widgets.add(hl);
		widgets.add(new UiLabel(() -> net.aurora.boost.feature.HotLoad.loaded().isEmpty() ? Tr.get("hot.menu_hint") : Tr.get("hot.session", net.aurora.boost.feature.HotLoad.loaded().size()), Theme.TEXT_DIM, false));
		header("modconfigs");
		widgets.add(new UiLabel(() -> Tr.get("video.mods_hint"), Theme.TEXT_DIM, false));
		for (ModConfigs.ModRow r : ModConfigs.rows()) {
			UiLabel name = new UiLabel(() -> r.name(), r.editable() ? Theme.TEXT : Theme.TEXT_DIM, false);
			UiButton edit = new UiButton(Tr.get("video.edit"), r.editable(), () -> {
				if (r.screen() != null) ModConfigs.open(minecraft, r.screen(), this);
				else if (r.file() != null && ConfigEdit.supported(r.file())) Compat.setScreen(minecraft, new ConfigEditScreen(this, r.name(), r.file()));
				else if (r.file() != null) net.aurora.boost.compat.Compat.openPath(r.file());
			}).enabledWhen(r::editable);
			edit.id = "mods." + r.id();
			if (!r.editable()) edit.tooltip(Tr.get("video.noconfig"));
			else if (r.screen() == null) edit.tooltip(Tr.get("video.fileconfig"));
			widgets.add(new UiRow(name, edit).weights(4, 2));
		}
		widgets.add(new UiLabel(() -> Tr.get("mods.hint"), Theme.TEXT_DIM, false));
		header("settingsprofiles");
		UiButton sp = new UiButton(Tr.get("sp.open"), true, () -> Compat.setScreen(minecraft, new SettingsProfileScreen(this)));
		sp.id = "settingsprofiles.open";
		widgets.add(sp);
		widgets.add(new UiLabel(() -> Tr.get("sp.hint"), Theme.TEXT_DIM, false));
	}

	private void buildFriends() {
		AuroraConfig c = AuroraConfig.get();
		socialVersion = Social.version();
		header("social");
		toggle("social", () -> c.socialEnabled, v -> c.socialEnabled = v);
		toggle("badge", () -> c.showAuroraBadge, v -> c.showAuroraBadge = v);
		toggle("friendspanel", () -> c.titleFriendsPanel, v -> c.titleFriendsPanel = v);
		widgets.add(new UiLabel(() -> {
			String st = Social.status();
			String key = "online".equals(st) ? "social.status.online" : "connecting".equals(st) ? "social.status.connecting" : "error".equals(st) ? "social.status.error" : "social.status.offline";
			String extra = "error".equals(st) ? " (" + Social.error() + ")" : "online".equals(st) && !Social.verified() ? " " + Tr.get("social.unverified") : "";
			return Tr.get(key) + extra;
		}, Social.online() ? 0xFF7EE787 : Theme.TEXT_DIM, false));

		header("host");
		if (minecraft.getSingleplayerServer() == null) {
			widgets.add(new UiLabel(() -> Tr.get("host.only_single"), Theme.TEXT_DIM, false));
		} else {
			if (Social.hosting()) {
				UiButton access = new UiButton(() -> Tr.get("host.access", Social.allowedCount()), true, () -> Compat.setScreen(minecraft, new HostScreen(this)));
				access.id = "friends.access";
				access.full();
				widgets.add(access);
			}
			UiButton host = new UiButton(() -> Social.hosting() ? Tr.get("host.stop") : Tr.get("host.start"), !Social.hosting(), () -> {
				if (Social.hosting()) {
					Social.stopHosting(minecraft);
					socialVersion = -1;
				} else {
					Compat.setScreen(minecraft, new HostScreen(this));
				}
			});
			host.id = "friends.host";
			host.full();
			widgets.add(host);
			widgets.add(new UiLabel(() -> Social.hosting() ? Tr.get("host.open") : Tr.get("host.hint"), Theme.TEXT_DIM, false));
		}

		if (!Social.incoming().isEmpty()) {
			header("requests");
			for (String n : Social.incoming()) {
				UiButton accept = new UiButton("+ " + n, true, () -> Social.friendOp("accept", n));
				UiButton decline = new UiButton(Tr.get("friends.decline"), false, () -> Social.friendOp("decline", n));
				widgets.add(new UiRow(accept, decline));
			}
		}

		header("friends");
		if (Social.friends().isEmpty()) widgets.add(new UiLabel(() -> Tr.get("friends.none"), Theme.TEXT_DIM, false));
		for (Social.Friend f : Social.friends()) {
			String activity = f.hosting() ? Tr.get("friends.hosting", f.world(), f.players(), f.max())
				: f.ingame() ? (f.server() != null ? Tr.get("friends.on", f.server()) : Tr.get("friends.ingame"))
				: f.online() ? Tr.get("friends.launcher") : Tr.get("friends.offline");
			String line = "● " + f.name() + "  " + activity;
			int color = f.hosting() ? Theme.CYAN : f.online() ? 0xFF7EE787 : Theme.TEXT_DIM;
			UiButton remove = new UiButton("x", false, () -> Social.friendOp("remove", f.name()));
			UiLabel label = new UiLabel(() -> line, color, false);
			if (f.hosting() || (f.ingame() && f.server() != null)) {
				UiButton join = new UiButton(Tr.get("friends.join"), true, () -> {
					if (f.hosting()) Social.join(minecraft, f.name(), this);
					else Social.joinServer(minecraft, f.server(), this);
				});
				join.id = "friends.join." + f.name();
				widgets.add(new UiRow(label, join, remove).weights(5, 2, 1));
			} else {
				widgets.add(new UiRow(label, remove).weights(5, 1));
			}
		}

		java.util.List<String> nearby = Social.auroraNearby();
		nearby.removeIf(n -> Social.friends().stream().anyMatch(f -> f.name().equalsIgnoreCase(n)) || Social.outgoing().stream().anyMatch(o -> o.equalsIgnoreCase(n)));
		if (!nearby.isEmpty()) {
			header("nearby");
			for (String n : nearby) {
				UiButton add = new UiButton(Tr.get("friends.add", n), false, () -> Social.friendOp("add", n));
				add.full();
				widgets.add(add);
			}
		}
		if (!Social.outgoing().isEmpty()) {
			widgets.add(new UiLabel(() -> Tr.get("friends.pending", String.join(", ", Social.outgoing())), Theme.TEXT_DIM, false));
		}
		widgets.add(new UiLabel(() -> Tr.get("friends.launcher_hint"), Theme.TEXT_DIM, false));
	}

	private void buildAbout() {
		UiWidget spacer = new UiLabel("");
		spacer.h = 70;
		widgets.add(spacer);
		widgets.add(new UiLabel(() -> "Aurora Boost v" + AuroraBoost.VERSION, net.aurora.boost.util.Theme.TEXT, true));
		widgets.add(new UiLabel(() -> Tr.get("about.for", "26.3"), Theme.TEXT_DIM, true));
		if (AuroraBoost.launchedByAurora()) {
			widgets.add(new UiLabel(() -> "✦ " + Tr.get("about.launcher"), Theme.CYAN, true));
		}
		widgets.add(new UiLabel(""));
		widgets.add(new UiLabel(() -> Tr.get("about.credits"), Theme.TEXT, true));
		widgets.add(new UiLabel(() -> Tr.get("about.license"), Theme.TEXT_DIM, true));
		widgets.add(new UiLabel(() -> Tr.get("about.disclaimer"), Theme.WARN, true));
		widgets.add(new UiLabel(""));
		UiButton config = new UiButton(Tr.get("about.config"), false, () -> net.aurora.boost.compat.Compat.openPath(FabricLoader.getInstance().getConfigDir()));
		config.id = "about.config";
		UiButton edit = new UiButton(Tr.get("hud.edit"), true, () -> net.aurora.boost.compat.Compat.setScreen(minecraft, new HudEditScreen(this)));
		edit.id = "about.hud.edit";
		widgets.add(new UiRow(config, edit));
	}

	private void screenButton(String key, java.util.function.Supplier<Screen> screen) {
		UiButton b = new UiButton(Tr.get("open." + key), false, () -> Compat.setScreen(minecraft, screen.get()));
		b.id = "open." + key;
		widgets.add(b.full());
	}

	private void header(String key) {
		widgets.add(new UiHeader(Tr.get("section." + key)));
	}

	private void add(UiWidget w, String key) {
		String tip = "aurora_boost.opt." + key + ".tip";
		if (net.minecraft.locale.Language.getInstance().has(tip)) w.tooltip(net.minecraft.client.resources.language.I18n.get(tip));
		w.id = key;
		widgets.add(w);
	}

	private void toggle(String key, java.util.function.BooleanSupplier get, java.util.function.Consumer<Boolean> set) {
		add(new UiToggle(Tr.get("opt." + key), get, v -> {
			set.accept(v);
			changed();
		}), key);
	}

	private void slider(String key, int min, int max, int step, java.util.function.IntSupplier get, java.util.function.IntConsumer set, IntFunction<String> fmt) {
		add(new UiSlider(Tr.get("opt." + key), min, max, step, get, v -> {
			set.accept(v);
			changed();
		}, fmt), key);
	}

	private void layout() {
		if (Theme.clean) {
			layoutClean();
			return;
		}
		int x0 = px + 10;
		int innerW = pw - 20 - 6;
		int gap = 6;
		int colW = (innerW - gap) / 2;
		int y = contentTop + 2;
		int col = 0;
		int rowH = 0;
		for (UiWidget w : widgets) {
			if (w.fullWidth) {
				if (col != 0) {
					y += rowH + 4;
					col = 0;
					rowH = 0;
				}
				w.x = x0;
				w.y = y;
				w.w = innerW;
				w.layoutHint();
				y += w.h + 4;
			} else {
				w.x = x0 + col * (colW + gap);
				w.y = y;
				w.w = col == 0 ? colW : innerW - colW - gap;
				rowH = Math.max(rowH, w.h);
				col++;
				if (col == 2) {
					col = 0;
					y += rowH + 4;
					rowH = 0;
				}
			}
		}
		if (col != 0) y += rowH + 4;
		contentHeight = y - contentTop;
		clampScroll();
	}

	private void layoutClean() {
		cards.clear();
		int gap = 8;
		int inX = contentX + 5, inW = contentW - 10;
		int colW = (inW - gap) / 2;
		int rowH = 26;
		int y = contentTop + 1;
		int cardTop = -1;
		int col = 0;
		for (UiWidget w : widgets) {
			if (w instanceof UiHeader) {
				if (col != 0) y += rowH + 2;
				col = 0;
				if (cardTop >= 0) {
					cards.add(new int[] {cardTop, y + 3});
					y += 10;
				}
				w.x = contentX;
				w.y = y;
				w.w = contentW;
				w.h = 16;
				y += 19;
				cardTop = -1;
				continue;
			}
			if (cardTop < 0) {
				cardTop = y;
				y += 5;
			}
			if (w.fullWidth) {
				if (col != 0) y += rowH + 2;
				col = 0;
				w.x = inX;
				w.y = y;
				w.w = inW;
				if (w instanceof UiCycle<?>) w.h = rowH;
				w.layoutHint();
				y += w.h + 3;
			} else {
				w.x = inX + col * (colW + gap);
				w.y = y;
				w.w = colW;
				w.h = rowH;
				if (++col == 2) {
					col = 0;
					y += rowH + 2;
				}
			}
		}
		if (col != 0) y += rowH + 2;
		if (cardTop >= 0) {
			cards.add(new int[] {cardTop, y + 3});
			y += 8;
		}
		contentHeight = y - contentTop;
		clampScroll();
	}

	private void clampScroll() {
		int max = Math.max(0, contentHeight - (contentBottom - contentTop));
		scroll = Math.max(0, Math.min(max, scroll));
	}


	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx0, int my0, float a) {
		withUi(g, () -> renderUi(g, (int) (mx0 / ui), (int) (my0 / ui), a));
	}

	private void renderUi(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		if (tab == Tab.FRIENDS && socialVersion != Social.version()) build();
		net.aurora.boost.SelfTest.menuFrames++;
		if (Theme.clean) drawCleanFrame(g, mouseX, mouseY, a);
		else drawAuroraFrame(g, mouseX, mouseY);

		int my = mouseY + (int) scroll;
		boolean inContent = mouseY >= contentTop && mouseY < contentBottom;
		g.enableScissor(px + 4, contentTop, px + pw - 4, contentBottom);
		g.pose().pushMatrix();
		double px1 = minecraft.getWindow().getGuiScale();
		g.pose().translate(0, Theme.clean ? (float) (-Math.round(scroll * px1) / px1) : (float) -scroll);
		if (Theme.clean) drawCards(g);
		if (tab == Tab.ABOUT && query.isBlank()) {
			int size = 64;
			if (Theme.clean) Glass.logo(g, contentX + contentW / 2F - size / 2F, contentTop + 10, size);
			else g.blit(net.aurora.boost.compat.Compat.GUI_TEXTURED, LOGO, px + pw / 2 - size / 2, contentTop + 4, 0, 0, size, size, 64, 64, 64, 64);
		}
		String tooltip = null;
		for (UiWidget w : widgets) {
			if (w.y + w.h < contentTop + scroll || w.y > contentBottom + scroll) continue;
			w.render(g, font, inContent ? mouseX : -1, inContent ? my : -1, a);
			if (inContent && w.hovered(mouseX, my)) tooltip = w instanceof UiRow r ? r.tooltipAt(mouseX, my) : w.tooltip();
		}
		g.pose().popMatrix();
		g.disableScissor();

		int viewH = contentBottom - contentTop;
		if (Theme.clean && contentHeight > viewH) {
			int barH = Math.max(20, viewH * viewH / contentHeight);
			float barY = contentTop + (float) ((viewH - barH) * (scroll / (contentHeight - viewH)));
			Glass.fill(g, px + pw - 10, barY, px + pw - 7, barY + barH, 1.5F, net.aurora.boost.util.Theme.ink(0x60));
		} else if (contentHeight > viewH) {
			int barH = Math.max(16, viewH * viewH / contentHeight);
			int barY = contentTop + (int) ((viewH - barH) * (scroll / (contentHeight - viewH)));
			g.fill(px + pw - 8, contentTop, px + pw - 6, contentBottom, net.aurora.boost.util.Theme.ink(0x40));
			g.fillGradient(px + pw - 8, barY, px + pw - 6, barY + barH, Theme.VIOLET, Theme.CYAN);
		}

		drawAccounts(g, mouseX, mouseY);
		lastTooltip = tooltip;
		if (tooltip != null && !tooltip.isEmpty()) {
			List<FormattedCharSequence> lines = font.split(Component.literal(tooltip), 220);
			if (Theme.clean) drawCleanTooltip(g, lines, mouseX, mouseY);
			else g.setTooltipForNextFrame(font, lines, mouseX, mouseY);
		}
	}

	private void drawCleanTooltip(GuiGraphicsExtractor g, List<FormattedCharSequence> lines, int mx, int my) {
		int w = 0;
		for (FormattedCharSequence l : lines) w = Math.max(w, font.width(l));
		w += 16;
		int h = lines.size() * 11 + 10;
		int x = Math.min(mx + 10, vw - w - 4);
		int y = my + 14 + h > vh ? my - h - 6 : my + 14;
		g.nextStratum();
		Glass.shadow(g, x, y, x + w, y + h, 7, 8, 0x90000814);
		Glass.tile(g, x, y, x + w, y + h, 7, Theme.frost ? 0xF6FFFFFF : Theme.mono ? 0xF6141414 : 0xF0131E33, 0.9F);
		for (int i = 0; i < lines.size(); i++) g.text(font, lines.get(i), x + 8, y + 6 + i * 11, Theme.TEXT, false);
	}

	private static boolean in(int[] r, double mx, double my) {
		return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
	}

	private void drawAuroraFrame(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		float fade = Math.min(1F, (System.currentTimeMillis() - openedAt) / 180F);
		Draw.rounded(g, px - 1, py - 1, px + pw + 1, py + ph + 1, Theme.withAlpha(Theme.VIOLET, 0.35F * fade));
		Draw.rounded(g, px, py, px + pw, py + ph, Theme.BG);
		Draw.accentBar(g, px + 1, py, px + pw - 1, py + 2, 1F);

		g.blit(net.aurora.boost.compat.Compat.GUI_TEXTURED, LOGO, px + 10, py + 8, 0, 0, 22, 22, 64, 64, 64, 64);
		g.text(font, "Aurora Boost", px + 38, py + 10, 0xFFFFFFFF, true);
		g.text(font, "v" + AuroraBoost.VERSION + (AuroraBoost.launchedByAurora() ? "  ·  Aurora Client" : ""), px + 38, py + 21, Theme.TEXT_DIM, false);
		String fps = minecraft.getFps() + " FPS";
		g.text(font, fps, px + pw - 10 - font.width(fps), py + 14, net.aurora.boost.hud.elements.FpsHud.color(minecraft.getFps()), false);

		int[] st = styleRect();
		boolean stHover = in(st, mouseX, mouseY);
		Draw.rounded(g, st[0], st[1], st[0] + st[2], st[1] + st[3], stHover ? 0xFF2E2E44 : 0xFF222234);
		g.text(font, Tr.get("style.button"), st[0] + 7, st[1] + 4, stHover ? 0xFFFFFFFF : Theme.CYAN, false);

		int tx = px + 10;
		int ty = py + 36;
		for (Tab t : Tab.values()) {
			String label = t.label();
			int tw = font.width(label) + tabPad();
			boolean sel = t == tab;
			boolean hover = mouseX >= tx && mouseX < tx + tw && mouseY >= ty && mouseY < ty + 14;
			if (sel) {
				Draw.rounded(g, tx, ty, tx + tw, ty + 14, 0xFF242438);
				Draw.accentBar(g, tx + 2, ty + 13, tx + tw - 2, ty + 14, 1F);
			} else if (hover) {
				Draw.rounded(g, tx, ty, tx + tw, ty + 14, 0xFF1C1C2C);
			}
			g.text(font, label, tx + tabPad() / 2, ty + 3, sel ? 0xFFFFFFFF : hover ? Theme.TEXT : Theme.TEXT_DIM, false);
			tx += tw + 2;
		}
		g.fill(px + 8, py + 51, px + pw - 8, py + 52, Theme.BORDER);
		drawHudButton(g, mouseX, mouseY);
	}

	private void drawCleanFrame(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		Glass.panel(g, px, py, px + pw, py + ph, 14);
		Glass.fill(g, px + 6, py + 6, px + SIDE_W, py + ph - 6, 10, 0x30000A1C);
		Glass.sheen(g, px + 6, py + 6, px + SIDE_W, py + ph - 6, 10, 0.35F);
		Glass.logo(g, px + 14, py + 13, 20);
		g.text(Fonts.bold(), "Aurora Boost", px + 40, py + 14, Theme.TEXT, false);
		g.text(Fonts.small(), "v" + AuroraBoost.VERSION, px + 40, py + 25, Theme.TEXT_DIM, false);
		g.enableScissor(px + 6, sideTop, px + SIDE_W, sideBottom);
		for (Tab t : Tab.values()) {
			int[] r = tabRect(t);
			if (r[1] + r[3] < sideTop || r[1] > sideBottom) continue;
			boolean sel = t == tab && query.isBlank();
			boolean hover = in(r, mouseX, mouseY) && mouseY >= sideTop && mouseY < sideBottom;
			float rad = Math.min(7, r[3] / 2F);
			if (sel) Glass.tile(g, r[0], r[1], r[0] + r[2], r[1] + r[3], rad, Theme.VIOLET, 0.8F);
			else if (hover) Glass.fill(g, r[0], r[1], r[0] + r[2], r[1] + r[3], rad, net.aurora.boost.util.Theme.ink(0x18));
			int ty = r[1] + (r[3] - 8) / 2;
			int col = sel ? net.aurora.boost.util.Theme.onAccent() : hover ? Theme.TEXT : Theme.TEXT_DIM;
			Fonts.icon(g, t.icon().text, r[0] + 12.5F, ty + 4, sel ? net.aurora.boost.util.Theme.onAccent() : hover ? Theme.CYAN : Theme.TEXT_DIM);
			g.text(sel ? Fonts.bold() : font, t.label(), r[0] + 24, ty, col, false);
		}
		g.disableScissor();
		int sideMax = Tab.values().length * tabH - (sideBottom - sideTop);
		if (sideMax > 0) {
			int barH = Math.max(14, (sideBottom - sideTop) * (sideBottom - sideTop) / (Tab.values().length * tabH));
			float barY = sideTop + (float) ((sideBottom - sideTop - barH) * (sideScroll / sideMax));
			Glass.fill(g, px + SIDE_W - 5, barY, px + SIDE_W - 3, barY + barH, 1F, Theme.ink(0x50));
			if (sideScroll < sideMax - 1) Glass.fill(g, px + 12, sideBottom - 1, px + SIDE_W - 6, sideBottom, 0.5F, Theme.ink(0x30));
		}
		drawHudButton(g, mouseX, mouseY);
		int[] st = styleRect();
		Glass.tile(g, st[0], st[1], st[0] + st[2], st[1] + st[3], st[3] / 2F, Theme.ink(0x16), 0.5F);
		boolean over = in(st, mouseX, mouseY), left = over && mouseX < st[0] + st[2] / 2;
		String name = Tr.get("style." + Theme.style);
		g.text(Fonts.bold(), name, st[0] + (st[2] - Fonts.bold().width(name)) / 2, st[1] + 6, Theme.TEXT, false);
		g.text(font, "‹", st[0] + 9, st[1] + 6, over && left ? Theme.TEXT : Theme.TEXT_DIM, false);
		g.text(font, "›", st[0] + st[2] - 13, st[1] + 6, over && !left ? Theme.TEXT : Theme.TEXT_DIM, false);
		int dots = Theme.ALL.size(), dx = st[0] + st[2] / 2 - (dots * 6 - 2) / 2;
		for (int i = 0; i < dots; i++) Glass.fill(g, dx + i * 6, st[1] + st[3] + 3, dx + i * 6 + 3, st[1] + st[3] + 6, 1.5F, Theme.ALL.get(i).equals(Theme.style) ? Theme.VIOLET : Theme.ink(0x40));

		g.text(Fonts.title(), query.isBlank() ? tab.label() : Tr.get("search"), contentX + 2, py + 17, Theme.TEXT, false);
		if (search != null) {
			net.aurora.boost.compat.Compat.render(search, g, mouseX, mouseY, a);
			Fonts.icon(g, Fonts.Icon.SEARCH.text, search.getX() - 2.5F, py + 20, Theme.TEXT_DIM);
			String fps = minecraft.getFps() + " FPS";
			int fw = font.width(fps) + 16, fx = search.getX() - 22 - fw;
			if (fx > contentX + 4 + Fonts.title().width(tab.label())) {
				Glass.tile(g, fx, py + 10, fx + fw, py + 30, 7, net.aurora.boost.util.Theme.ink(0x14), 0.45F);
				g.text(font, fps, fx + 8, py + 16, net.aurora.boost.hud.elements.FpsHud.color(minecraft.getFps()), false);
			}
		}
	}

	private void drawHudButton(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		int[] r = hudRect();
		boolean hover = in(r, mouseX, mouseY);
		String label = Tr.get("hud.edit");
		if (Theme.clean) {
			Glass.tile(g, r[0], r[1], r[0] + r[2], r[1] + r[3], r[3] / 2F, hover ? Theme.lerp(Theme.VIOLET, 0xFFFFFFFF, 0.14F) : Theme.VIOLET, 0.9F);
			Fonts.icon(g, Fonts.Icon.HUD.text, r[0] + 15, r[1] + r[3] / 2F, Theme.onAccent());
			g.text(Fonts.bold(), label, r[0] + 28, r[1] + (r[3] - 8) / 2, Theme.onAccent(), false);
		} else {
			Draw.rounded(g, r[0], r[1], r[0] + r[2], r[1] + r[3], hover ? Theme.CYAN : Theme.VIOLET);
			g.text(font, label, r[0] + 7, r[1] + 4, 0xFFFFFFFF, false);
		}
	}

	private void drawCards(GuiGraphicsExtractor g) {
		for (int[] c : cards) {
			if (c[1] < contentTop + scroll || c[0] > contentBottom + scroll) continue;
			Glass.tile(g, contentX, c[0], contentX + contentW, c[1], 10, net.aurora.boost.util.Theme.ink(0x14), 0.5F);
		}
	}


	@Override
	public boolean mouseClicked(MouseButtonEvent e0, boolean doubleClick) {
		MouseButtonEvent event = unscale(e0);
		double mx = event.x(), my = event.y();
		if (event.button() == UiWidget.LEFT && net.aurora.boost.feature.AccountSwitch.available()) {
			if (accOpen) {
				var list = net.aurora.boost.feature.AccountSwitch.accounts();
				for (int i = 0; i < list.size(); i++) {
					if (in(accItem(i), mx, my)) {
						net.aurora.boost.feature.AccountSwitch.switchTo(minecraft, list.get(i));
						accOpen = false;
						return true;
					}
				}
				boolean onButton = in(accRect(), mx, my);
				accOpen = false;
				if (onButton) return true;
			} else if (in(accRect(), mx, my)) {
				net.aurora.boost.feature.AccountSwitch.refresh();
				accOpen = true;
				return true;
			}
		}
		if (event.button() == UiWidget.LEFT && in(hudRect(), mx, my)) {
			AuroraConfig.saveNow();
			Compat.setScreen(minecraft, new HudEditScreen(this));
			return true;
		}
		if (event.button() == UiWidget.LEFT && in(styleRect(), mx, my)) {
			int[] st = styleRect();
			if (!Theme.clean) setStyle(Theme.CLEAN);
			else {
				int i = Theme.ALL.indexOf(Theme.style), n = Theme.ALL.size();
				setStyle(Theme.ALL.get(Math.floorMod(i + (mx < st[0] + st[2] / 2 ? -1 : 1), n)));
			}
			return true;
		}
		if (Theme.clean) {
			if (search != null && search.isFocused() && !search.isMouseOver(mx, my)) setFocused(null);
			if (event.button() == UiWidget.LEFT) {
				for (Tab t : Tab.values()) {
					if (!in(tabRect(t), mx, my) || my < sideTop || my >= sideBottom) continue;
					if (t != tab || !query.isBlank()) setTab(t);
					return true;
				}
			}
			return clickContent(mx, my, event.button()) || super.mouseClicked(event, doubleClick);
		}
		int tx = px + 10;
		int ty = py + 36;
		for (Tab t : Tab.values()) {
			int tw = font.width(t.label()) + tabPad();
			if (event.button() == UiWidget.LEFT && mx >= tx && mx < tx + tw && my >= ty && my < ty + 14) {
				if (t != tab) setTab(t);
				return true;
			}
			tx += tw + 2;
		}
		if (clickContent(mx, my, event.button())) return true;
		return super.mouseClicked(event, doubleClick);
	}

	private boolean clickContent(double mx, double my, int button) {
		if (my >= contentTop && my < contentBottom) {
			double cy = my + scroll;
			for (UiWidget w : List.copyOf(widgets)) {
				if (w.mouseClicked(mx, cy, button)) {
					active = w;
					return true;
				}
			}
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e0, double dx, double dy) {
		MouseButtonEvent event = unscale(e0);
		dx /= ui;
		dy /= ui;
		if (active != null) {
			active.mouseDragged(event.x(), event.y() + scroll);
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e0) {
		MouseButtonEvent event = unscale(e0);
		if (active != null) {
			active.mouseReleased();
			active = null;
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		x /= ui;
		y /= ui;
		if (Theme.clean && x < px + SIDE_W && y >= sideTop && y < sideBottom) {
			sideScroll -= scrollY * 20;
			clampSide();
			return true;
		}
		scroll -= scrollY * 18;
		clampScroll();
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (search != null && search.isFocused()) {
			if (event.isEscape()) {
				search.setValue("");
				setFocused(null);
				return true;
			}
			return super.keyPressed(event);
		}
		if (AuroraBoost.menuKey != null && AuroraBoost.menuKey.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		AuroraConfig.saveNow();
		minecraft.options.save();
		net.aurora.boost.compat.Compat.setScreen(minecraft, parent);
	}
}
