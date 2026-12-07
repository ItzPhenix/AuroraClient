package net.aurora.boost.map;

import net.aurora.boost.gui.Fonts;
import net.aurora.boost.gui.Ui;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public final class WaypointEditScreen extends net.aurora.boost.gui.AuroraBaseScreen {
	private final @Nullable Screen parent;
	private final Waypoints.@Nullable Waypoint existing;
	private final int dx;
	private final int dy;
	private final int dz;
	private EditBox name;
	private EditBox ex;
	private EditBox ey;
	private EditBox ez;
	private int color;
	private String error = "";

	public WaypointEditScreen(@Nullable Screen parent, Waypoints.@Nullable Waypoint existing, int x, int y, int z) {
		super(Component.literal(net.aurora.boost.util.Tr.get("wp.title")));
		this.parent = parent;
		this.existing = existing;
		this.dx = existing != null ? existing.x : x;
		this.dy = existing != null ? existing.y : y;
		this.dz = existing != null ? existing.z : z;
		this.icon = existing != null ? existing.icon : 0;
		this.color = existing != null ? existing.color : Waypoints.PALETTE[(int) (Math.random() * Waypoints.PALETTE.length)];
	}

	private int panelX;
	private int panelY;
	private int panelW;
	private int icon;
	private boolean tracked;

	@Override
	protected void init() {
		panelW = Math.min(300, width - 24);
		panelX = (width - panelW) / 2;
		panelY = height / 2 - 92;
		int x = panelX, y = panelY, pw = panelW;
		String keepName = name != null ? name.getValue() : existing != null ? existing.name : "";
		String[] keep = ex != null ? new String[] {ex.getValue(), ey.getValue(), ez.getValue()} : new String[] {String.valueOf(dx), String.valueOf(dy), String.valueOf(dz)};
		clearWidgets();
		name = Ui.editBox(font, x, y + 14, pw, 20);
		name.setMaxLength(24);
		name.setHint(Component.literal(Tr.get("wp.name_hint")));
		name.setValue(keepName);
		addRenderableWidget(name);
		setInitialFocus(name);
		int bw = (pw - 8) / 3;
		ex = coord(x, y + 52, bw, keep[0]);
		ey = coord(x + bw + 4, y + 52, bw, keep[1]);
		ez = coord(x + 2 * (bw + 4), y + 52, bw, keep[2]);
		int cw = (pw - 8) / 3;
		addRenderableWidget(Ui.button(Component.literal(Tr.get("wp.save")), b -> save()).bounds(x, y + 160, cw, 20).build());
		if (existing != null) {
			addRenderableWidget(Ui.button(Component.literal(Tr.get("wp.delete")), b -> {
				Waypoints.remove(minecraft, existing);
				onClose();
			}).bounds(x + cw + 4, y + 160, cw, 20).build());
		} else {
			addRenderableWidget(Ui.button(Component.literal((tracked ? "✔ " : "") + Tr.get("wp.track")), b -> {
				tracked = !tracked;
				init();
			}).bounds(x + cw + 4, y + 160, cw, 20).build());
		}
		addRenderableWidget(Ui.button(Component.literal(Tr.get("wp.cancel")), b -> onClose()).bounds(x + pw - cw, y + 160, cw, 20).build());
	}

	private int[] cell(int i, int n, int y, int size) {
		int x = panelX + (n == 1 ? 0 : Math.round((panelW - size) * i / (float) (n - 1)));
		return new int[] {x, panelY + y, size, size};
	}

	private int[] iconCell(int i) {
		return cell(i, Waypoints.ICONS.length, 88, 18);
	}

	private int[] colorCell(int i) {
		return cell(i, Waypoints.PALETTE.length, 128, 16);
	}

	private static boolean in(int[] r, double mx, double my) {
		return mx >= r[0] - 1 && mx < r[0] + r[2] + 1 && my >= r[1] - 1 && my < r[1] + r[3] + 1;
	}

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
		for (int i = 0; i < Waypoints.ICONS.length; i++) {
			if (in(iconCell(i), event.x(), event.y())) {
				icon = i;
				return true;
			}
		}
		for (int i = 0; i < Waypoints.PALETTE.length; i++) {
			if (in(colorCell(i), event.x(), event.y())) {
				color = Waypoints.PALETTE[i];
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private EditBox coord(int x, int y, int w, String v) {
		EditBox b = Ui.editBox(font, x, y, w, 20);
		b.setMaxLength(9);
		b.setValue(v);
		addRenderableWidget(b);
		return b;
	}

	private void save() {
		try {
			int x = Integer.parseInt(ex.getValue().trim());
			int y = Integer.parseInt(ey.getValue().trim());
			int z = Integer.parseInt(ez.getValue().trim());
			if (existing != null) {
				existing.name = name.getValue().isBlank() ? existing.name : name.getValue().trim();
				existing.x = x;
				existing.y = y;
				existing.z = z;
				existing.color = color;
				existing.icon = icon;
				Waypoints.changed();
			} else {
				Waypoints.Waypoint w = Waypoints.add(minecraft, name.getValue(), x, y, z);
				w.color = color;
				w.icon = icon;
				if (tracked) Waypoints.toggleTracked(minecraft, w);
			}
			onClose();
		} catch (NumberFormatException e) {
			error = Tr.get("wp.bad_coords");
		}
	}

	@Override
	public void onClose() {
		net.aurora.boost.compat.Compat.setScreen(minecraft, parent);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		net.aurora.boost.util.Draw.backdrop(g, width, height, 0xB0070914);
		int x = panelX, y = panelY, pw = panelW;
		net.aurora.boost.util.Draw.panel(g, x - 12, y - 14, x + pw + 12, y + 192, 0xF0101326, color | 0xFF000000);
		String head = existing != null ? Tr.get("wp.edit") : Tr.get("wp.new");
		g.text(Fonts.bold(), head, x, y - 2, Theme.TEXT, !Theme.clean);
		if (!error.isEmpty()) g.text(font, error, x + pw - font.width(error), y - 2, Theme.BAD, false);
		int bw = (pw - 8) / 3;
		g.text(font, "X", x + 2, y + 42, Theme.TEXT_DIM, false);
		g.text(font, "Y", x + bw + 6, y + 42, Theme.TEXT_DIM, false);
		g.text(font, "Z", x + 2 * (bw + 4) + 2, y + 42, Theme.TEXT_DIM, false);
		g.text(font, Tr.get("wp.icon"), x + 2, y + 77, Theme.TEXT_DIM, false);
		g.text(font, Tr.get("wp.color"), x + 2, y + 116, Theme.TEXT_DIM, false);
		super.extractRenderState(g, mx, my, a);
		for (int i = 0; i < Waypoints.ICONS.length; i++) {
			int[] r = iconCell(i);
			boolean on = i == icon, hover = in(r, mx, my);
			Glass.fill(g, r[0], r[1], r[0] + r[2], r[1] + r[3], 9, on ? Theme.withAlpha(color, 0.55F) : hover ? net.aurora.boost.util.Theme.ink(0x38) : net.aurora.boost.util.Theme.ink(0x18));
			if (on) Glass.ring(g, r[0], r[1], r[0] + r[2], r[1] + r[3], 9, color | 0xFF000000);
			Fonts.icon(g, Waypoints.ICONS[i].text, r[0] + r[2] / 2F, r[1] + r[3] / 2F, on || hover ? 0xFFFFFFFF : Theme.TEXT_DIM);
		}
		for (int i = 0; i < Waypoints.PALETTE.length; i++) {
			int[] r = colorCell(i);
			int c = Waypoints.PALETTE[i];
			if (c == color) Glass.ring(g, r[0] - 2, r[1] - 2, r[0] + r[2] + 2, r[1] + r[3] + 2, 10, 0xFFFFFFFF);
			Glass.fill(g, r[0], r[1], r[0] + r[2], r[1] + r[3], 8, c);
		}
	}
}
