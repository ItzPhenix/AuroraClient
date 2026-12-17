package net.aurora.boost.feature;

import java.util.List;
import java.util.Locale;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.util.Tr;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Tooltips {
	private Tooltips() {
	}

	public static void init() {
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent.class, e -> add(e.getItemStack(), e.getToolTip()));
	}

	private static void add(ItemStack s, List<Component> lines) {
		if (s.isEmpty()) return;
		AuroraConfig c = AuroraConfig.get();
		if (c.tooltipDurability && s.isDamageableItem() && s.getMaxDamage() > 0) {
			int left = s.getMaxDamage() - s.getDamageValue();
			int pct = Math.round(100F * left / s.getMaxDamage());
			ChatFormatting col = pct > 50 ? ChatFormatting.GREEN : pct > 20 ? ChatFormatting.YELLOW : ChatFormatting.RED;
			lines.add(line("tip.durability", Component.literal(left + " / " + s.getMaxDamage() + " (" + pct + " %)").withStyle(col)));
		}
		if (c.tooltipFood) {
			var food = s.get(DataComponents.FOOD);
			if (food != null) {
				lines.add(line("tip.food", Component.literal("+" + food.nutrition() + "  ·  " + Tr.get("tip.saturation") + " " + String.format(Locale.ROOT, "%.1f", food.saturation())).withStyle(ChatFormatting.GOLD)));
			}
		}
		if (c.tooltipFuel) {
			int items = fuel(s);
			if (items > 0) {
				String each = items % 200 == 0 ? String.valueOf(items / 200) : String.format(Locale.ROOT, "%.1f", items / 200F);
				lines.add(line("tip.fuel", Component.literal(Tr.get("tip.fuel.items", each)).withStyle(ChatFormatting.GOLD)));
			}
		}
		if (c.tooltipEnchants) {
			var ench = s.get(DataComponents.ENCHANTMENTS);
			if (ench == null || ench.isEmpty()) ench = s.get(DataComponents.STORED_ENCHANTMENTS);
			if (ench != null && !ench.isEmpty()) {
				int below = 0;
				for (var e : ench.entrySet()) {
					int max = e.getKey().value().getMaxLevel();
					if (e.getIntValue() >= max) continue;
					below++;
					lines.add(Component.literal("↑ ").withStyle(ChatFormatting.DARK_AQUA).append(e.getKey().value().description().copy().withStyle(ChatFormatting.GRAY))
						.append(Component.literal(" " + e.getIntValue() + " / " + max).withStyle(ChatFormatting.DARK_AQUA)));
				}
				if (below == 0) lines.add(Component.literal("✔ " + Tr.get("tip.maxed")).withStyle(ChatFormatting.DARK_AQUA));
			}
			Integer repair = s.get(DataComponents.REPAIR_COST);
			if (repair != null && repair > 0) lines.add(line("tip.repair", Component.literal(String.valueOf(repair)).withStyle(repair >= 31 ? ChatFormatting.RED : ChatFormatting.GRAY)));
		}
	}

	private static int fuel(ItemStack s) {
		if (s.is(Items.LAVA_BUCKET)) return 20000;
		if (s.is(Items.COAL_BLOCK)) return 16000;
		if (s.is(Items.DRIED_KELP_BLOCK)) return 4000;
		if (s.is(Items.BLAZE_ROD)) return 2400;
		if (s.is(Items.COAL) || s.is(Items.CHARCOAL)) return 1600;
		if (s.is(net.minecraft.tags.ItemTags.LOGS_THAT_BURN) || s.is(net.minecraft.tags.ItemTags.PLANKS)) return 300;
		if (s.is(Items.STICK)) return 100;
		if (s.is(Items.BAMBOO)) return 50;
		return 0;
	}

	private static Component line(String key, Component value) {
		return Component.literal(Tr.get(key) + ": ").withStyle(ChatFormatting.DARK_GRAY).append(value);
	}
}
