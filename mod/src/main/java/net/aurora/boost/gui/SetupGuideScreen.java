package net.aurora.boost.gui;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.ChatStyle;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.HudManager;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public final class SetupGuideScreen extends AuroraBaseScreen {
	private static final int STEPS = 5;
	private static final List<Integer> ACCENTS = List.of(-1, 0x2F7DFF, 0x8B5CF6, 0xEC4899, 0xEF4444, 0xF97316, 0xEAB308, 0x22C55E, 0x14B8A6);
	private static final List<String> ELEMENTS = List.of("fps", "ping", "coords", "cps", "keystrokes", "armor", "minimap", "status");

	private final @Nullable Screen parent;
	private final List<UiWidget> widgets = new ArrayList<>();
	private final UiButton back;
	private final UiButton next;
	private final UiButton skip;
	private final UiButton editor;
	private UiWidget active;
	private int step;
	private int px, py, pw, ph;

	public SetupGuideScreen(@Nullable Screen parent) {
		super(Component.literal("Aurora Setup"));
		this.parent = parent;
		back = new UiButton(Tr.get("setup.back"), false, () -> go(step - 1));
		next = new UiButton(() -> Tr.get(step == STEPS - 1 ? "setup.finish" : "setup.next"), true, () -> {
			if (step == STEPS - 1) finish();
			else go(step + 1);
		});
		skip = new UiButton(Tr.get("setup.skip"), false, this::finish);
		editor = new UiButton(Tr.get("hud.edit"), false, () -> {
			AuroraConfig.saveNow();
			net.aurora.boost.compat.Compat.setScreen(minecraft, new HudEditScreen(this));
		});
	}

	public void step(int s) {
		go(s);
	}

	private void go(int s) {
		step = Math.max(0, Math.min(STEPS - 1, s));
		build();
	}

	private void finish() {
		AuroraConfig.get().setupDone = true;
		AuroraConfig.saveNow();
		net.aurora.boost.compat.Compat.setScreen(minecraft, parent);
	}

	@Override
	protected void init() {
		fitUi(360, 310);
		pw = Math.min(360, vw - 20);
		ph = Math.min(310, vh - 20);
		px = (vw - pw) / 2;
		py = (vh - ph) / 2;
		skip.w = 80;
		back.w = 80;
		next.w = 96;
		skip.h = back.h = next.h = 20;
		skip.x = px + 14;
		back.x = px + pw - 14 - next.w - 6 - back.w;
		next.x = px + pw - 14 - next.w;
		skip.y = back.y = next.y = py + ph - 32;
		build();
	}

	private void build() {
		widgets.clear();
		AuroraConfig c = AuroraConfig.get();
		switch (step) {
			case 0 -> {
				widgets.add(new UiCycle<>(Tr.get("opt.guistyle"), Theme.ALL, () -> c.guiStyle, v -> {
					c.guiStyle = v;
					Theme.apply(v);
					AuroraConfig.markDirty();
				}, v -> Tr.get("style." + v)));
				List<Integer> accents = new ArrayList<>(ACCENTS);
				if (!accents.contains(c.accentRgb)) accents.add(c.accentRgb);
				widgets.add(new UiCycle<>(Tr.get("opt.accent"), accents, () -> c.accentRgb, v -> {
					c.accentRgb = v;
					Theme.apply(c.guiStyle);
					AuroraConfig.markDirty();
				}, v -> v < 0 ? Tr.get("accent.default") : ACCENTS.contains(v) ? Tr.get("accent." + ACCENTS.indexOf(v)) : String.format("#%06X", v)));
			}
			case 1 -> {
				widgets.add(new UiToggle(Tr.get("opt.hud.enabled"), () -> c.hudEnabled, v -> {
					c.hudEnabled = v;
					AuroraConfig.markDirty();
				}));
				widgets.add(new UiCycle<>(Tr.get("opt.hud.design"), List.of("airy", "classic"), () -> c.hudDesign, v -> {
					c.hudDesign = v;
					AuroraConfig.markDirty();
				}, v -> Tr.get("hud.design." + v)));
				widgets.add(new UiSlider(Tr.get("opt.hud.scale"), 40, 200, 5, () -> Math.round(c.hudScale * 100), v -> {
					c.hudScale = v / 100F;
					AuroraConfig.markDirty();
				}, v -> v + " %"));
				widgets.add(new UiToggle(Tr.get("opt.hud.autofit"), () -> c.hudAutoFit, v -> {
					c.hudAutoFit = v;
					AuroraConfig.markDirty();
				}));
				widgets.add(editor);
			}
			case 2 -> {
				for (HudElement e : HudManager.ELEMENTS) {
					if (!ELEMENTS.contains(e.id)) continue;
					widgets.add(new UiToggle(Tr.get(e.nameKey()), () -> e.config().enabled, v -> {
						e.config().enabled = v;
						AuroraConfig.markDirty();
					}));
				}
			}
			case 3 -> {
				widgets.add(new UiCycle<>(Tr.get("opt.chatstyle"), ChatStyle.STYLES, () -> c.chatStyle, v -> {
					c.chatStyle = v;
					AuroraConfig.markDirty();
				}, v -> Tr.get("chatstyle." + v)));
				widgets.add(new UiSlider(Tr.get("opt.chatopacity"), 0, 100, 5, () -> c.chatOpacity, v -> {
					c.chatOpacity = v;
					AuroraConfig.markDirty();
				}, v -> v + " %"));
				widgets.add(new UiToggle(Tr.get("opt.chatbar"), () -> c.chatAccentBar == 1, v -> {
					c.chatAccentBar = v ? 1 : 0;
					AuroraConfig.markDirty();
				}));
				widgets.add(new UiToggle(Tr.get("opt.chatstack"), () -> c.chatStack, v -> {
					c.chatStack = v;
					AuroraConfig.markDirty();
				}));
			}
			default -> {
				widgets.add(new UiToggle(Tr.get("opt.shottoast"), () -> c.screenshotToast, v -> {
					c.screenshotToast = v;
					AuroraConfig.markDirty();
				}));
				widgets.add(new UiToggle(Tr.get("opt.minimap"), () -> minimap().enabled, v -> {
					minimap().enabled = v;
					AuroraConfig.markDirty();
				}));
			}
		}
		int n = widgets.size();
		boolean two = n > 5 && pw >= 300;
		int cols = two ? 2 : 1;
		int rows = (n + cols - 1) / cols;
		int avail = py + ph - 52 - (py + 78);
		int rowH = Math.max(20, Math.min(28, avail / Math.max(1, rows)));
		int gap = 8;
		int cw = (pw - 36 - (cols - 1) * gap) / cols;
		for (int i = 0; i < n; i++) {
			UiWidget w = widgets.get(i);
			w.x = px + 18 + (i % cols) * (cw + gap);
			w.w = cw;
			w.h = rowH - 4;
			w.y = py + 78 + (i / cols) * rowH;
		}
	}

	private static AuroraConfig.HudElementConfig minimap() {
		return HudManager.ELEMENTS.stream().filter(e -> e.id.equals("minimap")).findFirst().orElseThrow().config();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx0, int my0, float a) {
		withUi(g, () -> renderUi(g, (int) (mx0 / ui), (int) (my0 / ui), a));
	}

	private void renderUi(GuiGraphicsExtractor g, int mx, int my, float a) {
		if (Theme.clean) Glass.panel(g, px, py, px + pw, py + ph, 16);
		else {
			Draw.rounded(g, px - 1, py - 1, px + pw + 1, py + ph + 1, Theme.withAlpha(Theme.VIOLET, 0.4F));
			Draw.rounded(g, px, py, px + pw, py + ph, Theme.BG);
		}
		g.text(Fonts.title(), Tr.get("setup.title." + step), px + 18, py + 18, Theme.TEXT, false);
		List<net.minecraft.util.FormattedCharSequence> lines = font.split(Component.literal(Tr.get("setup.text." + step)), pw - 36);
		for (int i = 0; i < lines.size() && i < 3; i++) g.text(font, lines.get(i), px + 18, py + 40 + i * 11, Theme.TEXT_DIM, false);
		for (UiWidget w : widgets) w.render(g, font, mx, my, a);
		for (int i = 0; i < STEPS; i++) {
			int dx = px + pw / 2 - (STEPS * 10) / 2 + i * 10;
			int dy = py + ph - 46;
			if (Theme.clean) Glass.fill(g, dx, dy, dx + 6, dy + 6, 3, i == step ? Theme.VIOLET : Theme.ink(0x40));
			else g.fill(dx, dy, dx + 6, dy + 6, i == step ? Theme.VIOLET : 0xFF3A3A50);
		}
		skip.render(g, font, mx, my, a);
		if (step > 0) back.render(g, font, mx, my, a);
		next.render(g, font, mx, my, a);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e0, boolean doubleClick) {
		MouseButtonEvent event = unscale(e0);
		double mx = event.x(), my = event.y();
		if (skip.mouseClicked(mx, my, event.button()) || (step > 0 && back.mouseClicked(mx, my, event.button())) || next.mouseClicked(mx, my, event.button())) return true;
		for (UiWidget w : List.copyOf(widgets)) {
			if (w.mouseClicked(mx, my, event.button())) {
				active = w;
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e0, double dx, double dy) {
		MouseButtonEvent event = unscale(e0);
		if (active != null) {
			active.mouseDragged(event.x(), event.y());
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
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return true;
	}

	@Override
	public void onClose() {
		finish();
	}
}
