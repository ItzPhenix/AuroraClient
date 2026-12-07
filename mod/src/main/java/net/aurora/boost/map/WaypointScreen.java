package net.aurora.boost.map;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.gui.AuroraBaseScreen;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.gui.Ui;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public final class WaypointScreen extends AuroraBaseScreen {
	private static final int ROW = 28;
	private static final int BTN = 20;
	private final @Nullable Screen parent;
	private @Nullable EditBox search;
	private String query = "";
	private int offset;
	private int rows;
	private int top;
	private int px;
	private int pw;
	private List<Waypoints.Waypoint> shown = List.of();
	private long copiedAt;

	public WaypointScreen(@Nullable Screen parent) {
		super(Component.literal(Tr.get("wp.title")));
		this.parent = parent;
	}

	@Override
	protected void init() {
		boolean focused = search != null && search.isFocused();
		clearWidgets();
		pw = Math.min(400, width - 24);
		px = (width - pw) / 2;
		top = 62;
		rows = Math.max(1, (height - top - 42) / ROW);
		boolean inWorld = minecraft.player != null && minecraft.level != null;
		search = Ui.editBox(font, px, 32, pw - 112, 20);
		search.setMaxLength(24);
		search.setHint(Component.literal(Tr.get("wp.search")));
		search.setValue(query);
		search.setResponder(v -> {
			if (v.equals(query)) return;
			query = v;
			offset = 0;
			init();
		});
		addRenderableWidget(search);
		if (focused) setInitialFocus(search);
		Button add = Ui.button(Component.literal(Tr.get("wp.add_here")), b -> {
			var p = minecraft.player.blockPosition();
			Compat.setScreen(minecraft, new WaypointEditScreen(this, null, p.getX(), p.getY(), p.getZ()));
		}).bounds(px + pw - 106, 32, 106, 20).build();
		add.active = inWorld;
		addRenderableWidget(add);

		shown = inWorld ? sorted() : List.of();
		offset = Math.max(0, Math.min(offset, shown.size() - rows));
		for (int i = 0; i < rows && offset + i < shown.size(); i++) {
			Waypoints.Waypoint w = shown.get(offset + i);
			int y = top + i * ROW + (ROW - BTN) / 2 - 1;
			int bx = px + pw - 4 - BTN;
			bx = icon(bx, y, Fonts.Icon.TRASH, Theme.BAD, "wp.delete", () -> Waypoints.remove(minecraft, w));
			bx = icon(bx, y, Fonts.Icon.COPY, Theme.TEXT_DIM, "wp.copy", () -> {
				minecraft.keyboardHandler.setClipboard(w.x + " " + w.y + " " + w.z);
				copiedAt = System.currentTimeMillis();
			});
			bx = icon(bx, y, Fonts.Icon.PENCIL, Theme.TEXT_DIM, "wp.edit_tip", () -> Compat.setScreen(minecraft, new WaypointEditScreen(this, w, w.x, w.y, w.z)));
			bx = icon(bx, y, w.visible ? Fonts.Icon.EYE : Fonts.Icon.EYE_OFF, w.visible ? Theme.TEXT : Theme.TEXT_DIM, w.visible ? "wp.hide" : "wp.show", () -> {
				w.visible = !w.visible;
				if (!w.visible) w.tracked = false;
				Waypoints.changed();
			});
			icon(bx, y, Fonts.Icon.NAVIGATION, w.tracked ? Theme.CYAN : Theme.TEXT_DIM, w.tracked ? "wp.untrack" : "wp.track", () -> Waypoints.toggleTracked(minecraft, w));
		}
		addRenderableWidget(Ui.button(Component.literal(Tr.get("friends.close")), b -> onClose()).bounds((width - 120) / 2, height - 26, 120, 20).build());
	}

	private int icon(int x, int y, Fonts.Icon icon, int color, String key, Runnable action) {
		addRenderableWidget(Ui.button(Component.literal(Tr.get(key)), b -> {
			action.run();
			if (Compat.screen(minecraft) == this) init();
		}).icon(icon, color).bounds(x, y, BTN, BTN).build());
		return x - BTN - 3;
	}

	private List<Waypoints.Waypoint> sorted() {
		String dim = Waypoints.dimension(minecraft);
		String q = query.trim().toLowerCase(Locale.ROOT);
		List<Waypoints.Waypoint> l = new ArrayList<>(Waypoints.list(minecraft));
		l.removeIf(w -> !q.isEmpty() && !w.name.toLowerCase(Locale.ROOT).contains(q));
		l.sort(Comparator.comparing((Waypoints.Waypoint w) -> !w.tracked).thenComparing(w -> !dim.equals(w.dim)).thenComparingDouble(this::dist));
		return l;
	}

	private double dist(Waypoints.Waypoint w) {
		return Math.sqrt(minecraft.player.distanceToSqr(w.x + 0.5, w.y, w.z + 0.5));
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		int o = Math.max(0, Math.min(Math.max(0, shown.size() - rows), offset - (int) Math.signum(sy)));
		if (o != offset) {
			offset = o;
			init();
		}
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) return true;
		int i = (int) Math.floor((event.y() - top) / ROW);
		if (doubleClick && event.x() >= px && event.x() < px + pw - 5 * (BTN + 3) && i >= 0 && i < rows && offset + i < shown.size()) {
			Waypoints.Waypoint w = shown.get(offset + i);
			Compat.setScreen(minecraft, new WaypointEditScreen(this, w, w.x, w.y, w.z));
			return true;
		}
		return false;
	}

	@Override
	public void onClose() {
		Compat.setScreen(minecraft, parent);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		Draw.backdrop(g, width, height, 0xE60B0D18);
		Draw.panel(g, px - 10, 8, px + pw + 10, height - 32, 0xAA14172B, Theme.CYAN);
		if (Theme.clean) g.text(Fonts.bold(), Tr.get("wp.title"), px, 17, Theme.TEXT, false);
		else g.text(font, "Aurora " + Tr.get("wp.title"), px, 17, net.aurora.boost.util.Theme.TEXT, true);
		boolean inWorld = minecraft.player != null && minecraft.level != null;
		String info = System.currentTimeMillis() - copiedAt < 1500 ? Tr.get("wp.copied") : inWorld ? Tr.get("wp.count", shown.size()) : "";
		g.text(font, info, px + pw - font.width(info), 17, Theme.TEXT_DIM, false);
		if (!inWorld) g.text(font, Tr.get("wp.only_ingame"), px + 4, top + 8, Theme.TEXT_DIM, false);
		else if (shown.isEmpty()) g.text(font, Tr.get("wp.none"), px + 4, top + 8, Theme.TEXT_DIM, false);
		String dim = Waypoints.dimension(minecraft);
		for (int i = 0; i < rows && offset + i < shown.size(); i++) {
			Waypoints.Waypoint w = shown.get(offset + i);
			int y = top + i * ROW;
			boolean hover = mx >= px && mx < px + pw && my >= y && my < y + ROW - 2;
			int bg = w.tracked ? Theme.withAlpha(Theme.VIOLET, 0.32F) : hover ? net.aurora.boost.util.Theme.ink(0x24) : net.aurora.boost.util.Theme.ink(0x12);
			if (Theme.clean) Glass.tile(g, px, y, px + pw, y + ROW - 2, 7, bg, 0.45F);
			else Draw.rounded(g, px, y, px + pw, y + ROW - 2, bg);
			float fade = w.visible ? 1F : 0.45F;
			Glass.fill(g, px + 5, y + 4, px + 23, y + 22, 9, Theme.withAlpha(w.color, 0.24F * fade));
			Glass.ring(g, px + 5, y + 4, px + 23, y + 22, 9, Theme.withAlpha(w.color, 0.9F * fade));
			Fonts.icon(g, Waypoints.icon(w), px + 14, y + 13, Theme.withAlpha(0xFFFFFFFF, fade));
			int textW = pw - 34 - 5 * (BTN + 3) - 8;
			g.text(font, Tr.ellipsize(font, w.name, textW), px + 30, y + 4, w.visible ? Theme.TEXT : Theme.TEXT_DIM, false);
			boolean here = inWorld && dim.equals(w.dim);
			String where = w.x + " " + w.y + " " + w.z + "  ·  " + (here ? WaypointMarkers.distance(dist(w)) : shortDim(w.dim));
			g.text(font, Tr.ellipsize(font, where, textW), px + 30, y + 15, Theme.TEXT_DIM, false);
		}
		if (shown.size() > rows) {
			int h = rows * ROW - 2;
			int bh = Math.max(16, h * rows / shown.size());
			int by = top + (h - bh) * offset / Math.max(1, shown.size() - rows);
			Draw.rounded(g, px + pw + 3, by, px + pw + 6, by + bh, net.aurora.boost.util.Theme.ink(0x60));
		}
		super.extractRenderState(g, mx, my, a);
	}

	private static String shortDim(String d) {
		if (d == null) return "?";
		int i = d.indexOf(':');
		return i >= 0 ? d.substring(i + 1) : d;
	}
}
