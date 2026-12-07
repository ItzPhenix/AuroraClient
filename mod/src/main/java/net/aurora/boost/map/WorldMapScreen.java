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
	private static final int MARGIN = 192;
	private static int texW;
	private static int texH;
	private double viewX = Double.NaN;
	private double viewZ;
	private double prevCx = Double.NaN;
	private double prevCz;
	private static final float[] ZOOMS = {0.125F, 0.25F, 0.5F, 1F, 2F, 4F, 8F};
	private static DynamicTexture texture;
	private static double lastCx = Double.NaN;
	private static double lastCz;
	private static double zoomTarget = 1.0;
	private static double zoomCur = 1.0;
	private double velX;
	private double velZ;
	private boolean dragging;
	private long lastDrag;
	private long lastFrame;
	private double anchorSx = Double.NaN;
	private double anchorSy;
	private double anchorWx;
	private double anchorWz;
	private double builtZoomVal = -1;
	private boolean builtHq;
	private long lastMoveAt;
	private long builtAt;

	private final @Nullable Screen parent;
	private double cx = Double.NaN;
	private double cz = Double.NaN;
	private int builtVersion = -1;
	private double builtCx = Double.NaN;
	private double builtCz;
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

	public static void debugZoom(double z) {
		zoomTarget = z;
		zoomCur = z;
	}

	private float zoom() {
		return (float) zoomCur;
	}

	@Override
	protected void init() {
		if (Double.isNaN(cx)) {
			cx = minecraft.player != null ? minecraft.player.getX() : 0;
			cz = minecraft.player != null ? minecraft.player.getZ() : 0;
		}
		viewX = cx;
		viewZ = cz;
		int ww = Math.max(64, minecraft.getWindow().getWidth()) + 2 * MARGIN;
		int wh = Math.max(64, minecraft.getWindow().getHeight()) + 2 * MARGIN;
		if (texture == null || ww != texW || wh != texH || minecraft.getTextureManager().getTexture(TEX) != texture) {
			texW = ww;
			texH = wh;
			builtVersion = -1;
			texture = new DynamicTexture("aurora_worldmap", texW, texH, true);
			minecraft.getTextureManager().register(TEX, texture);
		}
	}

	@Override
	public void onClose() {
		net.aurora.boost.compat.Compat.setScreen(minecraft, parent);
	}

	private double worldX(double sx) {
		return viewX + (sx - width / 2.0) / zoom();
	}

	private double worldZ(double sy) {
		return viewZ + (sy - height / 2.0) / zoom();
	}

	private double screenX(double wx) {
		return width / 2.0 + (wx - viewX) * zoom();
	}

	private double screenY(double wz) {
		return height / 2.0 + (wz - viewZ) * zoom();
	}

	private void at(GuiGraphicsExtractor g, double x, double y) {
		double gs = minecraft.getWindow().getGuiScale();
		g.pose().pushMatrix();
		g.pose().translate((float) (Math.round(x * gs) / gs), (float) (Math.round(y * gs) / gs));
	}

	private void animate() {
		long now = System.nanoTime();
		double dt = lastFrame == 0 ? 0.016 : Math.min(0.1, (now - lastFrame) / 1e9);
		lastFrame = now;
		if (Math.abs(zoomCur - zoomTarget) > zoomTarget * 0.002) {
			zoomCur += (zoomTarget - zoomCur) * (1 - Math.exp(-dt * 16));
			if (!Double.isNaN(anchorSx)) {
				cx = anchorWx - (anchorSx - width / 2.0) / zoomCur;
				cz = anchorWz - (anchorSy - height / 2.0) / zoomCur;
			}
		} else {
			zoomCur = zoomTarget;
			anchorSx = Double.NaN;
		}
		if (!dragging && (Math.abs(velX) > 0.5 || Math.abs(velZ) > 0.5)) {
			cx += velX * dt / zoomCur;
			cz += velZ * dt / zoomCur;
			double damp = Math.exp(-dt * 7);
			velX *= damp;
			velZ *= damp;
		}
		double pan = 420 * dt / zoomCur;
		if (held.contains(87) || held.contains(265)) cz -= pan;
		if (held.contains(83) || held.contains(264)) cz += pan;
		if (held.contains(65) || held.contains(263)) cx -= pan;
		if (held.contains(68) || held.contains(262)) cx += pan;
	}

	private final java.util.Set<Integer> held = new java.util.HashSet<>();

	@Override
	public boolean keyReleased(KeyEvent event) {
		held.remove(event.key());
		return super.keyReleased(event);
	}

	private void compose(boolean hq) {
		int w = texW;
		int h = texH;
		double gs = minecraft.getWindow().getGuiScale();
		double zs = zoom() * gs;
		var px = texture.getPixels();
		double x0 = cx - w / 2.0 / zs;
		double z0 = cz - h / 2.0 / zs;
		int s = zs >= 1 ? 1 : (int) Math.min(hq ? 4 : 2, Math.ceil(1 / zs));
		int gx0 = (int) Math.floor(x0) >> 4;
		int gz0 = (int) Math.floor(z0) >> 4;
		int gx1 = (int) Math.floor(x0 + w / zs + 1) >> 4;
		int gz1 = (int) Math.floor(z0 + h / zs + 1) >> 4;
		int gw = gx1 - gx0 + 1;
		int gh = gz1 - gz0 + 1;
		int[][] grid = new int[gw * gh][];
		for (int j = 0; j < gh; j++) for (int i = 0; i < gw; i++) grid[j * gw + i] = MapStore.chunk(gx0 + i, gz0 + j);
		boolean lines = zs >= 4;
		double inv = 1 / zs;
		for (int j = 0; j < h; j++) {
			for (int i = 0; i < w; i++) {
				int r = 0, g = 0, b = 0, n = 0;
				int bx = 0, bz = 0;
				double fx = 0, fz = 0;
				for (int sb = 0; sb < s; sb++) {
					double wzd = z0 + (j + (sb + 0.5) / s) * inv;
					int wz = (int) Math.floor(wzd);
					for (int sa = 0; sa < s; sa++) {
						double wxd = x0 + (i + (sa + 0.5) / s) * inv;
						int wx = (int) Math.floor(wxd);
						bx = wx;
						bz = wz;
						fx = wxd - wx;
						fz = wzd - wz;
						int[] chunk = grid[((wz >> 4) - gz0) * gw + ((wx >> 4) - gx0)];
						int c = chunk == null ? 0 : chunk[((wz & 15) << 4) | (wx & 15)];
						if (c == 0) continue;
						r += (c >> 16) & 255;
						g += (c >> 8) & 255;
						b += c & 255;
						n++;
					}
				}
				int c;
				if (n == 0) {
					c = ((bx >> 4) + (bz >> 4)) % 2 == 0 ? 0xFF0B0D1A : 0xFF0D1020;
				} else {
					c = 0xFF000000 | (r / n << 16) | (g / n << 8) | b / n;
					if (lines && (((bx & 15) == 0 && fx < inv) || ((bz & 15) == 0 && fz < inv))) c = darken(c);
				}
				px.setPixel(i, j, c);
			}
		}
		texture.upload();
		builtVersion = MapStore.version();
		builtCx = cx;
		builtCz = cz;
		builtZoomVal = zoomCur;
		builtW = width;
		builtH = height;
		builtHq = hq;
		builtAt = System.nanoTime();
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
		animate();
		double gsc = minecraft.getWindow().getGuiScale();
		double zsc = zoom() * gsc;
		if (prevCx != cx || prevCz != cz || builtZoomVal != zoomCur) lastMoveAt = System.nanoTime();
		prevCx = cx;
		prevCz = cz;
		boolean zoomChanged = builtZoomVal != zoomCur || builtW != width || builtH != height;
		int dx = (int) Math.round((cx - builtCx) * zsc);
		int dz = (int) Math.round((cz - builtCz) * zsc);
		boolean out = Math.abs(dx) > MARGIN - 3 || Math.abs(dz) > MARGIN - 3;
		boolean hq = System.nanoTime() - lastMoveAt > 140_000_000L && !dragging && held.isEmpty();
		if (zoomChanged || out || (builtVersion != MapStore.version() && System.nanoTime() - builtAt > 300_000_000L) || (hq && !builtHq)) {
			compose(hq);
			dx = 0;
			dz = 0;
		}
		viewX = builtCx + dx / zsc;
		viewZ = builtCz + dz / zsc;
		g.fill(0, 0, width, height, 0xFF05060C);
		g.blit(RenderPipelines.GUI_TEXTURED, TEX, 0, 0, MARGIN + dx, MARGIN + dz, width, height, texW - 2 * MARGIN, texH - 2 * MARGIN, texW, texH);

		g.fillGradient(0, 0, width, 40, 0xB0050610, 0x00050610);
		g.fillGradient(0, height - 46, width, height, 0x00050610, 0xB0050610);

		Waypoints.Waypoint hover = null;
		String hoverPlayer = null;
		for (Waypoints.Waypoint wp : Waypoints.visibleHere(minecraft)) {
			double sx = screenX(wp.x + 0.5);
			double sy = screenY(wp.z + 0.5);
			if (sx < 8 || sy < 26 || sx > width - 8 || sy > height - 40) {
				double ang = Math.atan2(sy - height / 2.0, sx - width / 2.0);
				double sc = Math.min((width / 2.0 - 16) / Math.max(1.0, Math.abs(sx - width / 2.0)), (height / 2.0 - 40) / Math.max(1.0, Math.abs(sy - height / 2.0)));
				double ex = width / 2.0 + (sx - width / 2.0) * sc;
				double ey = height / 2.0 + (sy - height / 2.0) * sc;
				net.aurora.boost.util.Draw.arrow(g, ex, ey, ang, 5, -4, 4, wp.color, 0xFF000000);
				continue;
			}
			at(g, sx, sy);
			dot(g, 0, 0, wp.color, 7);
			if (wp.tracked) net.aurora.boost.util.Glass.ring(g, -11, -11, 11, 11, 11, 0xFFFFFFFF);
			net.aurora.boost.gui.Fonts.mark(g, Waypoints.icon(wp), Theme.clean ? 0F : 0.5F, Theme.clean ? 0F : 0.5F, 0xFF0B1322);
			if (zoom() >= 1F && !wp.name.isEmpty()) {
				int tw = font.width(wp.name);
				if (Theme.clean) net.aurora.boost.util.Draw.rounded(g, -tw / 2 - 4, 8, tw / 2 + 4, 20, 0xC00B1424);
				else g.fill(-tw / 2 - 3, 8, tw / 2 + 3, 19, 0xB0080A14);
				g.text(font, wp.name, -tw / 2, 10, 0xFFE8EAF2, false);
			}
			g.pose().popMatrix();
			if (Math.abs(mx - sx) <= 7 && Math.abs(my - sy) <= 7) hover = wp;
		}
		if (net.aurora.boost.config.AuroraConfig.get().minimapPlayers && net.aurora.boost.feature.ServerRules.allowed("minimap_players") && minecraft.level != null && minecraft.player != null) {
			for (var pl : minecraft.level.players()) {
				if (pl == minecraft.player) continue;
				double sx = screenX(pl.getX());
				double sy = screenY(pl.getZ());
				if (sx < 6 || sy < 24 || sx > width - 6 || sy > height - 38) continue;
				at(g, sx, sy);
				dot(g, 0, 0, net.aurora.boost.social.Social.isAurora(pl.getName().getString()) ? Theme.CYAN : 0xFFE8EAF2, 4);
				g.pose().popMatrix();
				if (Math.abs(mx - sx) <= 6 && Math.abs(my - sy) <= 6) hoverPlayer = pl.getName().getString();
			}
		}
		if (minecraft.player != null) {
			double px = screenX(minecraft.player.getX());
			double py = screenY(minecraft.player.getZ());
			double yaw = Math.toRadians(minecraft.player.getYRot());
			double ang = Math.atan2(Math.cos(yaw), -Math.sin(yaw));
			net.aurora.boost.util.Draw.arrow(g, px, py, ang, 7, -5, 5, 0xFFFFFFFF, 0xFF11131C);
		}

		String title = Tr.get("map.title") + "   " + Waypoints.dimension(minecraft).replace("minecraft:", "");
		pill(g, 8, 6, font.width(title) + 20, 16);
		g.fillGradient(14, 11, 16, 17, Theme.VIOLET, Theme.CYAN);
		g.text(font, title, 21, 10, 0xFFFFFFFF, true);
		double zv = zoomTarget;
		String zs = zv >= 1 ? (zv >= 10 ? String.valueOf(Math.round(zv)) : String.format(java.util.Locale.ROOT, "%.1f", zv)) + "x" : "1/" + Math.round(1 / zv);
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
			velX = 0;
			velZ = 0;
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
			dragging = true;
			lastDrag = System.nanoTime();
			cx -= dx / zoom();
			cz -= dy / zoom();
			velX = velX * 0.5 - dx * 30 * 0.5;
			velZ = velZ * 0.5 - dy * 30 * 0.5;
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = false;
		if (System.nanoTime() - lastDrag > 90_000_000L) {
			velX = 0;
			velZ = 0;
		}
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
		double next = Math.max(ZOOMS[0], Math.min(ZOOMS[ZOOMS.length - 1] * 2, zoomTarget * Math.pow(1.35, sy > 0 ? Math.min(3, sy) : Math.max(-3, sy))));
		if (Double.isNaN(anchorSx)) {
			anchorWx = worldX(x);
			anchorWz = worldZ(y);
		}
		anchorSx = x;
		anchorSy = y;
		zoomTarget = next;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == 87 || event.key() == 83 || event.key() == 65 || event.key() == 68 || (event.key() >= 262 && event.key() <= 265)) held.add(event.key());
		if (event.key() == 32 && minecraft.player != null) {
			cx = minecraft.player.getX();
			cz = minecraft.player.getZ();
			velX = velZ = 0;
			return true;
		}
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
