package net.aurora.boost.hud.elements;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.map.Waypoints;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class CompassBarHud extends HudElement {
	private static final int W = 200, H = 22;
	private static final float SPAN = 180F;

	public CompassBarHud() {
		super("compassbar", false, HudAnchor.TOP_LEFT, 150, 4);
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		return mc.player != null || preview;
	}

	@Override
	public int width() {
		return W;
	}

	@Override
	public int height() {
		return H;
	}

	private static float rel(float a, float heading) {
		return ((a - heading) % 360F + 540F) % 360F - 180F;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		TextHudElement.background(g, W, H);
		boolean shadow = AuroraConfig.get().hudTextShadow;
		float heading = mc.player == null ? 0F : ((net.minecraft.util.Mth.wrapDegrees(mc.player.getYRot()) + 180F) % 360F + 360F) % 360F;
		String[] names = Tr.get("compass").split(",");
		for (int d = 0; d < 360; d += 15) {
			float r = rel(d, heading);
			if (Math.abs(r) > SPAN / 2) continue;
			int x = Math.round(W / 2F + r / SPAN * (W - 12));
			float fade = 1F - Math.abs(r) / (SPAN / 2) * 0.75F;
			if (d % 45 == 0) {
				String n = names[d / 45 % 8];
				boolean main = d % 90 == 0;
				int col = Theme.withAlpha(d == 0 ? Theme.BAD : main ? Theme.TEXT : Theme.TEXT_DIM, fade);
				g.text(main ? Fonts.bold() : Fonts.hud(), n, x - Fonts.hud().width(n) / 2, 4, col, shadow);
			} else {
				g.fill(x, 6, x + 1, 10, Theme.withAlpha(Theme.TEXT_DIM, fade * 0.8F));
			}
		}
		if (mc.player != null) {
			for (Waypoints.Waypoint w : Waypoints.visibleHere(mc)) {
				double dx = w.x + 0.5 - mc.player.getX(), dz = w.z + 0.5 - mc.player.getZ();
				float bearing = (float) Math.toDegrees(Math.atan2(dx, -dz));
				float r = rel(bearing, heading);
				if (Math.abs(r) > SPAN / 2) continue;
				int x = Math.round(W / 2F + r / SPAN * (W - 12));
				float s = w.tracked ? 3F : 2F;
				Glass.fill(g, x - s, H - 8 - s, x + s, H - 8 + s, s, 0xFF000000 | (w.color & 0xFFFFFF));
				if (w.tracked) {
					String dist = Math.round(Math.sqrt(dx * dx + dz * dz)) + "m";
					g.text(Fonts.hud(), dist, Math.min(W - 2 - Fonts.hud().width(dist), Math.max(2, x + 5)), H - 12, Theme.TEXT_DIM, shadow);
				}
			}
		}
		g.fill(W / 2, 2, W / 2 + 1, H - 2, Theme.VIOLET);
	}
}
