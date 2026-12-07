package net.aurora.boost.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.AutoBoost;
import net.aurora.boost.feature.Presets;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.HudManager;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.aurora.boost.compat.Compat;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Options;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.gfx.KeyEvent;
import net.aurora.boost.gfx.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.ParticleStatus;
import net.minecraft.util.FormattedCharSequence;

public final class AuroraScreen extends Screen {
	public static final ResourceLocation LOGO = new ResourceLocation(AuroraBoost.MOD_ID, "textures/gui/logo.png");

	public enum Tab {
		PERFORMANCE, HUD, COMFORT, MAP, CROSSHAIR, ABOUT;

		String label() {
			return Tr.get("tab." + name().toLowerCase(java.util.Locale.ROOT));
		}
	}

	private static Tab lastTab = Tab.PERFORMANCE;
	private final Screen parent;
	private final List<UiWidget> widgets = new ArrayList<>();
	private Tab tab;
	private int px, py, pw, ph;
	private int contentTop, contentBottom;
	private double scroll;
	private int contentHeight;
	private UiWidget active;
	private final long openedAt = System.currentTimeMillis();
	private String lastTooltip;

	public AuroraScreen(Screen parent) {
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
		build();
	}

	@Override
	protected void init() {
		pw = Math.min(500, width - 16);
		ph = Math.min(320, height - 16);
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		contentTop = py + 54;
		contentBottom = py + ph - 8;
		build();
	}


	public List<UiWidget> debugWidgets() {
		return widgets;
	}

	public double scroll() {
		return scroll;
	}

	public int contentTop() {
		return contentTop;
	}

	public int contentBottom() {
		return contentBottom;
	}

	public String lastTooltip() {
		return lastTooltip;
	}

	public int[] tabRect(Tab target) {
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
		switch (tab) {
			case PERFORMANCE -> buildPerformance();
			case HUD -> buildHud();
			case COMFORT -> buildComfort();
			case MAP -> buildMap();
			case CROSSHAIR -> buildCrosshair();
			case ABOUT -> buildAbout();
		}
		layout();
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

		header("world");
		add(new UiCycle<>(Tr.get("opt.clouds"), List.of(CloudStatus.OFF, CloudStatus.FAST, CloudStatus.FANCY),
			() -> o.cloudStatus().get(), v -> o.cloudStatus().set(v), v -> Tr.get("clouds." + v.name().toLowerCase(java.util.Locale.ROOT))), "clouds");
		slider("hurtcam", 0, 100, 5, () -> (int) Math.round(o.damageTiltStrength().get() * 100), v -> o.damageTiltStrength().set(v / 100.0), suffix(" %"));

		header("vanilla");
		slider("renderdistance", 2, maxOf(o.renderDistance()), 1, () -> o.renderDistance().get(), v -> AutoBoost.setClamped(o.renderDistance(), v), suffix(" Chunks"));
		slider("simdistance", 5, maxOf(o.simulationDistance()), 1, () -> o.simulationDistance().get(), v -> AutoBoost.setClamped(o.simulationDistance(), v), suffix(" Chunks"));
		add(new UiCycle<>(Tr.get("opt.particles"), List.of(ParticleStatus.ALL, ParticleStatus.DECREASED, ParticleStatus.MINIMAL),
			() -> o.particles().get(), v -> o.particles().set(v), v -> Tr.get("particles." + v.name().toLowerCase(java.util.Locale.ROOT))), "particles");
		slider("fpslimit.value", 10, 260, 10, () -> o.framerateLimit().get(), v -> o.framerateLimit().set(v), v -> v >= 260 ? Tr.get("unlimited") : v + " FPS");
		toggle("vsync", () -> o.enableVsync().get(), v -> o.enableVsync().set(v));
		toggle("shadows", () -> o.entityShadows().get(), v -> o.entityShadows().set(v));
		slider("fov", 30, 110, 1, () -> o.fov().get(), v -> o.fov().set(v), v -> v == 70 ? "Normal" : String.valueOf(v));
		slider("brightness", 0, 100, 5, () -> (int) Math.round(o.gamma().get() * 100), v -> o.gamma().set(v / 100.0), suffix(" %"));
		slider("guiscale", 0, 6, 1, () -> o.guiScale().get(), v -> o.guiScale().set(v), v -> v == 0 ? "Auto" : String.valueOf(v));
		toggle("fullscreen", () -> o.fullscreen().get(), v -> o.fullscreen().set(v));
		toggle("viewbobbing", () -> o.bobView().get(), v -> o.bobView().set(v));
		slider("biomeblend", 0, 7, 1, () -> o.biomeBlendRadius().get(), v -> o.biomeBlendRadius().set(v), v -> v + "");
		slider("mipmaps", 0, 4, 1, () -> o.mipmapLevels().get(), v -> o.mipmapLevels().set(v), v -> v + "");
		slider("entitydistance", 50, 500, 25, () -> (int) Math.round(o.entityDistanceScaling().get() * 100), v -> o.entityDistanceScaling().set(v / 100.0), suffix(" %"));
	}

