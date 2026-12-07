package net.aurora.boost.hud.elements;

import java.util.List;
import java.util.Locale;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.feature.Zoom;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;

public final class StatusHud extends TextHudElement {
	public StatusHud() {
		super("status", true, HudAnchor.TOP_LEFT, 4, 100);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		AuroraConfig cfg = AuroraConfig.get();
		if (mc.options.toggleSprint().get() && mc.options.keySprint.isDown()) {
			out.add(new Line("", Tr.get("hud.sprint_toggled"), Theme.CYAN));
		}
		if (mc.options.toggleCrouch().get() && mc.options.keyShift.isDown()) {
			out.add(new Line("", Tr.get("hud.sneak_toggled"), Theme.CYAN));
		}
		if (Zoom.currentFactor() > 1.05F) {
			out.add(new Line("", "Zoom " + String.format(Locale.ROOT, "%.1fx", Zoom.currentFactor()), Theme.VIOLET));
		}
		if (cfg.fullbright) out.add(new Line("", "Fullbright", Theme.WARN));
		if (cfg.autoBoost && mc.level != null) {
			out.add(new Line("", "Auto-Boost  §7" + mc.options.renderDistance().get() + " Chunks", Theme.GOOD));
		}
		if (out.isEmpty() && preview) out.add(new Line("", Tr.get("hud.sprint_toggled"), Theme.CYAN));
	}
}
