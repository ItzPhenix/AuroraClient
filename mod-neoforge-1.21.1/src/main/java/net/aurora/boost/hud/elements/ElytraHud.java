package net.aurora.boost.hud.elements;

import java.util.List;
import java.util.Locale;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ElytraHud extends TextHudElement {
	public ElytraHud() {
		super("elytra", true, HudAnchor.TOP_LEFT, 4, 160);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		var p = mc.player;
		if (p == null || !p.isFallFlying()) {
			if (!preview) return;
			out.add(new Line(Tr.get("hud.elytra.height"), "182 (+110)", Theme.TEXT));
			out.add(new Line(Tr.get("hud.elytra.speed"), "33.5 m/s", Theme.TEXT));
			out.add(new Line(Tr.get("hud.elytra.pitch"), "-8°", Theme.TEXT));
			out.add(new Line("Elytra", "5:12", Theme.TEXT));
			out.add(new Line(Tr.get("hud.elytra.rockets"), "23", Theme.TEXT));
			return;
		}
		int ground = p.level().getHeight(Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ());
		int above = (int) Math.round(p.getY()) - ground;
		out.add(new Line(Tr.get("hud.elytra.height"), Math.round(p.getY()) + (ground > p.level().getMinBuildHeight() ? " (+" + Math.max(0, above) + ")" : ""), Theme.TEXT));
		var v = p.getDeltaMovement();
		out.add(new Line(Tr.get("hud.elytra.speed"), String.format(Locale.ROOT, "%.1f m/s", v.length() * 20), Theme.TEXT));
		double sink = v.y * 20;
		out.add(new Line(Tr.get("hud.elytra.vertical"), String.format(Locale.ROOT, "%+.1f m/s", sink), sink < -12 ? Theme.BAD : Theme.TEXT));
		out.add(new Line(Tr.get("hud.elytra.pitch"), Math.round(-p.getXRot()) + "°", Theme.TEXT));
		ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
		if (chest.isDamageableItem()) {
			int left = Math.max(0, chest.getMaxDamage() - chest.getDamageValue() - 1);
			out.add(new Line("Elytra", "≥ " + String.format(Locale.ROOT, "%d:%02d", left / 60, left % 60), left < 30 ? Theme.BAD : left < 90 ? 0xFFF59E0B : Theme.TEXT));
		}
		var inv = p.getInventory();
		int rockets = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(Items.FIREWORK_ROCKET)) rockets += inv.getItem(i).getCount();
		out.add(new Line(Tr.get("hud.elytra.rockets"), String.valueOf(rockets), rockets == 0 ? Theme.BAD : Theme.TEXT));
	}
}
