package net.aurora.boost.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import net.aurora.boost.feature.AutoBoost;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ParticleStatus;
import org.jspecify.annotations.Nullable;

public final class VideoScreen extends AuroraBaseScreen {
	private final @Nullable Screen parent;
	private final List<UiWidget> widgets = new ArrayList<>();
	private final UiButton done;
	private @Nullable UiWidget active;
	private int px, py, pw, ph, top, bottom, contentH;
	private double scroll;

	public VideoScreen(@Nullable Screen parent) {
		super(Component.literal(Tr.get("video.title")));
		this.parent = parent;
		done = new UiButton(Tr.get("done"), true, this::onClose);
	}

	private static IntFunction<String> suffix(String s) {
		return v -> v + s;
	}

	private void add(UiWidget w, String key) {
		w.id = key;
		widgets.add(w);
	}

	private void toggle(String key, java.util.function.BooleanSupplier get, java.util.function.Consumer<Boolean> set) {
		add(new UiToggle(Tr.get("opt." + key), get, set), key);
	}

	private void slider(String key, int min, int max, int step, java.util.function.IntSupplier get, java.util.function.IntConsumer set, IntFunction<String> fmt) {
		add(new UiSlider(Tr.get("opt." + key), min, max, step, get, set, fmt), key);
	}

	private void build() {
		widgets.clear();
		Options o = minecraft.options;
		slider("renderdistance", 2, net.aurora.boost.compat.Compat.intMax(o.renderDistance(), 32), 1, () -> o.renderDistance().get(), v -> AutoBoost.setClamped(o.renderDistance(), v), suffix(" Chunks"));
		slider("simdistance", 5, net.aurora.boost.compat.Compat.intMax(o.simulationDistance(), 32), 1, () -> o.simulationDistance().get(), v -> AutoBoost.setClamped(o.simulationDistance(), v), suffix(" Chunks"));
		add(new UiCycle<>(Tr.get("opt.particles"), List.of(ParticleStatus.ALL, ParticleStatus.DECREASED, ParticleStatus.MINIMAL),
			() -> o.particles().get(), v -> o.particles().set(v), v -> Tr.get("particles." + v.name().toLowerCase(java.util.Locale.ROOT))), "particles");
		add(new UiCycle<>(Tr.get("opt.clouds"), List.of(CloudStatus.OFF, CloudStatus.FAST, CloudStatus.FANCY),
			() -> o.cloudStatus().get(), v -> o.cloudStatus().set(v), v -> Tr.get("clouds." + v.name().toLowerCase(java.util.Locale.ROOT))), "clouds");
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

	@Override
	protected void init() {
		fitUi(560, 340);
		pw = Math.min(560, vw - 24);
		ph = Math.min(340, vh - 24);
		px = (vw - pw) / 2;
		py = (vh - ph) / 2;
		top = py + 44;
		bottom = py + ph - 44;
		done.w = 120;
		done.h = 22;
		done.x = px + (pw - done.w) / 2;
		done.y = py + ph - 34;
		build();
		int gap = 8;
		int colW = (pw - 32 - gap) / 2;
		int rowH = 28;
		int y = top + 4;
		for (int i = 0; i < widgets.size(); i++) {
			UiWidget w = widgets.get(i);
			w.x = px + 16 + (i % 2) * (colW + gap);
			w.w = colW;
			w.h = rowH;
			w.y = y + (i / 2) * (rowH + 2);
		}
		contentH = (widgets.size() + 1) / 2 * (rowH + 2) + 8;
		clamp();
	}

	private void clamp() {
		scroll = Math.max(0, Math.min(Math.max(0, contentH - (bottom - top)), scroll));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx0, int my0, float a) {
		withUi(g, () -> renderUi(g, (int) (mx0 / ui), (int) (my0 / ui), a));
	}

	private void renderUi(GuiGraphicsExtractor g, int mx, int my, float a) {
		if (Theme.clean) Glass.panel(g, px, py, px + pw, py + ph, 14);
		else {
			Draw.rounded(g, px - 1, py - 1, px + pw + 1, py + ph + 1, Theme.withAlpha(Theme.VIOLET, 0.35F));
			Draw.rounded(g, px, py, px + pw, py + ph, Theme.BG);
		}
		g.text(Fonts.title(), Tr.get("video.title"), px + 18, py + 16, Theme.TEXT, false);
		g.enableScissor(px + 4, top, px + pw - 4, bottom);
		g.pose().pushMatrix();
		g.pose().translate(0, (float) -scroll);
		int cy = my + (int) scroll;
		boolean inside = my >= top && my < bottom;
		for (UiWidget w : widgets) {
			if (w.y + w.h < top + scroll || w.y > bottom + scroll) continue;
			w.render(g, font, inside ? mx : -1, inside ? cy : -1, a);
		}
		g.pose().popMatrix();
		g.disableScissor();
		if (contentH > bottom - top) {
			int viewH = bottom - top;
			int barH = Math.max(18, viewH * viewH / contentH);
			int barY = top + (int) ((viewH - barH) * (scroll / (contentH - viewH)));
			g.fill(px + pw - 10, barY, px + pw - 8, barY + barH, Theme.ink(0x60));
		}
		done.render(g, font, mx, my, a);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e0, boolean doubleClick) {
		MouseButtonEvent event = unscale(e0);
		double mx = event.x(), my = event.y();
		if (done.mouseClicked(mx, my, event.button())) return true;
		if (my >= top && my < bottom) {
			for (UiWidget w : List.copyOf(widgets)) {
				if (w.mouseClicked(mx, my + scroll, event.button())) {
					active = w;
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e0, double dx, double dy) {
		MouseButtonEvent event = unscale(e0);
		if (active != null) {
			active.mouseDragged(event.x(), event.y() + scroll);
			return true;
		}
		return super.mouseDragged(event, dx / ui, dy / ui);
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
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		scroll -= sy * 20;
		clamp();
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		minecraft.options.save();
		net.aurora.boost.compat.Compat.setScreen(minecraft, parent);
	}
}
