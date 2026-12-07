package net.aurora.boost.hud.elements;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ItemCounterHud extends HudElement {
	private static final Item[][] GROUPS = {{Items.TOTEM_OF_UNDYING}, {Items.ENDER_PEARL}, {Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE}, {Items.ARROW, Items.SPECTRAL_ARROW, Items.TIPPED_ARROW}, {Items.FIREWORK_ROCKET}, {Items.EXPERIENCE_BOTTLE}};
	private static final int CELL = 34;
	private final List<ItemStack> icons = new ArrayList<>();
	private final List<Integer> counts = new ArrayList<>();
	private boolean sample;

	public ItemCounterHud() {
		super("itemcount", false, HudAnchor.BOTTOM_LEFT, 4, 40);
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		icons.clear();
		counts.clear();
		sample = mc.player == null;
		if (sample) {
			if (!preview) return false;
			for (int n : new int[] {2, 16, 8, 64}) { icons.add(ItemStack.EMPTY); counts.add(n); }
			return true;
		}
		var inv = mc.player.getInventory();
		for (Item[] grp : GROUPS) {
			int n = 0;
			for (int i = 0; i < inv.getContainerSize(); i++) {
				ItemStack s = inv.getItem(i);
				for (Item it : grp) if (s.is(it)) n += s.getCount();
			}
			if (n > 0 || preview) { icons.add(new ItemStack(grp[0])); counts.add(n); }
		}
		return !icons.isEmpty();
	}

	@Override
	public int width() {
		return icons.size() * CELL + 6;
	}

	@Override
	public int height() {
		return 22;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		TextHudElement.background(g, width(), height());
		boolean shadow = AuroraConfig.get().hudTextShadow;
		for (int i = 0; i < icons.size(); i++) {
			int x = 6 + i * CELL;
			if (sample) g.fill(x + 2, 5, x + 14, 17, Theme.withAlpha(Theme.VIOLET, 0.5F));
			else g.item(icons.get(i), x, 3);
			int n = counts.get(i);
			g.text(Fonts.hud(), String.valueOf(n), x + 18, 8, n == 0 ? Theme.BAD : Theme.TEXT, shadow);
		}
	}
}
