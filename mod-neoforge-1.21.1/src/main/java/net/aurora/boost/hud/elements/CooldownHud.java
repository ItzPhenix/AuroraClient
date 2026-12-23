package net.aurora.boost.hud.elements;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CooldownHud extends HudElement {
	private record Entry(ItemStack icon, float left, float seconds) {
	}

	private static final int CELL = 46;
	private final List<Entry> entries = new ArrayList<>();
	private final Map<Item, float[]> seen = new HashMap<>();
	private final Map<Item, Long> since = new HashMap<>();

	public CooldownHud() {
		super("cooldowns", false, HudAnchor.BOTTOM_LEFT, 4, 66);
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		entries.clear();
		if (mc.player != null) {
			var cooldowns = mc.player.getCooldowns();
			var inv = mc.player.getInventory();
			long now = System.nanoTime();
			java.util.Set<Item> active = new java.util.HashSet<>();
			for (int i = 0; i < inv.getContainerSize() && entries.size() < 6; i++) {
				ItemStack s = inv.getItem(i);
				if (s.isEmpty() || active.contains(s.getItem())) continue;
				float p = cooldowns.getCooldownPercent(s.getItem(), 0F);
				if (p <= 0F) continue;
				Item it = s.getItem();
				active.add(it);
				float[] st = seen.get(it);
				if (st == null || p > st[1] + 0.01F) {
					st = new float[] {p, p};
					seen.put(it, st);
					since.put(it, now);
				}
				st[1] = p;
				float gone = st[0] - p, dt = (now - since.get(it)) / 1e9F;
				entries.add(new Entry(s, p, gone > 0.03F ? p * dt / gone : -1F));
			}
			seen.keySet().retainAll(active);
			since.keySet().retainAll(active);
		}
		if (entries.isEmpty() && preview) {
			boolean real = mc.player != null;
			entries.add(new Entry(real ? new ItemStack(Items.ENDER_PEARL) : ItemStack.EMPTY, 0.6F, 0.6F));
			entries.add(new Entry(real ? new ItemStack(Items.SHIELD) : ItemStack.EMPTY, 0.35F, 1.8F));
		}
		return !entries.isEmpty();
	}

	@Override
	public int width() {
		return entries.size() * CELL + 6;
	}

	@Override
	public int height() {
		return 26;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		TextHudElement.background(g, width(), height());
		boolean shadow = AuroraConfig.get().hudTextShadow;
		for (int i = 0; i < entries.size(); i++) {
			Entry e = entries.get(i);
			int x = 6 + i * CELL;
			if (e.icon.isEmpty()) Glass.fill(g, x + 1, 4, x + 15, 18, 4, Theme.withAlpha(Theme.VIOLET, 0.5F));
			else g.item(e.icon, x, 3);
			String t = e.seconds >= 0F ? String.format(Locale.ROOT, e.seconds < 10 ? "%.1fs" : "%.0fs", e.seconds) : Math.round(e.left * 100) + "%";
			g.text(Fonts.hud(), t, x + 19, 8, Theme.TEXT, shadow);
			int x1 = x + CELL - 6;
			Glass.fill(g, x, 21, x1, 23, 1, Theme.ink(0x30));
			Glass.fill(g, x, 21, x + Math.max(2F, (x1 - x) * (1F - e.left)), 23, 1, e.left < 0.2F ? Theme.GOOD : Theme.VIOLET);
		}
	}
}