	private static int maxOf(net.minecraft.client.OptionInstance<Integer> opt) {
		return net.aurora.boost.compat.Compat.intMax(opt, 32);
	}

	private UiWidget preset(Presets p) {
		UiButton b = new UiButton(Tr.get(p.key()), p == Presets.BALANCED, () -> {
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
		slider("hud.scale", 50, 200, 5, () -> Math.round(c.hudScale * 100), v -> c.hudScale = v / 100F, suffix(" %"));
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

	private void buildComfort() {
		AuroraConfig c = AuroraConfig.get();
		Options o = minecraft.options;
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

		header("social");
		toggle("social", () -> c.socialEnabled, v -> c.socialEnabled = v);
		toggle("diagnostic", () -> c.diagnosticMode, v -> c.diagnosticMode = v);

	}

	private void buildMap() {
		AuroraConfig c = AuroraConfig.get();
		header("minimap");
		HudElementConfigToggle();
		slider("minimap.size", 64, 192, 8, () -> c.minimapSize, v -> c.minimapSize = v, suffix(" px"));
		slider("minimap.range", 24, 128, 8, () -> c.minimapRange, v -> c.minimapRange = v, suffix(" m"));
		toggle("minimap.round", () -> c.minimapRound, v -> c.minimapRound = v);
		toggle("minimap.rotate", () -> c.minimapRotate, v -> c.minimapRotate = v);
		toggle("minimap.players", () -> c.minimapPlayers, v -> c.minimapPlayers = v);
		toggle("minimap.mobs", () -> c.minimapMobs, v -> c.minimapMobs = v);
		toggle("minimap.items", () -> c.minimapItems, v -> c.minimapItems = v);
		toggle("minimap.coords", () -> c.minimapCoords, v -> c.minimapCoords = v);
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




	private void buildAbout() {
		UiWidget spacer = new UiLabel("");
		spacer.h = 70;
		widgets.add(spacer);
		widgets.add(new UiLabel(() -> "Aurora Boost v" + AuroraBoost.VERSION, 0xFFFFFFFF, true));
		widgets.add(new UiLabel(() -> Tr.get("about.for", "26.3"), Theme.TEXT_DIM, true));
		if (AuroraBoost.launchedByAurora()) {
			widgets.add(new UiLabel(() -> "✦ " + Tr.get("about.launcher"), Theme.CYAN, true));
		}
		widgets.add(new UiLabel(""));
		widgets.add(new UiLabel(() -> Tr.get("about.credits"), Theme.TEXT, true));
		widgets.add(new UiLabel(() -> Tr.get("about.license"), Theme.TEXT_DIM, true));
		widgets.add(new UiLabel(() -> Tr.get("about.disclaimer"), Theme.WARN, true));
		widgets.add(new UiLabel(""));
		UiButton config = new UiButton(Tr.get("about.config"), false, () -> net.aurora.boost.compat.Compat.openPath(net.aurora.boost.Platform.configDir()));
		config.id = "about.config";
		UiButton edit = new UiButton(Tr.get("hud.edit"), true, () -> net.aurora.boost.compat.Compat.setScreen(minecraft, new HudEditScreen(this)));
		edit.id = "about.hud.edit";
		widgets.add(new UiRow(config, edit));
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

	private void clampScroll() {
		int max = Math.max(0, contentHeight - (contentBottom - contentTop));
		scroll = Math.max(0, Math.min(max, scroll));
	}


	@Override
	public void render(net.minecraft.client.gui.GuiGraphics gg, int mouseX, int mouseY, float a) {
		GuiGraphicsExtractor g = new GuiGraphicsExtractor(gg);
		float fade = Math.min(1F, (System.currentTimeMillis() - openedAt) / 180F);
		Draw.rounded(g, px - 1, py - 1, px + pw + 1, py + ph + 1, Theme.withAlpha(Theme.VIOLET, 0.35F * fade));
		Draw.rounded(g, px, py, px + pw, py + ph, Theme.BG);
		Draw.accentBar(g, px + 1, py, px + pw - 1, py + 2, 1F);

		g.blit(LOGO, px + 10, py + 8, 0, 0, 22, 22, 64, 64, 64, 64);
		g.text(font, "Aurora Boost", px + 38, py + 10, 0xFFFFFFFF, true);
		g.text(font, "v" + AuroraBoost.VERSION + (AuroraBoost.launchedByAurora() ? "  ·  Aurora Client" : ""), px + 38, py + 21, Theme.TEXT_DIM, false);
		String fps = minecraft.getFps() + " FPS";
		g.text(font, fps, px + pw - 10 - font.width(fps), py + 14, net.aurora.boost.hud.elements.FpsHud.color(minecraft.getFps()), false);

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

		int my = mouseY + (int) scroll;
		boolean inContent = mouseY >= contentTop && mouseY < contentBottom;
		g.enableScissor(px + 4, contentTop, px + pw - 4, contentBottom);
		g.pose().pushMatrix();
		g.pose().translate(0, (float) -scroll);
		if (tab == Tab.ABOUT) {
			int size = 64;
			g.blit(LOGO, px + pw / 2 - size / 2, contentTop + 4, 0, 0, size, size, 64, 64, 64, 64);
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
		if (contentHeight > viewH) {
			int barH = Math.max(16, viewH * viewH / contentHeight);
			int barY = contentTop + (int) ((viewH - barH) * (scroll / (contentHeight - viewH)));
			g.fill(px + pw - 8, contentTop, px + pw - 6, contentBottom, 0x40FFFFFF);
			g.fillGradient(px + pw - 8, barY, px + pw - 6, barY + barH, Theme.VIOLET, Theme.CYAN);
		}

		lastTooltip = tooltip;
		if (tooltip != null && !tooltip.isEmpty()) {
			List<FormattedCharSequence> lines = font.split(Component.literal(tooltip), 220);
			g.setTooltipForNextFrame(font, lines, mouseX, mouseY);
		}
	}


	@Override
	public boolean mouseClicked(double ex, double ey, int eb) {
		return aurora$clicked(new MouseButtonEvent(ex, ey, eb));
	}

	private boolean aurora$clicked(MouseButtonEvent event) {
		double mx = event.x(), my = event.y();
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
		if (my >= contentTop && my < contentBottom) {
			double cy = my + scroll;
			for (UiWidget w : widgets) {
				if (w.mouseClicked(mx, cy, event.button())) {
					active = w;
					return true;
				}
			}
		}
		return super.mouseClicked(event.x(), event.y(), event.button());
	}

	@Override
	public boolean mouseDragged(double ex, double ey, int eb, double dx, double dy) {
		return aurora$dragged(new MouseButtonEvent(ex, ey, eb), dx, dy);
	}

	private boolean aurora$dragged(MouseButtonEvent event, double dx, double dy) {
		if (active != null) {
			active.mouseDragged(event.x(), event.y() + scroll);
			return true;
		}
		return super.mouseDragged(event.x(), event.y(), event.button(), dx, dy);
	}

	@Override
	public boolean mouseReleased(double ex, double ey, int eb) {
		return aurora$released(new MouseButtonEvent(ex, ey, eb));
	}

	private boolean aurora$released(MouseButtonEvent event) {
		if (active != null) {
			active.mouseReleased();
			active = null;
			return true;
		}
		return super.mouseReleased(event.x(), event.y(), event.button());
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollY) {
		scroll -= scrollY * 18;
		clampScroll();
		return true;
	}

	@Override
	public boolean keyPressed(int ek, int escan, int emods) {
		return aurora$key(new KeyEvent(ek, escan, emods));
	}

	private boolean aurora$key(KeyEvent event) {
		if (AuroraBoost.menuKey != null && AuroraBoost.menuKey.matches(event.key(), event.scancode())) {
			onClose();
			return true;
		}
		return super.keyPressed(event.key(), event.scancode(), event.modifiers());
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
