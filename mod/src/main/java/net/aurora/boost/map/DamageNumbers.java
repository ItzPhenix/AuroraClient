package net.aurora.boost.map;

import java.util.Locale;
import net.aurora.boost.feature.CombatWatch;
import net.aurora.boost.gui.Fonts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class DamageNumbers {
	private DamageNumbers() {
	}

	public static void render(GuiGraphicsExtractor g, Minecraft mc) {
		var list = CombatWatch.numbers();
		if (list.isEmpty() || mc.level == null) return;
		WaypointMarkers.Proj p = new WaypointMarkers.Proj(mc);
		Font f = Fonts.bold();
		float gui = 1F / (float) mc.getWindow().getGuiScale();
		long now = System.currentTimeMillis();
		for (CombatWatch.Number n : list) {
			float age = (now - n.born()) / (float) CombatWatch.NUMBER_MS;
			if (age >= 1) continue;
			double[] s = p.project(n.x(), n.y() + age * 0.7, n.z());
			if (s == null) continue;
			String text = Math.abs(n.amount() - Math.round(n.amount())) < 0.05F ? String.valueOf(Math.round(n.amount())) : String.format(Locale.ROOT, "%.1f", n.amount());
			int alpha = Math.max(16, Math.round(255 * Math.min(1F, (1 - age) * 2.5F)));
			int rgb = n.kill() ? 0xF87171 : n.amount() >= 8 ? 0xFB923C : 0xFDE68A;
			float scale = (n.kill() ? 2.1F : 1.6F) * (1 + Math.max(0, 0.18F - age) * 2);
			g.pose().pushMatrix();
			g.pose().translate((float) (s[0] * gui + n.drift() * 14 * age), (float) (s[1] * gui));
			g.pose().scale(scale, scale);
			g.text(f, text, -f.width(text) / 2, -4, alpha << 24 | rgb, true);
			g.pose().popMatrix();
		}
	}
}
