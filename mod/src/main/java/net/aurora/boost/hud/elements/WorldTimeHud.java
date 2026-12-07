package net.aurora.boost.hud.elements;

import java.util.List;
import java.util.Locale;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;

public final class WorldTimeHud extends TextHudElement {
	private static final long SLEEP = 12542;
	private static final long MORNING = 23460;

	public WorldTimeHud() {
		super("worldtime", false, HudAnchor.TOP_RIGHT, 4, 160);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		if (mc.level == null || mc.player == null) {
			if (!preview) return;
			out.add(new Line(Tr.get("hud.worldtime.time"), "17:40", Theme.TEXT));
			out.add(new Line(Tr.get("hud.worldtime.sleep"), "00:54", Theme.TEXT));
			out.add(new Line(Tr.get("hud.worldtime.moon"), Tr.get("moon.0"), Theme.TEXT));
			return;
		}
		if (!mc.level.dimension().equals(Level.OVERWORLD)) return;
		long t = Math.floorMod(mc.level.getOverworldClockTime(), 24000L);
		long minutes = (t + 6000) % 24000 * 60 / 1000;
		out.add(new Line(Tr.get("hud.worldtime.time"), String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60), Theme.TEXT));
		boolean night = t >= SLEEP && t < MORNING;
		long ticks = night ? MORNING - t : Math.floorMod(SLEEP - t, 24000L);
		long s = ticks / 20;
		out.add(new Line(Tr.get(night ? "hud.worldtime.morning" : "hud.worldtime.sleep"), String.format(Locale.ROOT, "%02d:%02d", s / 60, s % 60), night ? 0xFFA5B4FC : Theme.TEXT));
		var moon = mc.level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, mc.player.position());
		out.add(new Line(Tr.get("hud.worldtime.moon"), Tr.get("moon." + moon.ordinal()), Theme.TEXT));
		if (mc.level.isThundering()) out.add(new Line(Tr.get("hud.worldtime.weather"), Tr.get("weather.thunder"), 0xFFFACC15));
		else if (mc.level.isRaining()) out.add(new Line(Tr.get("hud.worldtime.weather"), Tr.get("weather.rain"), 0xFF7DD3FC));
	}
}
