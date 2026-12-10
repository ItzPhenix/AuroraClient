package net.aurora.boost.gui;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.compat.AuroraTexture;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class TitleBackdrop {
	private TitleBackdrop() {
	}

	private static final String DIR = "/assets/aurora_boost/textures/gui/";
	private static final String[] NAMES = {"base", "clouds", "ground", "clouds_soft", "ground_soft"};
	private static final double CYCLE = 170.0;
	private static final long START = System.nanoTime();
	private static final long WAIT_LIMIT = 6000L;

	private record Src(BufferedImage img, BufferedImage mask, BufferedImage clouds, BufferedImage sky) {
	}

	private record Built(int w, int h, int tileW, int band, int cloudX, int cloudY, NativeImage[] images) {
	}

	private static volatile Src src;
	private static volatile boolean failed;
	private static volatile boolean loading;
	private static volatile Built pending;
	private static volatile int buildW;
	private static volatile int buildH;
	private static Built live;
	private static int liveGen;
	private static int stage;
	private static int pendingGen;
	private static long waitStart;

	private static Identifier id(int gen, int layer) {
		return Identifier.fromNamespaceAndPath(AuroraBoost.MOD_ID, "title_" + NAMES[layer] + "_" + gen);
	}

	public static boolean wanted() {
		try {
			AuroraConfig c = AuroraConfig.get();
			return c.titleImage && c.auroraMenus;
		} catch (RuntimeException e) {
			return true;
		}
	}

	public static void preload() {
		if (loading || failed || !wanted()) return;
		loading = true;
		Thread t = new Thread(() -> {
			try {
				Src s = new Src(read("title_bg.jpg"), read("title_mask.png"), read("title_clouds.png"), read("title_sky.png"));
				if (s.img == null || s.mask == null || s.clouds == null || s.sky == null) {
					failed = true;
					return;
				}
				src = s;
			} catch (Throwable e) {
				AuroraBoost.LOGGER.warn("Hauptmenue-Bild nicht ladbar: {}", e.toString());
				failed = true;
			}
		}, "Aurora-Backdrop");
		t.setDaemon(true);
		t.setPriority(Thread.NORM_PRIORITY - 1);
		t.start();
	}

	private static BufferedImage read(String name) throws Exception {
		try (InputStream in = TitleBackdrop.class.getResourceAsStream(DIR + name)) {
			return in == null ? null : javax.imageio.ImageIO.read(in);
		}
	}

	private static synchronized void request(int w, int h) {
		Src s = src;
		if (s == null || w < 16 || h < 16) return;
		if (buildW == w && buildH == h) return;
		buildW = w;
		buildH = h;
		Thread t = new Thread(() -> {
			try {
				Built b = build(s, w, h);
				if (buildW == w && buildH == h) pending = b;
				else for (NativeImage n : b.images) n.close();
			} catch (Throwable e) {
				AuroraBoost.LOGGER.warn("Hauptmenue-Bild nicht vorbereitet: {}", e.toString());
				failed = true;
			}
		}, "Aurora-Backdrop-Build");
		t.setDaemon(true);
		t.setPriority(Thread.NORM_PRIORITY - 1);
		t.start();
	}

	private static BufferedImage scale(BufferedImage in, int sx, int sy, int sw, int sh, int w, int h, int type) {
		BufferedImage out = new BufferedImage(w, h, type);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.drawImage(in, 0, 0, w, h, sx, sy, sx + sw, sy + sh, null);
		g.dispose();
		return out;
	}

	private static BufferedImage pre(BufferedImage in) {
		if (in.getType() == BufferedImage.TYPE_INT_ARGB_PRE) return in;
		return scale(in, 0, 0, in.getWidth(), in.getHeight(), in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB_PRE);
	}

	private static BufferedImage blur(BufferedImage in, int w, int h) {
		BufferedImage cur = pre(in);
		int cw = cur.getWidth(), ch = cur.getHeight();
		int minW = Math.max(16, w / 12);
		while (cw / 2 >= minW) {
			cw /= 2;
			ch = Math.max(4, ch / 2);
			cur = scale(cur, 0, 0, cur.getWidth(), cur.getHeight(), cw, ch, BufferedImage.TYPE_INT_ARGB_PRE);
		}
		while (cw * 2 < w) {
			cw *= 2;
			ch *= 2;
			cur = scale(cur, 0, 0, cur.getWidth(), cur.getHeight(), cw, ch, BufferedImage.TYPE_INT_ARGB_PRE);
		}
		return scale(cur, 0, 0, cur.getWidth(), cur.getHeight(), w, h, BufferedImage.TYPE_INT_ARGB_PRE);
	}

	private static NativeImage nat(BufferedImage img, boolean opaque) {
		int w = img.getWidth(), h = img.getHeight();
		BufferedImage b = img.getType() == BufferedImage.TYPE_INT_ARGB || opaque ? img : scale(img, 0, 0, w, h, w, h, BufferedImage.TYPE_INT_ARGB);
		NativeImage n = new NativeImage(w, h, false);
		int[] row = new int[w];
		for (int y = 0; y < h; y++) {
			b.getRGB(0, y, w, 1, row, 0, w);
			for (int x = 0; x < w; x++) n.setPixel(x, y, opaque ? row[x] | 0xFF000000 : row[x]);
		}
		return n;
	}

	private static Built build(Src s, int w, int h) {
		int sw = s.img.getWidth(), sh = s.img.getHeight();
		double k = Math.max(w / (double) sw, h / (double) sh);
		double vw = w / k, vh = h / k;
		double cx = (sw - vw) / 2.0, cy = (sh - vh) / 2.0;
		BufferedImage img = scale(s.img, (int) Math.round(cx), (int) Math.round(cy), (int) Math.round(vw), (int) Math.round(vh), w, h, BufferedImage.TYPE_INT_RGB);
		double mk = s.mask.getWidth() / (double) sw;
		BufferedImage mask = scale(s.mask, (int) Math.round(cx * mk), (int) Math.round(cy * mk), (int) Math.round(vw * mk), (int) Math.round(vh * mk), w, h, BufferedImage.TYPE_BYTE_GRAY);
		BufferedImage ground = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		int[] rgb = new int[w];
		byte[] m = new byte[w];
		var raster = mask.getRaster();
		for (int y = 0; y < h; y++) {
			img.getRGB(0, y, w, 1, rgb, 0, w);
			raster.getDataElements(0, y, w, 1, m);
			for (int x = 0; x < w; x++) rgb[x] = ((255 - (m[x] & 0xFF)) << 24) | (rgb[x] & 0xFFFFFF);
			ground.setRGB(0, y, w, 1, rgb, 0, w);
		}
		double kk = s.sky.getWidth() / (double) sw;
		BufferedImage base = scale(s.sky, (int) Math.round(cx * kk), (int) Math.round(cy * kk), Math.max(1, (int) Math.round(vw * kk)), Math.max(1, (int) Math.round(vh * kk)), Math.max(8, w / 2), Math.max(8, h / 2), BufferedImage.TYPE_INT_RGB);
		int tileW = Math.max(16, (int) Math.round(s.clouds.getWidth() * k));
		int band = Math.max(4, (int) Math.round(s.clouds.getHeight() * k));
		BufferedImage cloudsPre = scale(pre(s.clouds), 0, 0, s.clouds.getWidth(), s.clouds.getHeight(), tileW, band, BufferedImage.TYPE_INT_ARGB_PRE);
		BufferedImage triple = new BufferedImage(tileW * 3, band, BufferedImage.TYPE_INT_ARGB_PRE);
		Graphics2D tg = triple.createGraphics();
		for (int i = 0; i < 3; i++) tg.drawImage(cloudsPre, i * tileW, 0, null);
		tg.dispose();
		int hw = Math.max(8, tileW / 2), hb = Math.max(4, band / 2);
		BufferedImage softTriple = blur(triple, hw * 3, hb);
		BufferedImage softClouds = softTriple.getSubimage(hw, 0, hw, hb);
		BufferedImage softGround = blur(pre(ground), Math.max(8, w / 2), Math.max(8, h / 2));
		int cloudX = (int) Math.round((sw - s.clouds.getWidth() - cx) * k);
		int cloudY = (int) Math.round(-cy * k);
		NativeImage[] out = {nat(base, true), nat(cloudsPre, false), nat(ground, false), nat(softClouds, false), nat(softGround, false)};
		return new Built(w, h, tileW, band, cloudX, cloudY, out);
	}

	private static void step() {
		Minecraft mc = Minecraft.getInstance();
		var win = mc == null ? null : mc.getWindow();
		if (win == null) return;
		if (src != null && (live == null || live.w != win.getWidth() || live.h != win.getHeight())) request(win.getWidth(), win.getHeight());
		Built p = pending;
		if (p == null) return;
		int gen = 1 - liveGen;
		if (live == null) gen = liveGen;
		if (stage == 0) pendingGen = gen;
		new AuroraTexture("aurora_title_" + NAMES[stage], p.images[stage]).register(id(pendingGen, stage));
		stage++;
		if (stage < NAMES.length) return;
		stage = 0;
		pending = null;
		if (live != null && pendingGen != liveGen) for (int i = 0; i < NAMES.length; i++) AuroraTexture.release(id(liveGen, i));
		live = p;
		liveGen = pendingGen;
		AuroraBoost.LOGGER.info("Hauptmenue-Bild bereit ({}x{})", p.w, p.h);
	}

	public static void tick() {
		if (!wanted() || failed) return;
		preload();
		step();
	}

	public static boolean settled() {
		if (!wanted() || failed) return true;
		if (live != null && pending == null) return true;
		if (waitStart == 0) waitStart = System.currentTimeMillis();
		return System.currentTimeMillis() - waitStart > WAIT_LIMIT;
	}

	public static boolean available() {
		return wanted() && !failed && live != null;
	}

	private static double offset(Built b) {
		double t = (System.nanoTime() - START) / 1e9;
		return (t / CYCLE % 1.0) * b.tileW;
	}

	private static void push(GuiGraphicsExtractor g, Built b) {
		var win = Minecraft.getInstance().getWindow();
		double s = win.getGuiScale();
		g.pose().pushMatrix();
		g.pose().scale((float) (win.getWidth() / (double) b.w / s), (float) (win.getHeight() / (double) b.h / s));
	}

	public static boolean draw(GuiGraphicsExtractor g) {
		tick();
		Built b = live;
		if (!available() || b == null) return false;
		push(g, b);
		g.blit(Compat.GUI_TEXTURED, id(liveGen, 0), 0, 0, 0F, 0F, b.w, b.h, b.w / 2, b.h / 2, b.w / 2, b.h / 2, 0xFFFFFFFF);
		int x = b.cloudX - (int) Math.round(offset(b));
		while (x > 0) x -= b.tileW;
		for (; x < b.w; x += b.tileW) g.blit(Compat.GUI_TEXTURED, id(liveGen, 1), x, b.cloudY, 0F, 0F, b.tileW, b.band, b.tileW, b.band, b.tileW, b.band, 0xFFFFFFFF);
		g.blit(Compat.GUI_TEXTURED, id(liveGen, 2), 0, 0, 0F, 0F, b.w, b.h, b.w, b.h, b.w, b.h, 0xFFFFFFFF);
		g.pose().popMatrix();
		return true;
	}

	public static void glass(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float radius) {
		Built b = live;
		if (!available() || b == null) return;
		var win = Minecraft.getInstance().getWindow();
		double sx = win.getGuiScale() * b.w / (double) win.getWidth(), sy = win.getGuiScale() * b.h / (double) win.getHeight();
		int px0 = (int) Math.round(x0 * sx), py0 = (int) Math.round(y0 * sy), px1 = (int) Math.round(x1 * sx), py1 = (int) Math.round(y1 * sy);
		int r = (int) Math.round(radius * sy);
		r = Math.min(r, Math.min((px1 - px0) / 2, (py1 - py0) / 2));
		int rows = 2 * r + 1;
		int[] bx0 = new int[rows], bx1 = new int[rows], by = new int[rows], bh = new int[rows];
		int n = 0;
		for (int dy = 0; dy < r; dy++) {
			double d = r - dy - 0.5;
			int inset = (int) Math.round(r - Math.sqrt(Math.max(0, (double) r * r - d * d)));
			bx0[n] = px0 + inset; bx1[n] = px1 - inset; by[n] = py0 + dy; bh[n++] = 1;
			bx0[n] = px0 + inset; bx1[n] = px1 - inset; by[n] = py1 - dy - 1; bh[n++] = 1;
		}
		bx0[n] = px0; bx1[n] = px1; by[n] = py0 + r; bh[n++] = py1 - py0 - 2 * r;
		push(g, b);
		int hw = b.w / 2, hh = b.h / 2;
		for (int i = 0; i < n; i++) half(g, id(liveGen, 0), bx0[i], by[i], bx1[i], bh[i], 0, 0, hw, hh, b.w, b.h);
		int cw = Math.max(8, b.tileW / 2), ch = Math.max(4, b.band / 2);
		int start = b.cloudX - (int) Math.round(offset(b));
		while (start > 0) start -= b.tileW;
		for (int i = 0; i < n; i++) {
			for (int x = start; x < b.w; x += b.tileW) half(g, id(liveGen, 3), bx0[i], by[i], bx1[i], bh[i], x, b.cloudY, cw, ch, x + b.tileW, b.cloudY + b.band);
		}
		for (int i = 0; i < n; i++) half(g, id(liveGen, 4), bx0[i], by[i], bx1[i], bh[i], 0, 0, hw, hh, b.w, b.h);
		g.pose().popMatrix();
	}

	private static void half(GuiGraphicsExtractor g, Identifier tex, int x0, int y, int x1, int h, int ox, int oy, int tw, int th, int ox1, int oy1) {
		int ix0 = Math.max(x0, ox), ix1 = Math.min(x1, ox1);
		int iy0 = Math.max(y, oy), iy1 = Math.min(y + h, oy1);
		if (ix1 <= ix0 || iy1 <= iy0) return;
		float u = (ix0 - ox) / 2F, v = (iy0 - oy) / 2F;
		int rw = Math.max(1, Math.round((ix1 - ix0) / 2F)), rh = Math.max(1, Math.round((iy1 - iy0) / 2F));
		g.blit(Compat.GUI_TEXTURED, tex, ix0, iy0, u, v, ix1 - ix0, iy1 - iy0, rw, rh, tw, th, 0xFFFFFFFF);
	}
}
