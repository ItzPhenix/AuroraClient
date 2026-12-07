package net.aurora.boost.hud.elements;

import java.util.List;
import java.util.Locale;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;

public final class CoordsHud extends TextHudElement {
	public CoordsHud() {
		super("coords", true, HudAnchor.TOP_LEFT, 4, 42);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		Entity e = mc.getCameraEntity();
		AuroraConfig cfg = AuroraConfig.get();
		if (e == null || mc.level == null) {
			if (!preview) return;
			out.add(new Line("XYZ", "128.5 64.0 -310.2", Theme.TEXT));
			if (cfg.hudShowDirection) out.add(new Line(Tr.get("hud.facing"), Tr.get("dir.north") + " (-Z)", Theme.CYAN));
			if (cfg.hudShowBiome) out.add(new Line(Tr.get("hud.biome"), "Plains", Theme.TEXT));
			return;
		}
		out.add(new Line("XYZ", String.format(Locale.ROOT, "%.1f %.1f %.1f", e.getX(), e.getY(), e.getZ()), Theme.TEXT));
		if (cfg.hudShowDirection) {
			Direction d = e.getDirection();
			String axis = switch (d) {
				case NORTH -> "-Z";
				case SOUTH -> "+Z";
				case EAST -> "+X";
				case WEST -> "-X";
				default -> "";
			};
			float yaw = ((e.getYRot() % 360) + 360) % 360;
			out.add(new Line(Tr.get("hud.facing"), Tr.get("dir." + d.getName()) + " (" + axis + ")  §7" + Math.round(yaw) + "°", Theme.CYAN));
		}
		if (cfg.hudShowBiome) {
			String biome = mc.level.getBiome(e.blockPosition()).unwrapKey()
				.map(k -> I18n.get(k.identifier().toLanguageKey("biome")))
				.orElse("?");
			out.add(new Line(Tr.get("hud.biome"), biome, Theme.TEXT));
		}
	}
}
