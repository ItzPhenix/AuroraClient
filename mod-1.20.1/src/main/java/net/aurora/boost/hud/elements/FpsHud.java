package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.feature.FrameStats;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;

public final class FpsHud extends TextHudElement {
	public FpsHud() {
		super("fps", true, HudAnchor.TOP_LEFT, 4, 4);
	}

	public static int color(int fps) {
		return fps >= 60 ? Theme.GOOD : fps >= 30 ? Theme.WARN : Theme.BAD;
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		int fps = mc.getFps();
		String value = String.valueOf(fps);
		if (AuroraConfig.get().hudShowLowFps) {
			int low = FrameStats.onePercentLow();
			value += "  §71%§r " + (low > 0 ? low : "–");
		}
		out.add(new Line("FPS", value, color(fps)));
	}
}
