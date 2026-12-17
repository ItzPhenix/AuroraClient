package net.aurora.boost.feature;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

public final class ShulkerPreview {
	private ShulkerPreview() {
	}

	public static void render(GuiGraphicsExtractor g, Minecraft mc, AbstractContainerScreen<?> screen, int mx, int my) {
		if (!AuroraConfig.get().shulkerPreview || !ServerRules.allowed("shulker_preview")) return;
		var slot = net.aurora.boost.compat.Compat.hoveredSlot(screen);
		if (slot == null || !slot.hasItem() || !screen.getMenu().getCarried().isEmpty()) return;
		ItemStack stack = slot.getItem();
		if (!(stack.getItem() instanceof net.minecraft.world.item.BlockItem sbi && sbi.getBlock() instanceof net.minecraft.world.level.block.ShulkerBoxBlock)) return;
		ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
		if (contents == null) return;
		NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
		contents.copyInto(items);
		int w = 9 * 18 + 10;
		int h = 3 * 18 + 22;
		int x = Math.min(mx + 10, g.guiWidth() - w - 2);
		int y = my - 14 - h;
		if (y < 2) y = Math.min(my + 56, g.guiHeight() - h - 2);
		Draw.rounded(g, x, y, x + w, y + h, Theme.clean ? 0xF00E1728 : 0xF0100A1C);
		Draw.border(g, x, y, x + w, y + h, Theme.withAlpha(Theme.VIOLET, 0.85F));
		g.fillGradient(x + 4, y + 17, x + w - 4, y + 18, Theme.VIOLET, Theme.CYAN);
		g.text(net.aurora.boost.gui.Fonts.ui(), stack.getHoverName(), x + 6, y + 6, 0xFFFFFFFF, true);
		boolean any = false;
		for (int i = 0; i < 27; i++) {
			int sx = x + 5 + (i % 9) * 18;
			int sy = y + 20 + (i / 9) * 18;
			if (Theme.clean) net.aurora.boost.util.Glass.tile(g, sx, sy, sx + 17, sy + 17, 3, net.aurora.boost.util.Theme.ink(0x16), 0.4F);
			else g.fill(sx, sy, sx + 17, sy + 17, 0x40FFFFFF);
			if (!Theme.clean) g.fill(sx + 1, sy + 1, sx + 16, sy + 16, 0xB0140E22);
			ItemStack s = items.get(i);
			if (s.isEmpty()) continue;
			any = true;
			g.item(s, sx + 1, sy + 1);
			g.itemDecorations(mc.font, s, sx + 1, sy + 1);
		}
		if (!any) g.centeredText(net.aurora.boost.gui.Fonts.ui(), net.aurora.boost.util.Tr.get("shulker.empty"), x + w / 2, y + 20 + 27, 0xFF8A8FAE);
	}
}
