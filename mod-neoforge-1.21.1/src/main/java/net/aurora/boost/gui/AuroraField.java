package net.aurora.boost.gui;

import com.mojang.blaze3d.platform.NativeImage;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.compat.AuroraTexture;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.system.MemoryUtil;

final class AuroraField {
	static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "world_loading_field");
	private static final int[] HUES = {0x3DFFB0, 0x22E3C8, 0x22B8EE, 0x8B7BFA, 0xC46CF2, 0x3DFFB0};
	private static final Object LOCK = new Object();
	private static final Frame[] FRAMES = {new Frame(), new Frame(), new Frame()};
	private static volatile Frame live;
	private static Frame uploading;
	private static volatile long activeUntil;
	private static volatile int wantW;
	private static volatile int wantH;
	private static volatile float wantP;
	private static volatile float wantFlare;
	private static volatile float wantEase;
	private static Thread worker;
	private static AuroraTexture tex;
	private static int texW;
	private static int texH;
	private static Frame shown;
	private static volatile float wantT;
	private static volatile int wantSeq;
	private static int paintedSeq = -1;

	private static final class Frame {
		int w;
		int h;
		int[] px;
		float[] r;
		float[] g;
		float[] b;

		void size(int w, int h) {
			if (this.w == w && this.h == h && px != null) return;
			this.w = w;
			this.h = h;
			px = new int[w * h];
			r = new float[h];
			g = new float[h];
			b = new float[h];
		}
	}

	private AuroraField() {
	}

	static void want(int screenW, int screenH, float t, float p, float flare, float ease) {
		int bw = Math.max(160, Math.min(900, screenW / 2));
		int bh = Math.max(90, Math.round(bw * screenH / (float) Math.max(1, screenW)));
		wantW = bw;
		wantH = bh;
		wantP = p;
		wantFlare = flare;
		wantEase = ease;
		wantT = t;
		wantSeq++;
		activeUntil = System.nanoTime() + 400_000_000L;
		if (worker == null) {
			worker = new Thread(AuroraField::run, "Aurora-WorldLoading");
			worker.setDaemon(true);
			worker.setPriority(Thread.NORM_PRIORITY);
			worker.start();
		}
	}

	static boolean draw(GuiGraphicsExtractor g, int W, int H) {
		Frame f;
		synchronized (LOCK) {
			f = live;
			if (f != null && f != shown) uploading = f;
		}
		if (f == null) return false;
		if (f != shown) {
			try {
				if (tex == null || texW != f.w || texH != f.h) {
					if (tex != null) AuroraTexture.release(TEX);
					NativeImage n = new NativeImage(f.w, f.h, false);
					copy(n, f.px);
					tex = AuroraTexture.smooth("aurora_world_loading", n);
					tex.register(TEX);
					texW = f.w;
					texH = f.h;
				} else {
					copy(tex.getPixels(), f.px);
					tex.upload();
				}
				shown = f;
			} finally {
				synchronized (LOCK) {
					uploading = null;
				}
			}
		}
		g.blit(Compat.GUI_TEXTURED, TEX, 0, 0, 0F, 0F, W, H, texW, texH, texW, texH);
		return true;
	}

	private static void copy(NativeImage n, int[] px) {
		java.nio.IntBuffer buf = MemoryUtil.memIntBuffer(n.pixels, n.getWidth() * n.getHeight());
		for (int i = 0, len = n.getWidth() * n.getHeight(); i < len; i++) buf.put(i, net.aurora.boost.compat.Img.swap(px[i]));
	}

	private static void run() {
		while (true) {
			try {
				long start = System.nanoTime();
				if (start > activeUntil || paintedSeq == wantSeq) {
					Thread.sleep(start > activeUntil ? 40 : 2);
					continue;
				}
				Frame f;
				synchronized (LOCK) {
					f = FRAMES[0];
					for (Frame c : FRAMES) if (c != live && c != uploading) {
						f = c;
						break;
					}
				}
				paintedSeq = wantSeq;
				f.size(wantW, wantH);
				paint(f, wantT, wantP, wantFlare, wantEase);
				synchronized (LOCK) {
					live = f;
				}
				long spent = (System.nanoTime() - start) / 1_000_000L;
				if (spent < 4) Thread.sleep(1);
			} catch (InterruptedException e) {
				return;
			} catch (RuntimeException e) {
				AuroraBoost.LOGGER.warn("Polarlicht-Ladebild: {}", e.toString());
				try {
					Thread.sleep(500);
				} catch (InterruptedException ie) {
					return;
				}
			}
		}
	}

	private static float clamp(float v) {
		return v < 0F ? 0F : v > 1F ? 1F : v;
	}

	private static int hue(float u) {
		u = u - (float) Math.floor(u);
		float p = u * (HUES.length - 1);
		int i = Math.min(HUES.length - 2, (int) p);
		return lerp(HUES[i], HUES[i + 1], p - i);
	}

	private static int lerp(int a, int b, float t) {
		int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
		int br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
		return Math.round(ar + (br - ar) * t) << 16 | Math.round(ag + (bg - ag) * t) << 8 | Math.round(ab + (bb - ab) * t);
	}

	private static float cr(int c) {
		return (c >> 16 & 255) / 255F;
	}

	private static float cg(int c) {
		return (c >> 8 & 255) / 255F;
	}

	private static float cb(int c) {
		return (c & 255) / 255F;
	}

	private static void over(Frame f, int y, float r, float g, float b, float a) {
		if (a <= 0F) return;
		if (a > 1F) a = 1F;
		float k = 1F - a;
		f.r[y] = f.r[y] * k + r * a;
		f.g[y] = f.g[y] * k + g * a;
		f.b[y] = f.b[y] * k + b * a;
	}

	private static void paint(Frame f, float t, float p, float flare, float ease) {
		int W = f.w, H = f.h;
		float spread = 0.32F + 0.8F * p + flare;
		float power = (0.6F + 0.4F * p) * (1F + 0.7F * flare);
		float glow = 0.5F + 0.5F * (float) Math.sin(t * 0.7F);
		float horizonA = 0.08F + 0.08F * p + 0.04F * glow + 0.2F * flare;
		int hz0 = Math.round(H * 0.62F), hz1 = Math.round(H * 0.84F);
		int rim = Math.max(1, Math.round(H * 0.003F));
		for (int x = 0; x < W; x++) {
			float u = (x + 0.5F) / W;
			for (int y = 0; y < H; y++) {
				float v = y / (float) H;
				float r = 0x01 / 255F + (0x0C - 0x01) / 255F * v;
				float g = 0x03 / 255F + (0x12 - 0x03) / 255F * v;
				float b = 0x0A / 255F + (0x30 - 0x0A) / 255F * v;
				if (v > 0.5F) {
					float a = (v - 0.5F) * 2F * 0.5F;
					r = r * (1 - a) + 0x2A / 255F * a;
					g = g * (1 - a) + 0x14 / 255F * a;
					b = b * (1 - a) + 0x50 / 255F * a;
				}
				f.r[y] = r;
				f.g[y] = g;
				f.b[y] = b;
			}
			float mask = clamp((spread - Math.abs(u - 0.5F) * 2F) / 0.25F);
			if (mask > 0F) for (int layer = 0; layer < 3; layer++) {
				float vis = clamp(p * 3.2F - layer * 0.9F + 0.8F) + flare;
				if (vis <= 0F) continue;
				float sp = 1F + layer * 0.35F + flare * 1.5F;
				float baseY = H * (0.46F - layer * 0.07F);
				float amp = H * (0.07F + layer * 0.015F);
				float len = H * (0.30F - layer * 0.04F) * (0.8F + 0.2F * p + 0.25F * flare);
				float strength = (layer == 0 ? 0.95F : layer == 1 ? 0.75F : 0.55F) * Math.min(1F, vis) * power;
				float drift = t * 0.018F * sp;
				float wave = (float) (Math.sin(u * 5.3 + t * 0.31 * sp + layer * 1.7) * 0.6 + Math.sin(u * 11.7 - t * 0.47 * sp + layer) * 0.28 + Math.sin(u * 23.1 + t * 0.9) * 0.12);
				float yb = baseY + wave * amp;
				float band = (float) (0.5 + 0.5 * Math.sin(u * 7.1 - t * 0.23 * sp + layer * 2.3));
				float band2 = (float) (0.5 + 0.5 * Math.sin(u * 17.3 + t * 0.41 + layer * 0.9));
				float shape = (0.18F + 0.82F * band * band) * (0.6F + 0.4F * band2);
				float rays = 0.62F + 0.38F * (float) Math.abs(Math.sin(u * 160F + t * 1.9F + layer * 4F + Math.sin(u * 31F - t * 0.8F) * 2.0));
				float a = Math.min(1F, shape * rays * strength * mask);
				if (a < 0.015F) continue;
				float l = len * (0.65F + 0.55F * band2);
				int col = hue(u * 0.55F + layer * 0.18F + drift);
				if (flare > 0F) col = lerp(col, 0xFFFFFF, flare * 0.18F);
				int top = lerp(col, 0xB46CF2, 0.65F);
				int core = lerp(col, 0xFFFFFF, 0.4F);
				int edge = lerp(col, 0xFFFFFF, 0.5F);
				float yt = yb - l;
				int y0 = Math.max(0, (int) Math.floor(yt)), y1 = Math.min(H, (int) Math.ceil(yb + H * 0.10F));
				float coreTop = yb - l * 0.3F, edgeLen = Math.max(1.5F, H * 0.008F), glowLen = H * 0.10F;
				float colR = cr(col), colG = cg(col), colB = cb(col);
				for (int y = y0; y < y1; y++) {
					float py = y + 0.5F;
					if (py < yb) {
						float k = (py - yt) / l;
						if (k > 0F) {
							over(f, y, cr(top) + (colR - cr(top)) * k, cg(top) + (colG - cg(top)) * k, cb(top) + (colB - cb(top)) * k, a * k);
							if (py >= coreTop) {
								float k2 = (py - coreTop) / (l * 0.3F);
								over(f, y, cr(core), cg(core), cb(core), Math.min(1F, a * 0.7F) * k2);
							}
						}
					} else {
						float d = py - yb;
						over(f, y, colR, colG, colB, a * 0.32F * (1F - d / glowLen));
						if (d < edgeLen) over(f, y, cr(edge), cg(edge), cb(edge), Math.min(1F, a * 1.1F) * (1F - d / edgeLen));
					}
				}
			}
			for (int y = hz0; y < hz1 && y < H; y++) over(f, y, 0x2A / 255F, 0xD8 / 255F, 0xC0 / 255F, horizonA * (y - hz0) / (float) (hz1 - hz0));
			int r1 = Math.round(H * (0.80F + 0.035F * (float) Math.sin(u * 4.1 + 0.6) + 0.02F * (float) Math.sin(u * 11.3 + 2.0) + 0.008F * (float) Math.sin(u * 37.0)));
			int r2 = Math.round(H * (0.87F + 0.025F * (float) Math.sin(u * 6.7 + 1.3) + 0.012F * (float) Math.sin(u * 19.0 + 0.4)));
			for (int y = Math.max(0, r1); y < H; y++) {
				float k = (y - r1) / (float) Math.max(1, H - r1);
				f.r[y] = (0x07 + (0x03 - 0x07) * k) / 255F;
				f.g[y] = (0x0A + (0x04 - 0x0A) * k) / 255F;
				f.b[y] = (0x18 + (0x09 - 0x18) * k) / 255F;
			}
			int rc = hue(u * 0.55F + t * 0.02F);
			float ra = 0.10F + 0.15F * p + 0.3F * flare;
			for (int y = Math.max(0, r1); y < Math.min(H, r1 + rim); y++) over(f, y, cr(rc), cg(rc), cb(rc), ra * (1F - (y - r1) / (float) rim));
			for (int y = Math.max(0, r2); y < H; y++) {
				float k = (y - r2) / (float) Math.max(1, H - r2);
				f.r[y] = (0x03 + (0x01 - 0x03) * k) / 255F;
				f.g[y] = (0x05 + (0x02 - 0x05) * k) / 255F;
				f.b[y] = (0x0C + (0x04 - 0x0C) * k) / 255F;
			}
			int row = x;
			for (int y = 0; y < H; y++) {
				float r = f.r[y], g = f.g[y], b = f.b[y];
				if (flare > 0F) {
					float v = y / (float) H;
					float a = 0.10F * flare * (1 - v) + 0.06F * flare * v;
					float tr = (0x7C + (0xB4 - 0x7C) * v) / 255F, tg = (0xFF + (0x8C - 0xFF) * v) / 255F, tb = (0xD8 + (0xFF - 0xD8) * v) / 255F;
					r = r * (1 - a) + tr * a;
					g = g * (1 - a) + tg * a;
					b = b * (1 - a) + tb * a;
				}
				int ir = Math.min(255, Math.round(r * ease * 255F)), ig = Math.min(255, Math.round(g * ease * 255F)), ib = Math.min(255, Math.round(b * ease * 255F));
				f.px[y * W + row] = 0xFF000000 | ib << 16 | ig << 8 | ir;
			}
		}
	}
}
