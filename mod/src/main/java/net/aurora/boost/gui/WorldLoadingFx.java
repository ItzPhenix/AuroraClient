package net.aurora.boost.gui;

import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class WorldLoadingFx {
	private static final int[] HUES = {0xFF3DFFB0, 0xFF22E3C8, 0xFF22B8EE, 0xFF8B7BFA, 0xFFC46CF2, 0xFF3DFFB0};
	private static final float OUTRO = 1.5F;
	private static final float STEP = 1F / 30F;
	private static long lastFrame;
	private static long clockLast;
	private static float clock;
	private static float shownFor;
	private static float outroK = -1F;
	private static boolean pending;
	private static float lastP;
	private static String lastTitle = "";
	public static long statCost;
	public static long statGap;
	public static int statFrames;

	private WorldLoadingFx() {
	}

	private static int hue(float u) {
		u = u - (float) Math.floor(u);
		float p = u * (HUES.length - 1);
		int i = Math.min(HUES.length - 2, (int) p);
		return Theme.lerp(HUES[i], HUES[i + 1], p - i);
	}

	private static int alpha(int rgb, float a) {
		int v = Math.max(0, Math.min(255, Math.round(a * 255F)));
		return v << 24 | rgb & 0xFFFFFF;
	}

	private static float hash(int n) {
		n = (n << 13) ^ n;
		n = n * (n * n * 15731 + 789221) + 1376312589;
		return (n & 0x7FFFFFFF) / (float) 0x7FFFFFFF;
	}

	private static float clamp(float v) {
		return Math.max(0F, Math.min(1F, v));
	}

	private static float smooth(float v) {
		v = clamp(v);
		return v * v * (3F - 2F * v);
	}

	private static float tick(long now) {
		float dt = clockLast == 0 ? 0F : Math.min(STEP, Math.max(0F, (now - clockLast) / 1e9F));
		clockLast = now;
		clock += dt;
		return dt;
	}

	public static void draw(GuiGraphicsExtractor g, String title, float progress) {
		long now = System.nanoTime();
		if (now - lastFrame < 500_000_000L) {
			statGap += now - lastFrame;
			statFrames++;
		}
		boolean fresh = now - lastFrame > 2_000_000_000L || outroK >= 0F;
		lastFrame = now;
		float dt = tick(now);
		if (fresh && outroK < 0F) {
			shownFor = 0F;
			lastP = 0F;
		}
		shownFor += dt;
		outroK = -1F;
		pending = true;
		lastTitle = title;
		float target = clamp(progress);
		if (target > lastP) lastP += (target - lastP) * (1F - (float) Math.exp(-dt / 0.22F));
		float t = clock;
		float ease = 1F - (float) Math.pow(1F - Math.min(1F, shownFor / 0.7F), 3);
		scene(g, t, lastP, 0F, ease, g.guiHeight());
		card(g, t, title, lastP, ease, 1F, 0F);
		statCost += System.nanoTime() - now;
	}

	public static void hud(GuiGraphicsExtractor g) {
		if (!pending && outroK < 0F) return;
		Minecraft mc = Minecraft.getInstance();
		if (net.aurora.boost.compat.Compat.screen(mc) instanceof net.minecraft.client.gui.screens.LevelLoadingScreen) return;
		long now = System.nanoTime();
		if (outroK < 0F) {
			pending = false;
			if (now - lastFrame > 2_000_000_000L || mc.level == null) return;
			outroK = 0F;
		}
		outroK += tick(now) / OUTRO;
		float k = outroK;
		if (k >= 1F) {
			outroK = -1F;
			return;
		}
		float t = clock;
		float p = lastP + (1F - lastP) * smooth(k / 0.18F);
		float flare = smooth(k / 0.22F) * (1F - smooth((k - 0.55F) / 0.4F));
		float rise = smooth((k - 0.3F) / 0.7F);
		int h = g.guiHeight(), w = g.guiWidth();
		float edge = h * (1F - rise * 1.25F);
		int ey = Math.max(0, Math.round(edge));
		if (ey > 0) {
			g.enableScissor(0, 0, w, ey);
			scene(g, t, p, flare, 1F, h);
			g.disableScissor();
		}
		hem(g, t, edge, rise);
		float cardOut = smooth((k - 0.16F) / 0.3F);
		if (cardOut < 1F && edge > h * 0.35F) card(g, t, lastTitle, p, 1F - cardOut, 1F + cardOut * 0.08F, flare);
	}

	private static void hem(GuiGraphicsExtractor g, float t, float edge, float rise) {
		if (rise <= 0F) return;
		double s = Glass.scale(g);
		int W = (int) Math.ceil(g.guiWidth() * s), H = (int) Math.ceil(g.guiHeight() * s);
		float e = (float) (edge * s);
		float fade = 1F - smooth((rise - 0.8F) / 0.2F);
		int step = Math.max(4, W / 200);
		g.pose().pushMatrix();
		g.pose().scale((float) (1 / s), (float) (1 / s));
		int ey = Math.round(e);
		g.fillGradient(0, ey, W, ey + Math.round(H * 0.16F), alpha(0x050818, 0.92F * fade), 0x00050818);
		for (int x = 0; x < W; x += step) {
			float u = x / (float) W;
			float wv = (float) (Math.sin(u * 9.0 + t * 3.0) * 0.5 + Math.sin(u * 23.0 - t * 4.2) * 0.3) * H * 0.012F;
			int y = Math.round(e + wv);
			int col = hue(u * 0.8F + t * 0.15F);
			float a = (0.75F + 0.25F * (float) Math.sin(u * 140F + t * 6F)) * fade;
			g.fillGradient(x, y - Math.round(H * 0.09F), x + step, y, alpha(col, 0F), alpha(col, a * 0.55F));
			g.fillGradient(x, y - 3, x + step, y + 2, alpha(Theme.lerp(col, 0xFFFFFFFF, 0.6F), a), alpha(col, a * 0.4F));
			g.fillGradient(x, y + 2, x + step, y + Math.round(H * 0.05F), alpha(col, a * 0.35F), alpha(col, 0F));
		}
		g.pose().popMatrix();
	}

	private static void scene(GuiGraphicsExtractor g, float t, float p, float flare, float ease, int gh) {
		double s = Glass.scale(g);
		int W = (int) Math.ceil(g.guiWidth() * s), H = (int) Math.ceil(gh * s);
		AuroraField.want(W, H, t + 1F / 60F, p, flare, ease);
		if (!AuroraField.draw(g, g.guiWidth(), gh)) g.fillGradient(0, 0, g.guiWidth(), gh, alpha(0x01030A, ease), alpha(0x0C1230, ease));
		g.pose().pushMatrix();
		g.pose().scale((float) (1 / s), (float) (1 / s));
		stars(g, W, H, t, ease);
		shootingStar(g, W, H, t, ease);
		motes(g, W, H, t, p, ease);
		g.pose().popMatrix();
	}

	private static void stars(GuiGraphicsExtractor g, int W, int H, float t, float ease) {
		int n = Math.max(50, Math.min(320, W * H / 9000));
		for (int i = 0; i < n; i++) {
			float x = hash(i * 3 + 1) * W, y = hash(i * 3 + 2) * H * 0.7F;
			float tw = 0.45F + 0.55F * (0.5F + 0.5F * (float) Math.sin(t * (1.2F + hash(i * 7) * 2.4F) + i));
			float b = (0.25F + 0.75F * hash(i * 5 + 3)) * tw * ease;
			int sz = hash(i * 11) > 0.93F ? 2 : 1;
			g.fill((int) x, (int) y, (int) x + sz, (int) y + sz, alpha(0xE8F0FF, b * 0.9F));
		}
	}

	private static void shootingStar(GuiGraphicsExtractor g, int W, int H, float t, float ease) {
		float period = 3.6F;
		int cycle = (int) Math.floor(t / period);
		float ph = (t - cycle * period) / 0.7F;
		if (ph > 1F) return;
		float sx = W * (0.25F + 0.6F * hash(cycle * 13 + 5)), sy = H * (0.05F + 0.2F * hash(cycle * 17 + 9));
		float len = W * 0.22F, dx = -0.86F, dy = 0.5F;
		float hx = sx + dx * len * ph * 1.4F, hy = sy + dy * len * ph * 1.4F;
		float a = (float) Math.sin(Math.PI * ph) * ease;
		int segs = 48;
		int sz = Math.max(2, W / 900);
		for (int i = 0; i < segs; i++) {
			float f = i / (float) segs;
			float x = hx - dx * len * 0.5F * f, y = hy - dy * len * 0.5F * f;
			float b = a * (1F - f) * (1F - f);
			g.fill(Math.round(x), Math.round(y), Math.round(x) + sz, Math.round(y) + sz, alpha(Theme.lerp(0xFFFFFFFF, 0xFF7CF5FF, f), b));
		}
	}

	private static void motes(GuiGraphicsExtractor g, int W, int H, float t, float p, float ease) {
		int n = Math.round(14 + 46 * p);
		int sz = Math.max(2, W / 800);
		for (int i = 0; i < n; i++) {
			float speed = 0.05F + 0.08F * hash(i * 19 + 2);
			float life = (t * speed + hash(i * 23 + 7)) % 1F;
			float x = hash(i * 29 + 1) * W + (float) Math.sin(t * 0.8F + i) * W * 0.012F;
			float y = H * (0.92F - life * 0.62F);
			float a = (float) Math.sin(Math.PI * life) * (0.35F + 0.65F * hash(i * 31)) * ease;
			int col = hue(hash(i * 37) * 0.7F + t * 0.03F);
			int xi = Math.round(x), yi = Math.round(y);
			g.fill(xi - sz, yi - sz, xi + sz * 2, yi + sz * 2, alpha(col, a * 0.18F));
			g.fill(xi, yi, xi + sz, yi + sz, alpha(Theme.lerp(col, 0xFFFFFFFF, 0.5F), a * 0.9F));
		}
	}

	private static void card(GuiGraphicsExtractor g, float t, String title, float progress, float ease, float zoom, float flare) {
		if (ease <= 0.01F) return;
		int w = g.guiWidth(), h = g.guiHeight();
		int pw = Math.min(w - 32, 236), ph = 64;
		float lift = zoom == 1F ? (1F - ease) * 10F : 0F;
		float cx = w / 2F, cy = h * 0.5F;
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().scale(zoom, zoom);
		g.pose().translate(-cx, -cy);
		float x0 = cx - pw / 2F, y0 = cy - ph / 2F + lift, x1 = x0 + pw, y1 = y0 + ph;
		float r = 16;
		float p = clamp(progress);
		Glass.shadow(g, x0, y0, x1, y1, r, 22, alpha(0x000510, 0.55F * ease));
		Glass.shadow(g, x0, y0, x1, y1, r, 30 + 20 * flare, alpha(hue(t * 0.05F), (0.16F + 0.2F * p + 0.4F * flare) * ease));
		Glass.fill(g, x0, y0, x1, y1, r, alpha(0x0A1226, 0.42F * ease));
		Glass.sheen(g, x0, y0, x1, y1, r, 0.9F * ease);
		Glass.ring(g, x0, y0, x1, y1, r, alpha(Theme.lerp(0xFFFFFFFF, hue(t * 0.1F), 0.4F * p), (0.22F + 0.3F * flare) * ease));
		float glow = 0.5F + 0.5F * (float) Math.sin(t * 2.2F);
		Glass.shadow(g, x0 + 16, y0 + 14, x0 + 36, y0 + 34, 10, 8 + glow * 4 + flare * 10, alpha(hue(t * 0.08F), (0.25F + glow * 0.2F + flare * 0.4F) * ease));
		Glass.logo(g, x0 + 16, y0 + 14, 20);
		g.text(Fonts.bold(), title, Math.round(x0 + 44), Math.round(y0 + 15), alpha(0xFFFFFF, ease), false);
		g.text(Fonts.small(), "Aurora Client", Math.round(x0 + 44), Math.round(y0 + 27), alpha(0xC8D2F0, 0.75F * ease), false);
		String pct = Math.round(p * 100F) + "%";
		g.text(Fonts.small(), pct, Math.round(x1 - 16 - Fonts.small().width(pct)), Math.round(y0 + 20), alpha(0xE6ECFF, 0.85F * ease), false);
		float bx0 = x0 + 16, bx1 = x1 - 16, by = y1 - 16;
		Glass.fill(g, bx0, by, bx1, by + 5, 2.5F, alpha(0xFFFFFF, 0.12F * ease));
		float fw = Math.max(5F, (bx1 - bx0) * p);
		Glass.shadow(g, bx0, by, bx0 + fw, by + 5, 2.5F, 6 + 6 * flare, alpha(hue(t * 0.05F + 0.1F), (0.35F + 0.4F * flare) * ease));
		Glass.fill(g, bx0, by, bx0 + fw, by + 5, 2.5F, alpha(hue(-t * 0.12F), ease));
		Glass.fill(g, bx0 + fw - 5F, by, bx0 + fw, by + 5, 2.5F, alpha(hue((fw - 2.5F) / (bx1 - bx0) * 0.6F - t * 0.12F), ease));
		double s = Glass.scale(g);
		int px0 = (int) Math.round((bx0 + 2.5F) * s), px1 = (int) Math.round((bx0 + fw - 2.5F) * s);
		int py0 = (int) Math.round(by * s), py1 = (int) Math.round((by + 5) * s);
		int span = Math.max(1, (int) Math.round((bx1 - bx0) * s));
		g.pose().pushMatrix();
		g.pose().scale((float) (1 / s), (float) (1 / s));
		for (int x = px0; x < px1; x += 4) {
			float u = (x - px0) / (float) span;
			int c = hue(u * 0.6F - t * 0.12F);
			float shine = (float) Math.max(0, Math.cos((u - ((t * 0.45F) % 1.6F - 0.3F)) * 9F));
			c = Theme.lerp(c, 0xFFFFFFFF, Math.min(1F, shine * shine * 0.55F + flare * 0.5F));
			g.fill(x, py0, Math.min(px1, x + 4), py1, alpha(c, ease));
		}
		g.pose().popMatrix();
		g.pose().popMatrix();
	}
}
