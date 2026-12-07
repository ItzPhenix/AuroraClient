package net.aurora.boost.hud.elements;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class ArmorHud extends HudElement {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
	private static final int ROW = 17;
	private final List<ItemStack> stacks = new ArrayList<>();
	private final List<String> texts = new ArrayList<>();
	private int width;

	public ArmorHud() {
		super("armor", true, HudAnchor.BOTTOM_RIGHT, 4, 80);
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		stacks.clear();
		texts.clear();
		Player p = mc.player;
		if (p == null) {
			if (!preview) return false;
			stacks.add(ItemStack.EMPTY);
			texts.add("§a363§7/363");
			stacks.add(ItemStack.EMPTY);
			texts.add("§e201§7/528");
		} else {
			for (EquipmentSlot slot : SLOTS) {
				ItemStack s = p.getItemBySlot(slot);
				if (!s.isEmpty()) add(s);
			}
		}
		if (stacks.isEmpty()) return false;
		int tw = 0;
		for (String t : texts) tw = Math.max(tw, net.aurora.boost.gui.Fonts.hud().width(t));
		width = 5 + 16 + 4 + tw + 5;
		return true;
	}

	private void add(ItemStack s) {
		stacks.add(s);
		if (s.isDamageableItem()) {
			int left = s.getMaxDamage() - s.getDamageValue();
			int pct = left * 100 / Math.max(1, s.getMaxDamage());
			String c = pct > 50 ? "§a" : pct > 20 ? "§e" : "§c";
			texts.add(c + left + "§7/" + s.getMaxDamage());
		} else {
			texts.add(s.getCount() > 1 ? "§fx" + s.getCount() : "");
		}
	}

	@Override
	public int width() {
		return width;
	}

	@Override
	public int height() {
		return stacks.size() * ROW + 4;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		TextHudElement.background(g, width(), height());
		boolean shadow = AuroraConfig.get().hudTextShadow;
		for (int i = 0; i < stacks.size(); i++) {
			int y = 2 + i * ROW;
			ItemStack stack = stacks.get(i);
			if (stack.isEmpty()) g.fill(7, y + 2, 19, y + 14, 0x808B5CF6);
			else g.item(stack, 5, y);
			g.text(net.aurora.boost.gui.Fonts.hud(), texts.get(i), 5 + 16 + 4, y + 4, Theme.TEXT, shadow);
		}
	}
}
