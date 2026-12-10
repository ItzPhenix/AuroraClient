package net.aurora.boost.feature;

import net.aurora.boost.config.AuroraConfig;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;

public final class ScrollTooltip {
	private ScrollTooltip() {
	}

	public static int dx;
	public static int dy;
	private static ItemStack last = ItemStack.EMPTY;

	public static void install(Screen screen) {
		if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
		dx = 0;
		dy = 0;
		net.aurora.boost.compat.Compat.afterExtract(screen, (s, g, mx, my, d) -> {
			var slot = net.aurora.boost.compat.Compat.hoveredSlot(cs);
			track(slot == null ? ItemStack.EMPTY : slot.getItem());
		});
		ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, h, v) -> {
			if (!AuroraConfig.get().scrollTooltips) return true;
			var slot = net.aurora.boost.compat.Compat.hoveredSlot(cs);
			if (slot == null || !slot.hasItem()) return true;
			ItemStack st = slot.getItem();
			if (st.getItem() instanceof net.minecraft.world.item.BundleItem) return true;
			int step = (int) Math.round(v * 12);
			if (Minecraft.getInstance().hasShiftDown()) dx += step;
			else dy += step;
			return false;
		});
	}

	public static void track(ItemStack hovered) {
		if (!ItemStack.isSameItemSameComponents(hovered, last)) {
			last = hovered.copy();
			dx = 0;
			dy = 0;
		}
	}
}
