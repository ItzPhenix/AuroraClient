package net.aurora.boost.map;

import net.aurora.boost.AuroraBoost;
import net.aurora.boost.gui.UiWidget;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public final class WorldMapScreen extends net.aurora.boost.gui.AuroraBaseScreen {
	private static final Identifier TEX = Identifier.fromNamespaceAndPath(AuroraBoost.MOD_ID, "worldmap");
	private static final int TEX_W = 1920;
	private static final int TEX_H = 1080;
	private static final float[] ZOOMS = {0.125F, 0.25F, 0.5F, 1F, 2F, 4F, 8F};
	private static DynamicTexture texture;
	private static double lastCx = Double.NaN;
	private static double lastCz;
	private static int zoomIdx = 3;

	private final @Nullable Screen parent;
	private double cx = Double.NaN;
	private double cz = Double.NaN;
	private int builtVersion = -1;
	private double builtCx = Double.NaN;
	private double builtCz;
	private int builtZoom = -1;
	private int builtW;
	private int builtH;
	private double pressX;
	private double pressY;
	private boolean wasDown;
	private boolean panning;
	private double lastMx;
	private double lastMy;

	private record Btn(String label, Runnable action, int[] box) {
	}

	private final java.util.List<Btn> btns = new java.util.ArrayList<>();

	public WorldMapScreen(@Nullable Screen parent) {
		super(Component.literal(net.aurora.boost.util.Tr.get("map.title")));
		this.parent = parent;
	}

	public double centerX() {
		return cx;
	}

	private float zoom() {
		return ZOOMS[zoomIdx];
	}

	@Override
	protected void init() {
		if (Double.isNaN(cx)) {
			cx = minecraft.player != null ? minecraft.player.getX() : 0;
			cz = minecraft.player != null ? minecraft.player.getZ() : 0;
		}
		if (texture == null || minecraft.getTextureManager().getTexture(TEX) != texture) {
			builtVersion = -1;
			texture = new DynamicTexture("aurora_worldmap", TEX_W, TEX_H, true);
			minecraft.getTextureManager().register(TEX, texture);
		}
	}

	@Override
	public void onClose() {
		net.aurora.boost.compat.Compat.setScreen(minecraft, parent);
	}

	private double worldX(double sx) {
		return cx + (sx - width / 2.0) / zoom();
	}

	private double worldZ(double sy) {
		return cz + (sy - height / 2.0) / zoom();
	}

	private int screenX(double wx) {
		return (int) Math.round(width / 2.0 + (wx - cx) * zoom());
	}

	private int screenY(double wz) {
		return (int) Math.round(height / 2.0 + (wz - cz) * zoom());
	}

	private void compose() {
		int w = Math.min(width, TEX_W);
		int h = Math.min(height, TEX_H);
		float z = zoom();
		var px = texture.getPixels();
		double x0 = cx - w / 2.0 / z;
		double z0 = cz - h / 2.0 / z;
		long lastKey = Long.MIN_VALUE;
		int[] chunk = null;
		for (int j = 0; j < h; j++) {
			int wz = (int) Math.floor(z0 + (j + 0.5) / z);
			for (int i = 0; i < w; i++) {
				int wx = (int) Math.floor(x0 + (i + 0.5) / z);
				long k = MapStore.key(wx >> 4, wz >> 4);
				if (k != lastKey) {
					chunk = MapStore.chunk(wx >> 4, wz >> 4);
					lastKey = k;
				}
				int c = chunk == null ? 0 : chunk[((wz & 15) << 4) | (wx & 15)];
				if (c == 0) {
					c = ((wx >> 4) + (wz >> 4)) % 2 == 0 ? 0xFF0B0D1A : 0xFF0D1020;
				} else if (z >= 4 && ((wx & 15) == 0 || (wz & 15) == 0)) {
					c = darken(c);
				}
				px.setPixel(i, j, c);
			}
		}
		texture.upload();
		builtVersion = MapStore.version();
		builtCx = cx;
		builtCz = cz;
		builtZoom = zoomIdx;
		builtW = width;
		builtH = height;
	}

	private static void pill(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		if (Theme.clean) {
			net.aurora.boost.util.Glass.tile(g, x, y, x + w, y + h, 8, 0xC00B1424, 0.8F);
			return;
		}
		net.aurora.boost.util.Draw.rounded(g, x, y, x + w, y + h, 0xE0090B16);
		net.aurora.boost.util.Draw.border(g, x, y, x + w, y + h, 0x40FFFFFF);
	}

	private static void dot(GuiGraphicsExtractor g, int x, int y, int color, int r) {
		if (Theme.clean) {
			net.aurora.boost.util.Glass.fill(g, x - r - 1.5F, y - r - 1.5F, x + r + 1.5F, y + r + 1.5F, r + 1.5F, 0xA0000000);
			net.aurora.boost.util.Glass.fill(g, x - r - 0.8F, y - r - 0.8F, x + r + 0.8F, y + r + 0.8F, r + 0.8F, 0xFFFFFFFF);
			net.aurora.boost.util.Glass.fill(g, x - r, y - r, x + r, y + r, r, color);
			return;
		}
		for (int dy = -r - 2; dy <= r + 2; dy++) {
			for (int dx = -r - 2; dx <= r + 2; dx++) {
				double d = Math.sqrt(dx * dx + dy * dy);
				if (d > r + 2) continue;
				int c = d > r + 1 ? 0xCC000000 : d > r ? 0xFFFFFFFF : color;
				g.fill(x + dx, y + dy, x + dx + 1, y + dy + 1, c);
			}
		}
	}

	private static int darken(int c) {
		int r = ((c >> 16) & 255) * 9 / 10;
		int g = ((c >> 8) & 255) * 9 / 10;
		int b = (c & 255) * 9 / 10;
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	@Override
	protected boolean glassBackground() {
		return false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		if (builtVersion != MapStore.version() || builtCx != cx || builtCz != cz || builtZoom != zoomIdx || builtW != width || builtH != height) compose();
		g.fill(0, 0, width, height, 0xFF05060C);
		g.blit(RenderPipelines.GUI_TEXTURED, TEX, 0, 0, 0, 0, Math.min(width, TEX_W), Math.min(height, TEX_H), Math.min(width, TEX_W), Math.min(height, TEX_H), TEX_W, TEX_H);

		g.fillGradient(0, 0, width, 40, 0xB0050610, 0x00050610);
		g.fillGradient(0, height - 46, width, height, 0x00050610, 0xB0050610);

		Waypoints.Waypoint hover = null;
		String hoverPlayer = null;
		for (Waypoints.Waypoint wp : Waypoints.visibleHere(minecraft)) {
			int sx = screenX(wp.x + 0.5);
			int sy = screenY(wp.z + 0.5);
			if (sx < 8 || sy < 26 || sx > width - 8 || sy > height - 40) {
				double ang = Math.atan2(sy - height / 2.0, sx - width / 2.0);
				double sc = Math.min((width / 2.0 - 16) / Math.max(1.0, Math.abs(sx - width / 2.0)), (height / 2.0 - 40) / Math.max(1.0, Math.abs(sy - height / 2.0)));
				double ex = width / 2.0 + (sx - width / 2.0) * sc;
				double ey = height / 2.0 + (sy - height / 2.0) * sc;
				net.aurora.boost.util.Draw.arrow(g, ex, ey, ang, 5, -4, 4, wp.color, 0xFF000000);
				continue;
			}
			dot(g, sx, sy, wp.color, 7);
			if (wp.tracked) net.aurora.boost.util.Glass.ring(g, sx - 11, sy - 11, sx + 11, sy + 11, 11, 0xFFFFFFFF);
			net.aurora.boost.gui.Fonts.mark(g, Waypoints.icon(wp), Theme.clean ? sx : sx + 0.5F, Theme.clean ? sy : sy + 0.5F, 0xFF0B1322);
			if (zoom() >= 1F && !wp.name.isEmpty()) {
				int tw = font.width(wp.name);
				if (Theme.clean) net.aurora.boost.util.Draw.rounded(g, sx - tw / 2 - 4, sy + 8, sx + tw / 2 + 4, sy + 20, 0xC00B1424);
				else g.fill(sx - tw / 2 - 3, sy + 8, sx + tw / 2 + 3, sy + 19, 0xB0080A14);
				g.text(font, wp.name, sx - tw / 2, sy + 10, 0xFFE8EAF2, false);
			}
			if (Math.abs(mx - sx) <= 7 && Math.abs(my - sy) <= 7) hover = wp;
		}
		if (net.aurora.boost.config.AuroraConfig.get().minimapPlayers && net.aurora.boost.feature.ServerRules.allowed("minimap_players") && minecraft.level != null && minecraft.player != null) {
			for (var pl : minecraft.level.players()) {
				if (pl == minecraft.player) continue;
				int sx = screenX(pl.getX());
				int sy = screenY(pl.getZ());
				if (sx < 6 || sy < 24 || sx > width - 6 || sy > height - 38) continue;
				dot(g, sx, sy, net.aurora.boost.social.Social.isAurora(pl.getName().getString()) ? Theme.CYAN : 0xFFE8EAF2, 4);
				if (Math.abs(mx - sx) <= 6 && Math.abs(my - sy) <= 6) hoverPlayer = pl.getName().getString();
			}
		}
		if (minecraft.player != null) {
			int px = screenX(minecraft.player.getX());
			int py = screenY(minecraft.player.getZ());
			double yaw = Math.toRadians(minecraft.player.getYRot());
			double ang = Math.atan2(Math.cos(yaw), -Math.sin(yaw));
			net.aurora.boost.util.Draw.arrow(g, px, py, ang, 7, -5, 5, 0xFFE5283A, 0xFFFFFFFF);
		}

		String title = Tr.get("map.title") + "   " + Waypoints.dimension(minecraft).replace("minecraft:", "");
		pill(g, 8, 6, font.width(title) + 20, 16);
		g.fillGradient(14, 11, 16, 17, Theme.VIOLET, Theme.CYAN);
		g.text(font, title, 21, 10, 0xFFFFFFFF, true);
		String zs = ZOOMS[zoomIdx] >= 1 ? (int) ZOOMS[zoomIdx] + "x" : "1/" + (int) (1 / ZOOMS[zoomIdx]);
		int zw = font.width(zs) + 20;
		pill(g, width - zw - 8, 6, zw, 16);
		g.text(font, zs, width - zw - 8 + 10, 10, Theme.CYAN, false);
		String hint = Tr.get("map.hint2");
		if (font.width(hint) + font.width(title) + zw + 120 < width) {
			int hw = font.width(hint) + 20;
			pill(g, width / 2 - hw / 2, 6, hw, 16);
			g.text(font, hint, width / 2 - hw / 2 + 10, 10, 0xFFAEB2CF, false);
		}

		btns.clear();
		btns.add(new Btn(Tr.get("map.center"), () -> {
			cx = minecraft.player.getX();
			cz = minecraft.player.getZ();
		}, new int[4]));
		btns.add(new Btn(Tr.get("map.list"), () -> net.aurora.boost.compat.Compat.setScreen(minecraft, new WaypointScreen(this)), new int[4]));
		btns.add(new Btn(Tr.get("friends.close"), this::onClose, new int[4]));
		int bw = 0;
		for (Btn bt : btns) bw += font.width(bt.label()) + 24 + 4;
		int bx = width / 2 - (bw - 4) / 2;
		int by = height - 26;
		pill(g, bx - 6, by - 4, bw + 8, 28);
		for (Btn bt : btns) {
			int w = font.width(bt.label()) + 24;
			bt.box()[0] = bx;
			bt.box()[1] = by;
			bt.box()[2] = w;
			bt.box()[3] = 20;
			boolean on = mx >= bx && mx < bx + w && my >= by && my < by + 20;
			if (Theme.clean) {
				net.aurora.boost.gui.Ui.drawButton(g, font, bt.label(), bx, by, w, 20, on, false, true);
				bx += w + 4;
				continue;
			}
			net.aurora.boost.util.Draw.rounded(g, bx, by, bx + w, by + 20, on ? 0xFF33344F : 0xFF1F2033);
			if (on) net.aurora.boost.util.Draw.border(g, bx, by, bx + w, by + 20, Theme.withAlpha(Theme.CYAN, 0.7F));
			g.centeredText(font, bt.label(), bx + w / 2, by + 6, 0xFFFFFFFF);
			bx += w + 4;
		}
		int wx = (int) Math.floor(worldX(mx));
		int wz = (int) Math.floor(worldZ(my));
		String coords = "X " + wx + "   Z " + wz;
		pill(g, 8, height - 26, font.width(coords) + 16, 18);
		g.text(font, coords, 16, height - 21, Theme.TEXT, false);
		if (hover != null || hoverPlayer != null) {
			String t = hover != null ? hover.name + "  " + hover.x + " " + hover.y + " " + hover.z : hoverPlayer;
			int col = hover != null ? hover.color : Theme.CYAN;
			int tw = font.width(t) + 10;
			int tx = Math.min(width - tw - 2, mx + 10);
			net.aurora.boost.util.Draw.rounded(g, tx, my + 10, tx + tw, my + 24, 0xF0080A14);
			if (!Theme.clean) g.fill(tx + 2, my + 23, tx + tw - 2, my + 24, col);
			g.text(font, t, tx + 5, my + 13, 0xFFFFFFFF, false);
		}
		super.extractRenderState(g, mx, my, a);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) return true;
		double mx = event.x();
		double my = event.y();
		if (event.button() == UiWidget.LEFT) {
			for (Btn bt : btns) {
				int[] b = bt.box();
				if (mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]) {
					bt.action().run();
					return true;
				}
			}
		}
		if (event.button() == UiWidget.LEFT) {
			pressX = mx;
			pressY = my;
			return true;
		}
		if (event.button() == UiWidget.RIGHT) {
			int x = (int) Math.floor(worldX(mx));
			int z = (int) Math.floor(worldZ(my));
			int y = minecraft.player != null ? minecraft.player.getBlockY() : 64;
			if (minecraft.level != null) {
				var chunk = minecraft.level.getChunk(x >> 4, z >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false);
				if (chunk != null) y = chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
			}
			net.aurora.boost.compat.Compat.setScreen(minecraft, new WaypointEditScreen(this, null, x, y, z));
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (event.button() == UiWidget.LEFT && event.y() > 24 && event.y() < height - 34) {
			cx -= dx / zoom();
			cz -= dy / zoom();
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (event.button() == UiWidget.LEFT && Math.abs(event.x() - pressX) < 4 && Math.abs(event.y() - pressY) < 4) {
			for (Waypoints.Waypoint wp : Waypoints.visibleHere(minecraft)) {
				if (Math.abs(event.x() - screenX(wp.x + 0.5)) <= 6 && Math.abs(event.y() - screenY(wp.z + 0.5)) <= 6) {
					net.aurora.boost.compat.Compat.setScreen(minecraft, new WaypointEditScreen(this, wp, wp.x, wp.y, wp.z));
					return true;
				}
			}
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		int n = Math.max(0, Math.min(ZOOMS.length - 1, zoomIdx + (sy > 0 ? 1 : -1)));
		if (n != zoomIdx) {
			double wx = worldX(x);
			double wz = worldZ(y);
			zoomIdx = n;
			cx = wx - (x - width / 2.0) / zoom();
			cz = wz - (y - height / 2.0) / zoom();
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (AuroraBoost.waypointsKey.matches(event)) {
			onClose();
			return true;
		}
		if (AuroraBoost.waypointAddKey.matches(event) && minecraft.player != null) {
			var p = minecraft.player.blockPosition();
			net.aurora.boost.compat.Compat.setScreen(minecraft, new WaypointEditScreen(this, null, p.getX(), p.getY(), p.getZ()));
			return true;
		}
		return super.keyPressed(event);
	}
}
