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
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class HudManager {
	public static final List<HudElement> ELEMENTS = List.of(
		new FpsHud(), new PingHud(), new CoordsHud(), new CpsHud(), new StatusHud(), new net.aurora.boost.hud.elements.VoiceHud(), new net.aurora.boost.hud.elements.StreamHud(),
		new KeystrokesHud(), new ArmorHud(), new EffectsHud(),
		new MemoryHud(), new ClockHud(), new CompassHud(), new ComboHud(), new ReachHud(), new SpeedHud(), new ServerHud(), new MinimapHud(),
		new net.aurora.boost.hud.elements.NetGraphHud(), new net.aurora.boost.hud.elements.SessionHud(), new net.aurora.boost.hud.elements.CompassBarHud(), new net.aurora.boost.hud.elements.ItemCounterHud(), new net.aurora.boost.hud.elements.TargetHud(),
		new net.aurora.boost.hud.elements.HungerHud(),
		new net.aurora.boost.hud.elements.ElytraHud(), new net.aurora.boost.hud.elements.PickupHud(), new net.aurora.boost.hud.elements.WorldTimeHud(), new net.aurora.boost.hud.elements.TodoHud(), new net.aurora.boost.hud.elements.TimerHud()
	);

	private static long frames;

	private HudManager() {
	}

	public record Box(int x, int y, int w, int h) {
		public boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	public static Box box(HudElement e, int screenW, int screenH) {
		float s = AuroraConfig.get().hudScale;
		AuroraConfig.HudElementConfig c = e.config();
		int w = Math.round(e.width() * s);
		int h = Math.round(e.height() * s);
		int x = c.anchor.right ? screenW - c.x - w : c.x;
		int y = c.anchor.bottom ? screenH - c.y - h : c.y;
		x = Math.max(0, Math.min(screenW - w, x));
		y = Math.max(0, Math.min(screenH - h, y));
		return new Box(x, y, w, h);
	}

	public static void drawElement(GuiGraphicsExtractor g, Minecraft mc, HudElement e, Box b) {
		float s = AuroraConfig.get().hudScale;
		g.pose().pushMatrix();
		g.pose().translate(b.x(), b.y());
		g.pose().scale(s, s);
		e.render(g, mc);
		g.pose().popMatrix();
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		net.aurora.boost.feature.Crosshair.renderHud(g, mc);
		try {
			net.aurora.boost.feature.Alerts.render(g, mc);
			net.aurora.boost.map.SpawnOverlay.render(g, mc);
			if (!mc.debugEntries.isOverlayVisible()) net.aurora.boost.map.DamageNumbers.render(g, mc);
		} catch (RuntimeException ex) {
			net.aurora.boost.AuroraBoost.LOGGER.warn("Warnungen/Spawn-Overlay fehlgeschlagen: {}", ex.toString());
		}
		if (!AuroraConfig.get().hudEnabled) return;
		if (mc.debugEntries.isOverlayVisible()) return;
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
		frames++;
	}

	public static long renderedFrames() {
		return frames;
	}
}
