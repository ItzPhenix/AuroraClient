package net.aurora.boost.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class WaypointMarkers {
	private static final double[][] CORNERS = {{0, 0, 0}, {1, 0, 0}, {1, 0, 1}, {0, 0, 1}, {0, 1, 0}, {1, 1, 0}, {1, 1, 1}, {0, 1, 1}};
	private static final int[][] EDGES = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
	private static final int DARK = 0xFF0B1322;
	private static long lastFrame;

	private WaypointMarkers() {
	}

	static final class Proj {
		final Matrix4f m;
		final Vec3 cam;
		final double w;
		final double h;
		final Vector4f v = new Vector4f();

		Proj(Minecraft mc) {
			Camera c = net.aurora.boost.compat.Compat.camera(mc);
			m = new Matrix4f(net.aurora.boost.compat.Compat.viewProj());
			cam = c.getPosition();
			w = mc.getWindow().getWidth();
			h = mc.getWindow().getHeight();
		}

		double[] raw(double x, double y, double z) {
			v.set((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z), 1F);
			m.transform(v);
			double k = Math.abs(v.w) < 1e-4 ? 1e-4 : v.w;
			return new double[] {w / 2 + v.x / k * w / 2, h / 2 - v.y / k * h / 2, v.w};
		}

		double[] project(double x, double y, double z) {
			double[] r = raw(x, y, z);
			return r[2] <= 0.1 ? null : r;
		}
	}

	public static String distance(double d) {
		return d >= 100_000 ? Math.round(d / 1000) + " km" : d >= 1000 ? String.format(Locale.ROOT, "%.1f km", d / 1000) : Math.round(d) + " m";
	}

	public static int unit(Minecraft mc) {
		double n = 2 * Math.pow(mc.getWindow().getHeight() / 1080.0, 0.6) * AuroraConfig.get().waypointScale / 100.0;
		return Math.max(1, Math.min(6, (int) Math.round(n)));
	}

	private record Hit(Waypoints.Waypoint wp, double x, double y, double dist, boolean on) {
	}

	public static void render(GuiGraphicsExtractor g, Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		if (!c.waypointMarkers || !net.aurora.boost.feature.ServerRules.allowed("waypoints") || mc.player == null || mc.level == null) return;
		var wps = Waypoints.visibleHere(mc);
		if (wps.isEmpty()) return;
		Proj p = new Proj(mc);
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - lastFrame) / 1e9F);
		lastFrame = now;
		int n = unit(mc);
		List<Hit> hits = new ArrayList<>();
		Hit aim = null;
		double best = 26 * n;
		int boxes = 0;
		for (Waypoints.Waypoint wp : wps) {
			double dist = Math.sqrt(p.cam.distanceToSqr(wp.x + 0.5, wp.y + (wp.block ? 0.5 : 1.2), wp.z + 0.5));
			if (wp.tracked && !wp.block && mc.player.distanceToSqr(wp.x + 0.5, wp.y, wp.z + 0.5) < 12) {
				wp.tracked = false;
				Waypoints.changed();
				mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§b[Aurora] §f" + Tr.get("wp.reached", wp.name)));
			}
			if (dist > c.waypointMaxDist && !wp.tracked) continue;
			if (wp.block && dist < 160 && boxes < 10) {
				outline(g, p, wp, mc, c.waypointOutlineOccluded);
				boxes++;
			}
			double[] s = p.raw(wp.x + 0.5, wp.y + (wp.block ? 1.0 : 1.4), wp.z + 0.5);
			double m = 8 * n;
			boolean on = s[2] > 0.1 && s[0] > m && s[0] < p.w - m && s[1] > m && s[1] < p.h - m;
			if (!on && !wp.tracked) continue;
			if (dist < (wp.block ? 1.5 : 2.5)) continue;
			Hit hit = new Hit(wp, s[2] > 0 ? s[0] : p.w - s[0], s[2] > 0 ? s[1] : p.h - s[1], dist, on);
			hits.add(hit);
			double cd = Math.hypot(s[0] - p.w / 2, s[1] - p.h / 2);
			if (on && cd < best) {
				best = cd;
				aim = hit;
			}
		}
		hits.sort((a, b) -> Double.compare(b.dist, a.dist));
		if (hits.size() > 60) hits = hits.subList(hits.size() - 60, hits.size());
		float gui = 1F / (float) mc.getWindow().getGuiScale();
		g.pose().pushMatrix();
		g.pose().scale(gui, gui);
		for (Hit h : hits) if (c.waypointBeam && h.on && !h.wp.block) beam(g, p, h, n);
		for (Hit h : hits) {
			float want = h == aim || h.wp.tracked ? 1F : 0F;
			h.wp.focus += (want - h.wp.focus) * (1 - (float) Math.exp(-dt * 14));
			if (h != aim) marker(g, p, h, n, c.waypointDistance);
		}
		if (aim != null) marker(g, p, aim, n, c.waypointDistance);
		g.pose().popMatrix();
	}

	private static void beam(GuiGraphicsExtractor g, Proj p, Hit h, int n) {
		double[] a = {Math.round(h.x), Math.round(h.y)};
		double[] b = null;
		for (double height = 160; height > 4 && b == null; height /= 2) b = p.project(h.wp.x + 0.5, h.wp.y + height, h.wp.z + 0.5);
		if (b == null) return;
		double dx = b[0] - a[0], dy = b[1] - a[1];
		double len = Math.min(Math.hypot(dx, dy), p.h * 2.5);
		if (len < 6) return;
		float near = (float) Math.max(0, Math.min(1, (h.dist - 4) / 14));
		float far = (float) Math.max(0.35, 1 - h.dist / 1800);
		float alpha = 0.5F * near * far * (0.75F + 0.25F * h.wp.focus);
		if (alpha < 0.02F) return;
		double w = Math.max(n * 0.9, Math.min(n * 9, 0.32 * p.h / Math.max(1, h.dist)));
		g.pose().pushMatrix();
		g.pose().translate((float) a[0], (float) a[1]);
		g.pose().rotate((float) (Math.atan2(dy, dx) + Math.PI / 2));
		int l = (int) Math.round(len);
		for (int k = 0; k < 3; k++) {
			int hw = (int) Math.max(1, Math.round(w * (k == 0 ? 1.6 : k == 1 ? 0.8 : 0.3)));
			int col = k == 2 ? Theme.lerp(h.wp.color, 0xFFFFFFFF, 0.6F) : h.wp.color;
			g.fillGradient(-hw, -l, hw, 0, Theme.withAlpha(col, 0F), Theme.withAlpha(col, alpha * (k == 0 ? 0.28F : k == 1 ? 0.45F : 0.9F)));
		}
		g.pose().popMatrix();
	}

	private static void marker(GuiGraphicsExtractor g, Proj p, Hit h, int n, boolean showDist) {
		Waypoints.Waypoint wp = h.wp;
		double x = h.x, y = h.y;
		boolean edge = !h.on;
		double ang = 0;
		if (edge) {
			double dx = x - p.w / 2, dy = y - p.h / 2;
			if (Math.abs(dx) < 1 && Math.abs(dy) < 1) dy = 1;
			double rx = p.w * 0.42, ry = p.h * (dy > 0 ? 0.32 : 0.38);
			double k = 1 / Math.sqrt(dx * dx / (rx * rx) + dy * dy / (ry * ry));
			x = p.w / 2 + dx * k;
			y = p.h / 2 + dy * k;
			ang = Math.atan2(dy, dx);
		}
		float far = (float) Math.min(1, h.dist / 400);
		float focus = wp.focus;
		float alpha = Math.min(1F, (1F - 0.35F * far) + 0.5F * focus) * (float) Math.max(0.15, Math.min(1, (h.dist - 1.5) / 4));
		float r = wp.block ? 4.2F : 7F - 2.2F * far * (1 - focus);
		r = Math.round(r * n) / (float) n;
		g.pose().pushMatrix();
		g.pose().translate((float) Math.round(x), (float) Math.round(y));
		g.pose().scale(n, n);
		Font font = Fonts.world(n);
		String dist = distance(h.dist);
		int tw = font.width(wp.name), dw = font.width(dist);
		float open = focus * focus * (3 - 2 * focus);
		if (edge) Glass.arrow(g, Math.cos(ang) * (r + 4), Math.sin(ang) * (r + 4), ang, 5, -3, 3.6, Theme.withAlpha(wp.color, alpha), Theme.withAlpha(DARK, 0.8F * alpha));
		if (open > 0.04F) {
			float full = r + 5 + tw + 6 + dw + 7;
			boolean left = x + full * n > p.w - 4 * n;
			float w = r + (full - r) * open;
			float x0 = left ? -w : 0, x1 = left ? 0 : w;
			Glass.fill(g, x0 - (left ? 0 : r), -r, x1 + (left ? r : 0), r, r, Theme.withAlpha(DARK, 0.78F * alpha * open));
			if (open > 0.6F) {
				float ta = alpha * (open - 0.6F) / 0.4F;
				int tx = left ? Math.round(-full + 7) : Math.round(r + 5);
				g.text(font, wp.name, tx, -4, Theme.withAlpha(0xFFFFFFFF, ta), false);
				g.text(font, dist, tx + tw + 6, -4, Theme.withAlpha(Theme.lerp(wp.color, 0xFFFFFFFF, 0.45F), ta), false);
			}
		}
		if (wp.tracked) {
			float t = (System.currentTimeMillis() % 1800) / 1800F;
			float pr = r + 1 + 5 * t;
			Glass.ring(g, -pr, -pr, pr, pr, pr, Theme.withAlpha(wp.color, 0.75F * (1 - t)));
		}
		Glass.shadow(g, -r, -r, r, r, r, 2.5F, Theme.withAlpha(0xFF000000, 0.45F * alpha));
		Glass.fill(g, -r, -r, r, r, r, Theme.withAlpha(DARK, 0.72F * alpha));
		Glass.fill(g, -r + 1, -r + 1, r - 1, r - 1, r - 1, Theme.withAlpha(wp.color, 0.5F * alpha));
		Glass.ring(g, -r, -r, r, r, r, Theme.withAlpha(Theme.lerp(wp.color, 0xFFFFFFFF, 0.25F), alpha));
		if (r > 5.6F) Fonts.worldMark(g, n, Waypoints.icon(wp), 0, 0, Theme.withAlpha(0xFFFFFFFF, alpha));
		else Glass.fill(g, -1.4F, -1.4F, 1.4F, 1.4F, 1.4F, Theme.withAlpha(0xFFFFFFFF, alpha));
		if (showDist && open < 0.5F && !wp.block) {
			float ta = alpha * (1 - open * 2);
			float bw = dw / 2F + 3;
			Glass.fill(g, -bw, r + 2, bw, r + 13, 4, Theme.withAlpha(DARK, 0.5F * ta));
			g.text(font, dist, -dw / 2, Math.round(r) + 4, Theme.withAlpha(0xFFFFFFFF, 0.92F * ta), false);
		}
		g.pose().popMatrix();
	}

	private static void outline(GuiGraphicsExtractor g, Proj p, Waypoints.Waypoint wp, Minecraft mc, boolean occluded) {
		int color = 0xFF000000 | (wp.color & 0xFFFFFF);
		Vec3 eye = p.cam;
		final int seg = 5;
		int width = Math.max(1, unit(mc) - 1);
		float gui = 1F / (float) mc.getWindow().getGuiScale();
		g.pose().pushMatrix();
		g.pose().scale(gui, gui);
		for (int[] e : EDGES) {
			double[] ca = CORNERS[e[0]];
			double[] cb = CORNERS[e[1]];
			for (int i = 0; i < seg; i++) {
				double t0 = (double) i / seg;
				double t1 = (double) (i + 1) / seg;
				double[] a = p.project(wp.x + ca[0] + (cb[0] - ca[0]) * t0, wp.y + ca[1] + (cb[1] - ca[1]) * t0, wp.z + ca[2] + (cb[2] - ca[2]) * t0);
				double[] b = p.project(wp.x + ca[0] + (cb[0] - ca[0]) * t1, wp.y + ca[1] + (cb[1] - ca[1]) * t1, wp.z + ca[2] + (cb[2] - ca[2]) * t1);
				if (a == null || b == null) continue;
				if (occluded) {
					double tm = (t0 + t1) / 2;
					Vec3 mid = new Vec3(wp.x + ca[0] + (cb[0] - ca[0]) * tm, wp.y + ca[1] + (cb[1] - ca[1]) * tm, wp.z + ca[2] + (cb[2] - ca[2]) * tm);
					Vec3 to = mid.add(eye.subtract(mid).normalize().scale(0.03));
					var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(eye, to, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
					if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue;
				}
				line(g, a, b, width, color, p);
			}
		}
		g.pose().popMatrix();
	}

	static void line(GuiGraphicsExtractor g, double[] a, double[] b, int width, int color, Proj p) {
		double dx = b[0] - a[0], dy = b[1] - a[1];
		double len = Math.hypot(dx, dy);
		if (len < 0.5 || len > 6000 || Math.max(a[0], b[0]) < 0 || Math.max(a[1], b[1]) < 0 || Math.min(a[0], b[0]) > p.w || Math.min(a[1], b[1]) > p.h) return;
		g.pose().pushMatrix();
		g.pose().translate((float) a[0], (float) a[1]);
		g.pose().rotate((float) Math.atan2(dy, dx));
		g.fill(0, -(width + 1) / 2, (int) Math.ceil(len), width / 2 + (width == 1 ? 0 : 1), color);
		g.pose().popMatrix();
	}
}
