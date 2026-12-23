package net.aurora.boost.hud;

import java.util.List;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.hud.elements.ArmorHud;
import net.aurora.boost.hud.elements.ClockHud;
import net.aurora.boost.hud.elements.CompassHud;
import net.aurora.boost.hud.elements.ComboHud;
import net.aurora.boost.hud.elements.ReachHud;
import net.aurora.boost.hud.elements.SpeedHud;
import net.aurora.boost.hud.elements.CoordsHud;
import net.aurora.boost.hud.elements.CpsHud;
import net.aurora.boost.hud.elements.EffectsHud;
import net.aurora.boost.hud.elements.FpsHud;
import net.aurora.boost.hud.elements.KeystrokesHud;
import net.aurora.boost.hud.elements.MemoryHud;
import net.aurora.boost.hud.elements.MinimapHud;
import net.aurora.boost.hud.elements.PingHud;
import net.aurora.boost.hud.elements.ServerHud;
import net.aurora.boost.hud.elements.StatusHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.aurora.boost.gfx.GuiGraphicsExtractor;

public final class HudManager {
	public static final List<HudElement> ELEMENTS = List.of(
		new FpsHud(), new PingHud(), new CoordsHud(), new CpsHud(), new StatusHud(), new net.aurora.boost.hud.elements.VoiceHud(), new net.aurora.boost.hud.elements.StreamHud(),
		new KeystrokesHud(), new ArmorHud(), new EffectsHud(),
		new MemoryHud(), new ClockHud(), new CompassHud(), new ComboHud(), new ReachHud(), new SpeedHud(), new ServerHud(), new MinimapHud(),
		new net.aurora.boost.hud.elements.NetGraphHud(), new net.aurora.boost.hud.elements.SessionHud(), new net.aurora.boost.hud.elements.CompassBarHud(), new net.aurora.boost.hud.elements.ItemCounterHud(), new net.aurora.boost.hud.elements.TargetHud(),
		new net.aurora.boost.hud.elements.HungerHud(),
		new net.aurora.boost.hud.elements.ElytraHud(), new net.aurora.boost.hud.elements.PickupHud(), new net.aurora.boost.hud.elements.WorldTimeHud(), new net.aurora.boost.hud.elements.TodoHud(), new net.aurora.boost.hud.elements.TimerHud(), new net.aurora.boost.hud.elements.ChatHud(), new net.aurora.boost.hud.elements.SprintHud(), new net.aurora.boost.hud.elements.PackHud(), new net.aurora.boost.hud.elements.DiscordHud(),
		new net.aurora.boost.hud.elements.BlockInfoHud(), new net.aurora.boost.hud.elements.CooldownHud(), new net.aurora.boost.hud.elements.XpHud()
	);

	private static long frames;

	private HudManager() {
	}

	private static float current = -1F;

	public static float currentScale() {
		return current > 0 ? current : AuroraConfig.get().hudScale;
	}

	public static float fit(int screenW, int screenH) {
		return Math.max(0.55F, Math.min(1F, Math.min(screenW / 480F, screenH / 270F)));
	}

	public static float scaleOf(HudElement e, int screenW, int screenH) {
		AuroraConfig cfg = AuroraConfig.get();
		if (!e.globalScale()) return e.config().scale;
		float s = cfg.hudScale * e.config().scale;
		if (cfg.hudAutoFit) s *= fit(screenW, screenH);
		return s;
	}

	public record Box(int x, int y, int w, int h, float scale) {
		public boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	public static Box box(HudElement e, int screenW, int screenH) {
		float s = scaleOf(e, screenW, screenH);
		current = s;
		AuroraConfig.HudElementConfig c = e.config();
		int w = Math.round(e.width() * s);
		int h = Math.round(e.height() * s);
		int x = c.anchor.right ? screenW - c.x - w : c.x;
		int y = c.anchor.bottom ? screenH - c.y - h : c.y;
		x = Math.max(0, Math.min(screenW - w, x));
		y = Math.max(0, Math.min(screenH - h, y));
		return new Box(x, y, w, h, s);
	}

	public static void drawElement(GuiGraphicsExtractor g, Minecraft mc, HudElement e, Box b) {
		float s = b.scale();
		current = s;
		g.pose().pushMatrix();
		g.pose().translate(b.x(), b.y());
		g.pose().scale(s, s);
		e.render(g, mc);
		g.pose().popMatrix();
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || net.aurora.boost.compat.Compat.screen(mc) instanceof net.aurora.boost.gui.AuroraPauseScreen) return;
		net.aurora.boost.feature.Crosshair.renderHud(g, mc);
		try {
			net.aurora.boost.feature.Alerts.render(g, mc);
			net.aurora.boost.map.SpawnOverlay.render(g, mc);
			if (!mc.getDebugOverlay().showDebugScreen()) net.aurora.boost.map.DamageNumbers.render(g, mc);
		} catch (RuntimeException ex) {
			net.aurora.boost.AuroraBoost.LOGGER.warn("Warnungen/Spawn-Overlay fehlgeschlagen: {}", ex.toString());
		}
		if (!AuroraConfig.get().hudEnabled || mc.getDebugOverlay().showDebugScreen()) {
			toast(g, mc);
			return;
		}
		int sw = g.guiWidth();
		int sh = g.guiHeight();
		for (HudElement e : ELEMENTS) {
			if (!e.config().enabled) continue;
			try {
				if (!e.prepare(mc, false)) continue;
				drawElement(g, mc, e, box(e, sw, sh));
			} catch (RuntimeException ex) {
				net.aurora.boost.AuroraBoost.LOGGER.warn("HUD-Element {} fehlgeschlagen: {}", e.id, ex.toString());
				e.config().enabled = false;
			}
		}
		try {
			net.aurora.boost.map.WaypointMarkers.render(g, mc);
		} catch (RuntimeException ex) {
			net.aurora.boost.AuroraBoost.LOGGER.warn("Wegpunkt-Marker fehlgeschlagen: {}", ex.toString());
		}
		toast(g, mc);
		frames++;
	}

	private static void toast(GuiGraphicsExtractor g, Minecraft mc) {
		try {
			net.aurora.boost.feature.ScreenshotToast.render(g, mc);
		} catch (RuntimeException ex) {
			net.aurora.boost.AuroraBoost.LOGGER.warn("Screenshot-Hinweis fehlgeschlagen: {}", ex.toString());
		}
	}

	public static long renderedFrames() {
		return frames;
	}
}
