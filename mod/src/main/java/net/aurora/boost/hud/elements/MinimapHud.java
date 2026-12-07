package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.map.MapFrame;
import net.aurora.boost.map.MapSampler;
import net.aurora.boost.map.Waypoints;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;

public final class MinimapHud extends HudElement {
	private static final int PAD = 5;
	private int size;
	private boolean coords;
	private boolean round;
	private boolean rotate;

	public MinimapHud() {
		super("minimap", true, HudAnchor.TOP_RIGHT, 6, 6);
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		AuroraConfig c = AuroraConfig.get();
		size = Math.max(64, Math.min(192, c.minimapSize));
		coords = c.minimapCoords;
		round = c.minimapRound;
		rotate = c.minimapRotate;
		return preview || (mc.level != null && mc.player != null && net.aurora.boost.feature.ServerRules.allowed("minimap"));
	}

	@Override
	public int width() {
		return size + PAD * 2;
	}

	@Override
	public int height() {
		return size + PAD * 2 + (coords ? 13 : 0);
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		int mx = PAD;
		int my = PAD;
		int half = size / 2;
		int ccx = mx + half;
		int ccy = my + half;
		int total = size + PAD * 2;

		boolean ok = mc.player != null && mc.level != null;
		double bpp = 0;
		double phi = 0;
		double px = 0;
		double pz = 0;
		if (ok) {
			float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
			px = mc.player.xo + (mc.player.getX() - mc.player.xo) * pt;
			pz = mc.player.zo + (mc.player.getZ() - mc.player.zo) * pt;
			float yaw = mc.player.yRotO + net.minecraft.util.Mth.wrapDegrees(mc.player.getYRot() - mc.player.yRotO) * pt;
			phi = rotate ? Math.PI - Math.toRadians(yaw) : 0;
			bpp = 2.0 * AuroraConfig.get().minimapRange / size;
			MapSampler.compose(mc, px, pz, phi, size, bpp, round);
			g.blit(RenderPipelines.GUI_TEXTURED, MapSampler.TEXTURE, mx, my, 0, 0, size, size, MapSampler.N, MapSampler.N, MapSampler.N, MapSampler.N);
		}
		MapFrame.draw(g, mc, 0, 0, total, round, mc.getWindow().getGuiScale() * AuroraConfig.get().hudScale);
		if (!ok) return;

		double limit = half - 4;
		boolean heads = mc.options.keyPlayerList.isDown();
		for (Waypoints.Waypoint wp : Waypoints.visibleHere(mc)) {
			double rx = (wp.x + 0.5 - px) / bpp;
			double rz = (wp.z + 0.5 - pz) / bpp;
			double dx = rx * Math.cos(phi) - rz * Math.sin(phi);
			double dz = rx * Math.sin(phi) + rz * Math.cos(phi);
			double dist = round ? Math.sqrt(dx * dx + dz * dz) : Math.max(Math.abs(dx), Math.abs(dz));
			if (dist < limit) {
				int wx = ccx + (int) Math.round(dx), wy = ccy + (int) Math.round(dz);
				if (wp.tracked) net.aurora.boost.util.Glass.ring(g, wx - 4, wy - 4, wx + 5, wy + 5, 4.5F, 0xFFFFFFFF);
				dot(g, wx, wy, wp.color);
			} else {
				double k = (half - 3) / dist;
				arrow(g, ccx + dx * k, ccy + dz * k, Math.atan2(dz, dx), wp.color);
			}
		}

		if (AuroraConfig.get().minimapPlayers && net.aurora.boost.feature.ServerRules.allowed("minimap_players")) {
			for (var pl : mc.level.players()) {
				if (pl == mc.player) continue;
				double rx = (pl.getX() - px) / bpp;
				double rz = (pl.getZ() - pz) / bpp;
				double dx = rx * Math.cos(phi) - rz * Math.sin(phi);
				double dz = rx * Math.sin(phi) + rz * Math.cos(phi);
				double dist = round ? Math.sqrt(dx * dx + dz * dz) : Math.max(Math.abs(dx), Math.abs(dz));
				if (dist >= limit) continue;
				int col = net.aurora.boost.social.Social.isAurora(pl.getName().getString()) ? Theme.CYAN : 0xFFE8EAF2;
				int sx = ccx + (int) Math.round(dx);
				int sy = ccy + (int) Math.round(dz);
				if (heads && drawPlayerHead(g, mc, pl, sx, sy, col)) continue;
				Draw.dot(g, sx - 2, sy - 2, sx + 3, sy + 3, 0xCC000000);
				Draw.dot(g, sx - 1, sy - 1, sx + 2, sy + 2, col);
			}
		}

		if (AuroraConfig.get().minimapItems && net.aurora.boost.feature.ServerRules.allowed("minimap_items")) {
			for (var en : mc.level.entitiesForRendering()) {
				if (!(en instanceof net.minecraft.world.entity.item.ItemEntity ie) || !ie.isAlive()) continue;
				double rx = (ie.getX() - px) / bpp;
				double rz = (ie.getZ() - pz) / bpp;
				double dx = rx * Math.cos(phi) - rz * Math.sin(phi);
				double dz = rx * Math.sin(phi) + rz * Math.cos(phi);
				double dist = round ? Math.sqrt(dx * dx + dz * dz) : Math.max(Math.abs(dx), Math.abs(dz));
				if (dist >= limit) continue;
				var stack = ie.getItem();
				if (stack.isEmpty()) continue;
				int ex = ccx + (int) Math.round(dx);
				int ey = ccy + (int) Math.round(dz);
				g.pose().pushMatrix();
				g.pose().translate(ex - 4, ey - 4);
				g.pose().scale(0.5F, 0.5F);
				g.fakeItem(stack, 0, 0);
				g.pose().popMatrix();
			}
		}

		if (AuroraConfig.get().minimapMobs && net.aurora.boost.feature.ServerRules.allowed("minimap_mobs")) {
			for (var en : mc.level.entitiesForRendering()) {
				if (!(en instanceof net.minecraft.world.entity.LivingEntity le) || en instanceof net.minecraft.world.entity.player.Player || en instanceof net.minecraft.world.entity.decoration.ArmorStand || !le.isAlive() || le.isInvisible()) continue;
				double rx = (le.getX() - px) / bpp;
				double rz = (le.getZ() - pz) / bpp;
				double dx = rx * Math.cos(phi) - rz * Math.sin(phi);
				double dz = rx * Math.sin(phi) + rz * Math.cos(phi);
				double dist = round ? Math.sqrt(dx * dx + dz * dz) : Math.max(Math.abs(dx), Math.abs(dz));
				if (dist >= limit) continue;
				int col = en instanceof net.minecraft.world.entity.monster.Enemy ? 0xFFE5283A : 0xFF4ADE80;
				int ex = ccx + (int) Math.round(dx);
				int ey = ccy + (int) Math.round(dz);
				if (heads && drawMobIcon(g, en.getType(), ex, ey)) continue;
				Draw.dot(g, ex - 2, ey - 2, ex + 2, ey + 2, 0xB0000000);
				Draw.dot(g, ex - 1, ey - 1, ex + 1, ey + 1, col);
			}
		}

		Draw.dot(g, ccx - 3, ccy - 3, ccx + 4, ccy + 4, 0xFFFFFFFF);
		Draw.dot(g, ccx - 2, ccy - 2, ccx + 3, ccy + 3, 0xFFE5283A);

		double nr = half - 7;
		int nx = ccx + (int) Math.round(Math.sin(phi) * nr);
		int ny = ccy + (int) Math.round(-Math.cos(phi) * nr);
		g.text(net.aurora.boost.gui.Fonts.hud(), "N", nx - net.aurora.boost.gui.Fonts.hud().width("N") / 2, ny - 4, 0xFFFFFFFF, true);

		if (coords) {
			String s = mc.player.getBlockX() + "  " + mc.player.getBlockY() + "  " + mc.player.getBlockZ();
			g.text(net.aurora.boost.gui.Fonts.hud(), s, ccx - net.aurora.boost.gui.Fonts.hud().width(s) / 2, size + PAD * 2 + 3, 0xFFE8EAF2, true);
		}
	}

