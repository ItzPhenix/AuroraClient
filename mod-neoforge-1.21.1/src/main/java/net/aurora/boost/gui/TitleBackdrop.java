package net.aurora.boost.gui;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicIntegerArray;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.compat.AuroraTexture;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.gui.sky.SkyModel;
import net.aurora.boost.gui.sky.SkyNoise;
import net.aurora.boost.gui.sky.SkyPainter;
import net.minecraft.client.Minecraft;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.system.MemoryUtil;

public final class TitleBackdrop {
	private TitleBackdrop() {
	}

	private static final String DIR = "/assets/aurora_boost/textures/gui/sky/";
	private static final long START = System.nanoTime();
	private static final long WAIT_LIMIT = 6000L;
	private static final long IDLE = 2000L;
	private static final long UNUSED = 90000L;
	private static final int UV = 1 << 16;
	private static final int STARS = 9000;
	private static final ResourceLocation SKY = tex("sky");
	private static final ResourceLocation SOFT = tex("sky_soft");
	private static final ResourceLocation LIGHTS = tex("sky_lights");
	private static final ResourceLocation MOON = tex("sky_moon");
	private static final ResourceLocation STAR = tex("sky_star");
	private static final ResourceLocation[] GROUND = new ResourceLocation[4];
	private static final ResourceLocation[] GROUND_SOFT = new ResourceLocation[4];

	static {
		for (int i = 0; i < 4; i++) {
			GROUND[i] = tex("ground_" + SkyModel.PHASES[i]);
			GROUND_SOFT[i] = tex("ground_soft_" + SkyModel.PHASES[i]);
		}
	}

	private record Ground(int phase, int w, int h, int[] px, int sw, int sh, int[] soft) {
	}

	private record Sprite(ResourceLocation id, int w, int h, int[] px) {
	}

	private static final boolean TEST = System.getProperty("aurora.boost.styletest") != null;
	private static int frameNo;
	private static volatile boolean failed;
	private static volatile boolean started;
	private static volatile SkyModel model;
	private static volatile int wantW;
	private static volatile int wantH;
	private static volatile long active;
	private static volatile SkyPainter.Frame pending;
	private static volatile SkyPainter.Frame live;
	private static final ConcurrentLinkedQueue<Object> UPLOADS = new ConcurrentLinkedQueue<>();
	private static final AtomicIntegerArray SENT = new AtomicIntegerArray(4);
	private static final boolean[] ready = new boolean[4];
	private static final long[] used = new long[4];
	private static int skyW;
	private static int skyH;
	private static int softW;
	private static int softH;
	private static boolean skyReady;
	private static boolean lightsReady;
	private static boolean moonReady;
	private static boolean starReady;
	private static long waitStart;
	private static float[] stars;

