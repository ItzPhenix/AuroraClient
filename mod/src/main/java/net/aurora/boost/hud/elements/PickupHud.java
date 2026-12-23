package net.aurora.boost.hud.elements;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class PickupHud extends HudElement {
	private static final long SHOW_MS = 4500;
	private static final int MAX = 5;
	private static final int ROW = 18;

	private static final class Entry {
		final ItemStack icon;
		final String name;
		int gained;
		int total;
		long at;

		Entry(ItemStack icon, String name) {
			this.icon = icon;
			this.name = name;
		}
	}

	private static final Map<String, Entry> feed = new LinkedHashMap<>();
	private static Map<String, Integer> last;
	private static Object owner;
	private static PickupHud self;
	private final List<Entry> shown = new ArrayList<>();
	private int width = 100;

	public PickupHud() {
		super("pickup", true, HudAnchor.BOTTOM_RIGHT, 4, 60);
		self = this;
	}

	public static void tick(Minecraft mc) {
		long now = System.currentTimeMillis();
		feed.values().removeIf(e -> now - e.at > SHOW_MS);
		if (self == null || !self.config().enabled || mc.player == null || net.aurora.boost.compat.Compat.screen(mc) != null || mc.player.isCreative()) {
			last = null;
			return;
		}
		if (mc.player != owner) {
			owner = mc.player;
			last = null;
			feed.clear();
		}
		Map<String, Integer> count = new LinkedHashMap<>();
		Map<String, ItemStack> sample = new LinkedHashMap<>();
		var inv = mc.player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.isEmpty()) continue;
			String key = s.getItem() + "|" + s.getHoverName().getString();
			count.merge(key, s.getCount(), Integer::sum);
			sample.putIfAbsent(key, s);
		}
		if (last != null) {
			for (var c : count.entrySet()) {
				int diff = c.getValue() - last.getOrDefault(c.getKey(), 0);
				if (diff <= 0) continue;
				Entry e = feed.remove(c.getKey());
				if (e == null) e = new Entry(sample.get(c.getKey()).copyWithCount(1), sample.get(c.getKey()).getHoverName().getString());
				e.gained += diff;
				e.total = c.getValue();
				e.at = now;
				feed.put(c.getKey(), e);
			}
		}
		last = count;
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		shown.clear();
		List<Entry> all = new ArrayList<>(feed.values());
		for (int i = Math.max(0, all.size() - MAX); i < all.size(); i++) shown.add(all.get(i));
		if (shown.isEmpty()) {
			if (!preview) return false;
			Entry e = new Entry(mc.player == null ? ItemStack.EMPTY : new ItemStack(Items.IRON_INGOT), Tr.get("hud.pickup.sample"));
			e.gained = 12;
			e.total = 64;
			e.at = System.currentTimeMillis();
			shown.add(e);
		}
		Font f = Fonts.hud();
		width = 100;
		for (Entry e : shown) width = Math.max(width, 34 + f.width(text(e)));
		return true;
	}

	private static String text(Entry e) {
		return "+" + e.gained + " " + e.name + " (" + e.total + ")";
	}

	@Override
	public int width() {
		return width;
	}

	@Override
	public int height() {
		return shown.size() * ROW + 4;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		TextHudElement.background(g, width(), height());
		boolean shadow = AuroraConfig.get().hudTextShadow;
		int y = 2;
		for (Entry e : shown) {
			if (!e.icon.isEmpty()) g.item(e.icon, 7, y + 1);
			g.text(Fonts.hud(), text(e), 28, y + 5, Theme.TEXT, shadow);
			y += ROW;
		}
	}
}