	private static void dot(GuiGraphicsExtractor g, int x, int y, int color) {
		Draw.dot(g, x - 2, y - 2, x + 3, y + 3, 0xCC000000);
		Draw.dot(g, x - 1, y - 1, x + 2, y + 2, color);
	}

	private static void arrow(GuiGraphicsExtractor g, double x, double y, double ang, int color) {
		if (Theme.clean) {
			Draw.arrow(g, x, y, ang, 4.5, -2.5, 3.2, color, 0xFF000000);
			return;
		}
		double cos = Math.cos(ang);
		double sin = Math.sin(ang);
		for (int pass = 0; pass < 2; pass++) {
			double grow = pass == 0 ? 1.4 : 0;
			for (int py = -6; py <= 6; py++) {
				for (int pxl = -6; pxl <= 6; pxl++) {
					double lx = pxl * cos + py * sin;
					double ly = -pxl * sin + py * cos;
					double tipX = 4.5 + grow;
					double baseX = -2.5 - grow;
					if (lx > tipX || lx < baseX) continue;
					double halfW = (tipX - lx) / (tipX - baseX) * (3.2 + grow);
					if (Math.abs(ly) <= halfW) {
						int fx = (int) Math.round(x + pxl);
						int fy = (int) Math.round(y + py);
						g.fill(fx, fy, fx + 1, fy + 1, pass == 0 ? 0xFF000000 : color);
					}
				}
			}
		}
	}

	private static boolean drawPlayerHead(GuiGraphicsExtractor g, Minecraft mc, net.minecraft.world.entity.player.Player pl, int x, int y, int rim) {
		var conn = mc.getConnection();
		var info = conn == null ? null : conn.getPlayerInfo(pl.getUUID());
		if (info == null) return false;
		g.fill(x - 5, y - 5, x + 5, y + 5, 0xE0000000);
		g.fill(x - 4, y - 4, x + 4, y + 4, rim);
		net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(g, info.getSkin(), x - 4, y - 4, 8);
		return true;
	}

	private static boolean drawMobIcon(GuiGraphicsExtractor g, net.minecraft.world.entity.EntityType<?> type, int x, int y) {
		var egg = net.minecraft.world.item.SpawnEggItem.byId(type);
		if (egg.isEmpty()) return false;
		var stack = new net.minecraft.world.item.ItemStack(egg.get());
		g.pose().pushMatrix();
		g.pose().translate(x - 4, y - 4);
		g.pose().scale(0.5F, 0.5F);
		g.fakeItem(stack, 0, 0);
		g.pose().popMatrix();
		return true;
	}
}