	private static ResourceLocation tex(String name) {
		return ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "title_" + name);
	}

	public static boolean wanted() {
		try {
			AuroraConfig c = AuroraConfig.get();
			return c.titleImage && c.auroraMenus;
		} catch (RuntimeException e) {
			return true;
		}
	}

	private static int timeMode() {
		try {
			return Math.max(0, Math.min(6, AuroraConfig.get().titleSkyTime));
		} catch (RuntimeException e) {
			return 0;
		}
	}

	private static double cover() {
		try {
			return SkyModel.COVER[Math.max(0, Math.min(3, AuroraConfig.get().titleClouds))];
		} catch (RuntimeException e) {
			return SkyModel.COVER[2];
		}
	}

	private static double now() {
		return (System.nanoTime() - START) / 1e9 + 4000;
	}

	public static synchronized void preload() {
		if (started || failed || !wanted()) return;
		started = true;
		active = System.currentTimeMillis();
		Thread t = new Thread(TitleBackdrop::run, "Aurora-Sky");
		t.setDaemon(true);
		t.setPriority(Thread.NORM_PRIORITY - 1);
		t.start();
	}

	private static BufferedImage read(String name) throws Exception {
		try (InputStream in = TitleBackdrop.class.getResourceAsStream(DIR + name)) {
			if (in == null) throw new IllegalStateException(name);
			return javax.imageio.ImageIO.read(in);
		}
	}

	private static String text(String name) throws Exception {
		try (InputStream in = TitleBackdrop.class.getResourceAsStream(DIR + name)) {
			if (in == null) throw new IllegalStateException(name);
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	private static void run() {
		SkyPainter painter;
		SkyPainter.Frame[] frames = {new SkyPainter.Frame(), new SkyPainter.Frame()};
		BufferedImage mask;
		try {
			SkyModel m = SkyModel.parse(text("sky.json"));
			SkyNoise noise = new SkyNoise();
			painter = new SkyPainter(m, noise);
			mask = read("mask.png");
			UPLOADS.add(lights(read("lights.jpg")));
			UPLOADS.add(moon(noise));
			UPLOADS.add(star());
			model = m;
		} catch (Throwable e) {
			AuroraBoost.LOGGER.warn("Hauptmenue-Himmel nicht ladbar: {}", e.toString());
			failed = true;
			return;
		}
		SkyModel m = model;
		int maskW = -1, maskH = -1;
		byte[] maskPx = null;
		while (!failed) {
			try {
				long ms = System.currentTimeMillis();
				int W = wantW, H = wantH;
				if (ms - active > IDLE || W < 16 || H < 16) {
					Thread.sleep(150);
					continue;
				}
				long t0 = System.nanoTime();
				double t = now();
				int mode = timeMode();
				double th = SkyModel.theta(mode, t);
				double[] w = SkyModel.weights(Math.sin(th));
				int key = (W << 16) | H;
				int build = -1;
				for (int p = 0; p < 4 && build < 0; p++) if ((w[p] > 0 || mode == 6) && SENT.get(p) != key) build = p;
				if (build >= 0 && (live != null || pending != null)) {
					if (maskW != W || maskH != H) {
						maskPx = scaleMask(mask, m, W, H);
						maskW = W;
						maskH = H;
					}
					UPLOADS.add(ground(build, m, maskPx, W, H));
					SENT.set(build, key);
					continue;
				}
				if (pending == null) {
					SkyPainter.Frame cur = live;
					SkyPainter.Frame f = frames[0] == cur ? frames[1] : frames[0];
					configure(f, m, W, H);
					painter.paint(f, t, th, w, cover());
					pending = f;
					if (TEST && ++frameNo % 40 == 0) AuroraBoost.LOGGER.info("STYLETEST Himmel {}x{} {} ms", f.bw, f.bh, (System.nanoTime() - t0) / 1_000_000L);
				}
				long spent = (System.nanoTime() - t0) / 1_000_000L;
				Thread.sleep(Math.max(8, Math.max(50 - spent, spent)));
			} catch (InterruptedException e) {
				return;
			} catch (Throwable e) {
				AuroraBoost.LOGGER.warn("Hauptmenue-Himmel Fehler: {}", e.toString());
				failed = true;
				return;
			}
		}
	}

	private static double[] crop(SkyModel m, int W, int H) {
		double k = Math.max(W / (double) m.w, H / (double) m.h);
		double vw = W / k, vh = H / k;
		return new double[] {k, (m.w - vw) / 2.0, (m.h - vh) / 2.0, vw, vh};
	}

	private static void configure(SkyPainter.Frame f, SkyModel m, int W, int H) {
		int bw = W <= 360 ? W : Math.max(360, Math.min(860, W / 3));
		int bh = Math.max(8, (int) Math.round(bw * H / (double) W));
		f.size(bw, bh);
		double[] c = crop(m, W, H);
		f.qx0 = c[1] / m.w;
		f.qy0 = c[2] / m.h;
		f.qdx = c[3] / m.w / bw;
		f.qdy = c[4] / m.h / bh;
	}

	private static BufferedImage scale(BufferedImage in, double sx, double sy, double sw, double sh, int w, int h, int type) {
		BufferedImage out = new BufferedImage(w, h, type);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.drawImage(in, 0, 0, w, h, (int) Math.round(sx), (int) Math.round(sy), (int) Math.round(sx + sw), (int) Math.round(sy + sh), null);
		g.dispose();
		return out;
	}

	private static byte[] scaleMask(BufferedImage mask, SkyModel m, int W, int H) {
		double[] c = crop(m, W, H);
		double mk = mask.getWidth() / (double) m.w;
		BufferedImage s = scale(mask, c[1] * mk, c[2] * mk, c[3] * mk, c[4] * mk, W, H, BufferedImage.TYPE_BYTE_GRAY);
		byte[] out = new byte[W * H];
		s.getRaster().getDataElements(0, 0, W, H, out);
		return out;
	}

	private static Ground ground(int phase, SkyModel m, byte[] mask, int W, int H) throws Exception {
		BufferedImage src = read("ground_" + SkyModel.PHASES[phase] + ".jpg");
		double[] c = crop(m, W, H);
		double k = src.getWidth() / (double) m.w;
		BufferedImage img = scale(src, c[1] * k, c[2] * k, c[3] * k, c[4] * k, W, H, BufferedImage.TYPE_INT_RGB);
		int[] rgb = new int[W * H];
		img.getRGB(0, 0, W, H, rgb, 0, W);
		int[] px = new int[W * H];
		int sw = Math.max(8, W / 6), sh = Math.max(8, H / 6);
		float[] ra = new float[sw * sh], ga = new float[sw * sh], ba = new float[sw * sh], aa = new float[sw * sh];
		float[] cnt = new float[sw * sh];
		for (int y = 0; y < H; y++) {
			int sy = Math.min(sh - 1, y * sh / H);
			for (int x = 0; x < W; x++) {
				int i = y * W + x;
				int a = mask[i] & 0xFF, v = rgb[i];
				int r = (v >> 16) & 0xFF, g = (v >> 8) & 0xFF, b = v & 0xFF;
				px[i] = (a << 24) | (b << 16) | (g << 8) | r;
				int j = sy * sw + Math.min(sw - 1, x * sw / W);
				float af = a / 255f;
				ra[j] += r * af;
				ga[j] += g * af;
				ba[j] += b * af;
				aa[j] += af;
				cnt[j]++;
			}
		}
		for (int j = 0; j < ra.length; j++) {
			float n = Math.max(1, cnt[j]);
			ra[j] /= n;
			ga[j] /= n;
			ba[j] /= n;
			aa[j] /= n;
		}
		int rad = Math.max(2, sw / 60);
		for (int pass = 0; pass < 3; pass++) {
			SkyPainter.box(ra, sw, sh, rad);
			SkyPainter.box(ga, sw, sh, rad);
			SkyPainter.box(ba, sw, sh, rad);
			SkyPainter.box(aa, sw, sh, rad);
		}
		int[] soft = new int[sw * sh];
		for (int j = 0; j < soft.length; j++) {
			float a = aa[j];
			if (a < 1e-3f) continue;
			int r = Math.min(255, Math.round(ra[j] / a)), g = Math.min(255, Math.round(ga[j] / a)), b = Math.min(255, Math.round(ba[j] / a));
			soft[j] = (Math.min(255, Math.round(a * 255)) << 24) | (b << 16) | (g << 8) | r;
		}
		return new Ground(phase, W, H, px, sw, sh, soft);
	}

	private static Sprite lights(BufferedImage img) {
		int w = img.getWidth(), h = img.getHeight();
		int[] rgb = img.getRGB(0, 0, w, h, null, 0, w);
		int[] px = new int[w * h];
		for (int i = 0; i < px.length; i++) {
			int v = rgb[i];
			int r = (v >> 16) & 0xFF, g = (v >> 8) & 0xFF, b = v & 0xFF;
			int a = Math.max(r, Math.max(g, b));
			if (a < 2) continue;
			px[i] = (a << 24) | ((b * 255 / a) << 16) | ((g * 255 / a) << 8) | (r * 255 / a);
		}
		return new Sprite(LIGHTS, w, h, px);
	}

	private static Sprite moon(SkyNoise n) {
		int s = 128;
		int[] px = new int[s * s];
		for (int y = 0; y < s; y++) {
			for (int x = 0; x < s; x++) {
				double lx = (x + 0.5) / s * 2 - 1, ly = (y + 0.5) / s * 2 - 1;
				double r = Math.sqrt(lx * lx + ly * ly);
				if (r > 1) continue;
				double cr = n.f5(lx * 2.3 + 3, ly * 2.3 + 3) * 0.55 + n.f5(lx * 6 + 9, ly * 6 + 9) * 0.25;
				double base = 0.82 + 0.18 * cr;
				double dark = 0.12 * ssm(0.55, 0.75, cr);
				double limb = 0.7 + 0.3 * Math.sqrt(Math.max(0, 1 - r * r));
				double rr = (0.93 * base - dark) * limb * 1.18, gg = (0.94 * base - dark) * limb * 1.18, bb = (0.97 * base - dark) * limb * 1.18;
				double a = ssm(1, 1 - 3.0 / s, r);
				int ai = (int) Math.round(a * 255);
				int c = 0xFFFFFF & abgr(rr, gg, bb);
				px[y * s + x] = (ai << 24) | c;
			}
		}
		return new Sprite(MOON, s, s, px);
	}

	private static Sprite star() {
		int s = 8;
		int[] px = new int[s * s];
		for (int y = 0; y < s; y++) {
			for (int x = 0; x < s; x++) {
				double dx = x + 0.5 - s / 2.0, dy = y + 0.5 - s / 2.0;
				double a = Math.exp(-(dx * dx + dy * dy) / 2.6);
				px[y * s + x] = ((int) Math.round(a * 255) << 24) | 0xFFFFFF;
			}
		}
		return new Sprite(STAR, s, s, px);
	}

	private static double ssm(double e0, double e1, double x) {
		double t = (x - e0) / (e1 - e0);
		t = t < 0 ? 0 : t > 1 ? 1 : t;
		return t * t * (3 - 2 * t);
	}

	private static int abgr(double r, double g, double b) {
		int ri = (int) (Math.max(0, Math.min(1, r)) * 255 + 0.5), gi = (int) (Math.max(0, Math.min(1, g)) * 255 + 0.5), bi = (int) (Math.max(0, Math.min(1, b)) * 255 + 0.5);
		return 0xFF000000 | (bi << 16) | (gi << 8) | ri;
	}

	private static NativeImage image(int w, int h, int[] px) {
		NativeImage n = new NativeImage(w, h, false);
		copy(n, px);
		return n;
	}

	private static void copy(NativeImage n, int[] px) {
		java.nio.IntBuffer buf = MemoryUtil.memIntBuffer(n.pixels, n.getWidth() * n.getHeight());
		for (int i = 0, len = n.getWidth() * n.getHeight(); i < len; i++) buf.put(i, net.aurora.boost.compat.Img.swap(px[i]));
	}

	private static void step() {
		Minecraft mc = Minecraft.getInstance();
		var win = mc == null ? null : mc.getWindow();
		if (win == null) return;
		wantW = win.getWidth();
		wantH = win.getHeight();
		active = System.currentTimeMillis();
		for (int i = 0; i < 3; i++) {
			Object o = UPLOADS.poll();
			if (o == null) break;
			if (o instanceof Sprite s) {
				AuroraTexture.smooth("aurora_" + s.id.getPath(), image(s.w, s.h, s.px)).register(s.id);
				if (s.id == LIGHTS) lightsReady = true;
				else if (s.id == MOON) moonReady = true;
				else starReady = true;
			} else if (o instanceof Ground gr) {
				new AuroraTexture("aurora_ground_" + gr.phase, image(gr.w, gr.h, gr.px)).register(GROUND[gr.phase]);
				AuroraTexture.smooth("aurora_ground_soft_" + gr.phase, image(gr.sw, gr.sh, gr.soft)).register(GROUND_SOFT[gr.phase]);
				ready[gr.phase] = true;
				used[gr.phase] = System.currentTimeMillis();
				break;
			}
		}
		SkyPainter.Frame f = pending;
		if (f != null) {
			upload(f);
			live = f;
			pending = null;
		}
		SkyPainter.Frame l = live;
		long ms = System.currentTimeMillis();
		if (l != null) {
			int lo = lo(l.w), hi = hi(l.w, lo);
			if (lo >= 0) used[lo] = ms;
			if (hi >= 0) used[hi] = ms;
		}
		for (int p = 0; p < 4; p++) {
			if (ready[p] && ms - used[p] > UNUSED && timeMode() != 6) {
				AuroraTexture.release(GROUND[p]);
				AuroraTexture.release(GROUND_SOFT[p]);
				ready[p] = false;
				SENT.set(p, 0);
			}
		}
	}

	private static AuroraTexture skyTex;
	private static AuroraTexture softTex;

	private static void upload(SkyPainter.Frame f) {
		if (skyTex == null || skyW != f.bw || skyH != f.bh) {
			skyTex = AuroraTexture.smooth("aurora_title_sky", image(f.bw, f.bh, f.px));
			skyTex.register(SKY);
			skyW = f.bw;
			skyH = f.bh;
		} else {
			copy(skyTex.getPixels(), f.px);
			skyTex.upload();
		}
		if (softTex == null || softW != f.sw || softH != f.sh) {
			softTex = AuroraTexture.smooth("aurora_title_sky_soft", image(f.sw, f.sh, f.soft));
			softTex.register(SOFT);
			softW = f.sw;
			softH = f.sh;
		} else {
			copy(softTex.getPixels(), f.soft);
			softTex.upload();
		}
		skyReady = true;
	}

	public static void tick() {
		if (!wanted() || failed) return;
		preload();
		step();
	}

	private static int lo(double[] w) {
		for (int i = 0; i < 4; i++) if (w[i] > 0) return i;
		return 3;
	}

	private static int hi(double[] w, int lo) {
		return lo < 3 && w[lo + 1] > 0 ? lo + 1 : -1;
	}

	private static int nearest(int p) {
		if (ready[p]) return p;
		for (int d = 1; d < 4; d++) {
			if (p - d >= 0 && ready[p - d]) return p - d;
			if (p + d < 4 && ready[p + d]) return p + d;
		}
		return -1;
	}

	public static boolean settled() {
		if (!wanted() || failed) return true;
		SkyPainter.Frame l = live;
		if (skyReady && l != null && ready[lo(l.w)] && lightsReady) return true;
		if (waitStart == 0) waitStart = System.currentTimeMillis();
		return System.currentTimeMillis() - waitStart > WAIT_LIMIT;
	}

	public static boolean available() {
		if (!wanted() || failed || !skyReady || live == null) return false;
		for (boolean b : ready) if (b) return true;
		return false;
	}

	private static void push(GuiGraphicsExtractor g) {
		double s = Minecraft.getInstance().getWindow().getGuiScale();
		g.pose().pushMatrix();
		g.pose().scale((float) (1 / s), (float) (1 / s));
	}

	private static void quad(GuiGraphicsExtractor g, ResourceLocation tex, int x, int y, int w, int h, double u0, double v0, double u1, double v1, int color) {
		if (w <= 0 || h <= 0) return;
		g.blit(Compat.GUI_TEXTURED, tex, x, y, (float) (u0 * UV), (float) (v0 * UV), w, h, (int) Math.round((u1 - u0) * UV), (int) Math.round((v1 - v0) * UV), UV, UV, color);
	}

	private static int white(double a) {
		return ((int) Math.round(Math.max(0, Math.min(1, a)) * 255) << 24) | 0xFFFFFF;
	}

	private static double lightsAlpha(double[] w, double t) {
		double flick = 0.94 + 0.04 * Math.sin(t * 7.3) * Math.sin(t * 3.1 + 1.7) + 0.02 * Math.sin(t * 13.7);
		return Math.min(1, w[0] + w[1] * 0.55) * flick;
	}

	private static void genStars() {
		Random r = new Random(7);
		stars = new float[STARS * 8];
		for (int i = 0; i < STARS; i++) {
			double z = r.nextDouble() * 2 - 1, phi = r.nextDouble() * Math.PI * 2, rr = Math.sqrt(1 - z * z);
			double u = r.nextDouble();
			double br = 0.18 + 1.3 * u * u * u * u;
			double tint = r.nextDouble();
			int o = i * 8;
			stars[o] = (float) (rr * Math.cos(phi));
			stars[o + 1] = (float) z;
			stars[o + 2] = (float) (rr * Math.sin(phi));
			stars[o + 3] = (float) br;
			stars[o + 4] = (float) (1.5 + r.nextDouble() * 3.5);
			stars[o + 5] = (float) (r.nextDouble() * 40);
			stars[o + 6] = (float) tint;
			stars[o + 7] = (float) (u * u);
		}
	}

	public static boolean draw(GuiGraphicsExtractor g) {
		tick();
		SkyPainter.Frame f = live;
		SkyModel m = model;
		if (!available() || f == null || m == null) return false;
		var win = Minecraft.getInstance().getWindow();
		int W = win.getWidth(), H = win.getHeight();
		double[] c = crop(m, W, H);
		double t = now();
		push(g);
		quad(g, SKY, 0, 0, W, H, 0, 0, 1, 1, 0xFFFFFFFF);
		double night = f.w[0] + f.w[1] * 0.45;
		if (night > 0.01 && starReady) {
			drawStars(g, f, m, c, t, night, H);
			drawMeteor(g, m, c, t, night, H);
		}
		if (moonReady) drawMoon(g, f, m, c);
		int lo = lo(f.w), hi = hi(f.w, lo);
		int base = nearest(lo);
		if (base >= 0) quad(g, GROUND[base], 0, 0, W, H, 0, 0, 1, 1, 0xFFFFFFFF);
		if (hi >= 0 && ready[hi] && hi != base) quad(g, GROUND[hi], 0, 0, W, H, 0, 0, 1, 1, white(f.w[hi]));
		double la = lightsAlpha(f.w, t);
		if (lightsReady && la > 0.004) quad(g, LIGHTS, 0, 0, W, H, c[1] / m.w, c[2] / m.h, (c[1] + c[3]) / m.w, (c[2] + c[4]) / m.h, white(la));
		g.pose().popMatrix();
		return true;
	}

	private static void sprite(GuiGraphicsExtractor g, ResourceLocation id, double x, double y, double size, int color) {
		g.pose().pushMatrix();
		g.pose().translate((float) (x - size / 2), (float) (y - size / 2));
		g.pose().scale((float) (size / 16.0), (float) (size / 16.0));
		quad(g, id, 0, 0, 16, 16, 0, 0, 1, 1, color);
		g.pose().popMatrix();
	}

	private static void drawStars(GuiGraphicsExtractor g, SkyPainter.Frame f, SkyModel m, double[] c, double t, double night, int H) {
		if (stars == null) genStars();
		double a = -t * 0.0035;
		double ax = -0.35, ay = 0.75, az = -0.55, al = Math.sqrt(ax * ax + ay * ay + az * az);
		ax /= al;
		ay /= al;
		az /= al;
		double ca = Math.cos(a), sa = Math.sin(a);
		double k = c[0];
		double unit = Math.max(1.0, H / 1440.0 * 2.0);
		double[] d = new double[3];
		for (int i = 0; i < STARS; i++) {
			int o = i * 8;
			double sx = stars[o], sy = stars[o + 1], sz = stars[o + 2];
			double dot = ax * sx + ay * sy + az * sz;
			double cx = ay * sz - az * sy, cy = az * sx - ax * sz, cz = ax * sy - ay * sx;
			d[0] = sx * ca + cx * sa + ax * dot * (1 - ca);
			d[1] = sy * ca + cy * sa + ay * dot * (1 - ca);
			d[2] = sz * ca + cz * sa + az * dot * (1 - ca);
			if (d[1] <= 0.0 || d[2] < 0) continue;
			double[] q = m.project(d);
			double px = (q[0] * m.w - c[1]) * k, py = (q[1] * m.h - c[2]) * k;
			if (px < -4 || py < -4 || px > c[3] * k + 4 || py > c[4] * k + 4) continue;
			double tw = 0.65 + 0.35 * Math.sin(t * stars[o + 4] + stars[o + 5]);
			double alpha = stars[o + 3] * tw * night * (1 - f.cloudAt(q[0], q[1])) * ssm(0.0, 0.12, d[1]);
			if (alpha < 0.03) continue;
			double tint = stars[o + 6];
			int rgb = tint < 0.15 ? 0xFFE6CC : tint > 0.8 ? 0xCCDDFF : 0xF2F7FF;
			int col = ((int) Math.round(Math.min(1, alpha) * 255) << 24) | rgb;
			double size = unit * (1.6 + 2.2 * stars[o + 7]);
			sprite(g, STAR, px, py, size, col);
		}
	}

	private static double h11(double n) {
		double v = Math.sin(n) * 43758.5453123;
		return v - Math.floor(v);
	}

	private static void drawMeteor(GuiGraphicsExtractor g, SkyModel m, double[] c, double t, double night, int H) {
		double per = Math.floor(t / 23), pt = t - per * 23;
		if (h11(per) <= 0.45 || pt >= 1.1) return;
		double asp = m.aspect;
		double a0x = 0.15 + 0.7 * h11(per + 1), a0y = 0.05 + 0.25 * h11(per + 2);
		double dx = h11(per + 3) > 0.5 ? 1 : -1, dy = 0.45 + 0.3 * h11(per + 4);
		double dl = Math.hypot(dx, dy);
		dx /= dl;
		dy /= dl;
		double hx = (a0x + dx * pt * 0.34) * asp, hy = a0y + dy * pt * 0.34;
		double vx = dx * asp, vy = dy, vl = Math.hypot(vx, vy);
		vx /= vl;
		vy /= vl;
		double k = c[0];
		double unit = Math.max(1.0, H / 1440.0 * 2.0);
		double fade = (1 - pt / 1.1) * night * 1.4;
		int n = 56;
		for (int i = 0; i < n; i++) {
			double along = 0.22 * i / (double) n;
			double qx = (hx - vx * along) / asp, qy = hy - vy * along;
			double alpha = Math.min(1, (1 - along / 0.22) * fade);
			if (alpha < 0.02) continue;
			double px = (qx * m.w - c[1]) * k, py = (qy * m.h - c[2]) * k;
			sprite(g, STAR, px, py, unit * (2.6 - 1.4 * along / 0.22), ((int) Math.round(alpha * 255) << 24) | 0xF2F6FF);
		}
	}

	private static void drawMoon(GuiGraphicsExtractor g, SkyPainter.Frame f, SkyModel m, double[] c) {
		double[] s = SkyModel.body(f.theta), mo = SkyModel.body(f.theta - Math.PI);
		double moonUp = ssm(-0.05, 0.1, mo[1]) * ssm(0.02, -0.12, s[1]);
		if (moonUp < 0.01) return;
		double[] q = m.project(mo);
		double k = c[0];
		double px = (q[0] * m.w - c[1]) * k, py = (q[1] * m.h - c[2]) * k;
		double r = 0.021 / SkyModel.FOV * m.h * k;
		double alpha = moonUp * (1 - 0.85 * f.cloudAt(q[0], q[1]));
		sprite(g, MOON, px, py, r * 2, white(alpha));
	}

	public static void glass(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float radius) {
		SkyPainter.Frame f = live;
		SkyModel m = model;
		if (!available() || f == null || m == null) return;
		var win = Minecraft.getInstance().getWindow();
		int W = win.getWidth(), H = win.getHeight();
		double gs = win.getGuiScale();
		int px0 = (int) Math.round(x0 * gs), py0 = (int) Math.round(y0 * gs), px1 = (int) Math.round(x1 * gs), py1 = (int) Math.round(y1 * gs);
		if (px1 <= px0 || py1 <= py0) return;
		int r = (int) Math.round(radius * gs);
		r = Math.max(0, Math.min(r, Math.min((px1 - px0) / 2, (py1 - py0) / 2)));
		int rows = 2 * r + 1;
		int[] bx0 = new int[rows], bx1 = new int[rows], by = new int[rows], bh = new int[rows];
		int n = 0;
		for (int dy = 0; dy < r; dy++) {
			double d = r - dy - 0.5;
			int inset = (int) Math.round(r - Math.sqrt(Math.max(0, (double) r * r - d * d)));
			bx0[n] = px0 + inset;
			bx1[n] = px1 - inset;
			by[n] = py0 + dy;
			bh[n++] = 1;
			bx0[n] = px0 + inset;
			bx1[n] = px1 - inset;
			by[n] = py1 - dy - 1;
			bh[n++] = 1;
		}
		bx0[n] = px0;
		bx1[n] = px1;
		by[n] = py0 + r;
		bh[n++] = py1 - py0 - 2 * r;
		double[] c = crop(m, W, H);
		int lo = lo(f.w), hi = hi(f.w, lo);
		int base = nearest(lo);
		double la = lightsAlpha(f.w, now());
		push(g);
		for (int i = 0; i < n; i++) region(g, SOFT, bx0[i], by[i], bx1[i], bh[i], W, H, 0, 0, 1, 1, 0xFFFFFFFF);
		if (base >= 0) for (int i = 0; i < n; i++) region(g, GROUND_SOFT[base], bx0[i], by[i], bx1[i], bh[i], W, H, 0, 0, 1, 1, 0xFFFFFFFF);
		if (hi >= 0 && ready[hi] && hi != base) for (int i = 0; i < n; i++) region(g, GROUND_SOFT[hi], bx0[i], by[i], bx1[i], bh[i], W, H, 0, 0, 1, 1, white(f.w[hi]));
		if (lightsReady && la > 0.004) {
			double u0 = c[1] / m.w, v0 = c[2] / m.h, u1 = (c[1] + c[3]) / m.w, v1 = (c[2] + c[4]) / m.h;
			for (int i = 0; i < n; i++) region(g, LIGHTS, bx0[i], by[i], bx1[i], bh[i], W, H, u0, v0, u1, v1, white(la * 0.8));
		}
		g.pose().popMatrix();
	}

	private static void region(GuiGraphicsExtractor g, ResourceLocation tex, int x0, int y, int x1, int h, int W, int H, double u0, double v0, double u1, double v1, int color) {
		int ix0 = Math.max(0, x0), ix1 = Math.min(W, x1), iy0 = Math.max(0, y), iy1 = Math.min(H, y + h);
		if (ix1 <= ix0 || iy1 <= iy0) return;
		double su = (u1 - u0) / W, sv = (v1 - v0) / H;
		quad(g, tex, ix0, iy0, ix1 - ix0, iy1 - iy0, u0 + ix0 * su, v0 + iy0 * sv, u0 + ix1 * su, v0 + iy1 * sv, color);
	}
}
