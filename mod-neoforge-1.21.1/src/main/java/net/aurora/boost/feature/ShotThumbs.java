package net.aurora.boost.feature;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.aurora.boost.AuroraBoost;
import net.minecraft.client.Minecraft;
import net.aurora.boost.compat.AuroraTexture;
import net.minecraft.resources.ResourceLocation;

public final class ShotThumbs {
	public record Thumb(ResourceLocation id, int w, int h) {
	}

	private static final int MAX_CACHED = 64;
	private static final ExecutorService POOL = Executors.newFixedThreadPool(2, r -> {
		Thread t = new Thread(r, "aurora-shots");
		t.setDaemon(true);
		return t;
	});
	private static final Map<String, Thumb> READY = new LinkedHashMap<>(16, 0.75F, true);
	private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();
	private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();
	private static int counter;

	private ShotThumbs() {
	}

	public static File dir() {
		return new File(Minecraft.getInstance().gameDirectory, "screenshots");
	}

	public static List<File> list() {
		File[] files = dir().listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".png"));
		List<File> out = new ArrayList<>();
		if (files != null) out.addAll(List.of(files));
		out.sort(Comparator.comparingLong(File::lastModified).reversed());
		return out;
	}

	private static String key(File f, int w, int h, boolean cover) {
		return f.getAbsolutePath() + "@" + w + "x" + h + (cover ? "c" : "f") + "@" + f.lastModified();
	}

	public static synchronized Thumb get(File f, int maxW) {
		return get(f, maxW, 0, false);
	}

	public static synchronized Thumb get(File f, int boxW, int boxH, boolean cover) {
		String k = key(f, boxW, boxH, cover);
		Thumb t = READY.get(k);
		if (t != null) return t;
		if (FAILED.contains(k) || !LOADING.add(k)) return null;
		POOL.execute(() -> {
			try {
				BufferedImage src = javax.imageio.ImageIO.read(f);
				if (src == null) throw new java.io.IOException("leer");
				int sw = src.getWidth(), sh = src.getHeight();
				int w, h;
				if (cover && boxH > 0) {
					w = boxW;
					h = boxH;
				} else if (boxH > 0) {
					double sc = Math.min(1.0, Math.min(boxW / (double) sw, boxH / (double) sh));
					w = Math.max(1, (int) Math.round(sw * sc));
					h = Math.max(1, (int) Math.round(sh * sc));
				} else {
					w = Math.min(boxW, sw);
					h = Math.max(1, Math.round(sh * (w / (float) sw)));
				}
				int cw = sw, ch = sh;
				if (cover && boxH > 0) {
					if (sw * (long) h > sh * (long) w) cw = Math.max(1, (int) Math.round(sh * (double) w / h));
					else ch = Math.max(1, (int) Math.round(sw * (double) h / w));
				}
				int cx0 = (sw - cw) / 2, cy0 = (sh - ch) / 2;
				BufferedImage cur = src.getSubimage(cx0, cy0, cw, ch);
				while (cur.getWidth() >= w * 2 && cur.getHeight() >= h * 2) {
					BufferedImage half = new BufferedImage(cur.getWidth() / 2, cur.getHeight() / 2, BufferedImage.TYPE_INT_ARGB);
					var hg = half.createGraphics();
					hg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
					hg.drawImage(cur, 0, 0, half.getWidth(), half.getHeight(), null);
					hg.dispose();
					cur = half;
				}
				BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
				var g = out.createGraphics();
				g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
				g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
				g.drawImage(cur, 0, 0, w, h, null);
				g.dispose();
				int[] px = out.getRGB(0, 0, w, h, null, 0, w);
				Minecraft.getInstance().execute(() -> register(k, px, w, h));
			} catch (Exception | LinkageError e) {
				AuroraBoost.LOGGER.debug("Screenshot-Vorschau fehlgeschlagen: {}", e.toString());
				FAILED.add(k);
				LOADING.remove(k);
			}
		});
		return null;
	}

	private static synchronized void register(String k, int[] px, int w, int h) {
		Minecraft mc = Minecraft.getInstance();
		try {
			String name = "shot" + counter++;
			AuroraTexture t = new AuroraTexture("aurora_" + name, w, h);
			var pix = t.getPixels();
			for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) net.aurora.boost.compat.Img.set(pix, x, y, px[y * w + x]);
			t.upload();
			ResourceLocation id = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "shots/" + name);
			t.register(id);
			READY.put(k, new Thumb(id, w, h));
			while (READY.size() > MAX_CACHED) {
				var it = READY.entrySet().iterator();
				var e = it.next();
				it.remove();
				try {
					mc.getTextureManager().release(e.getValue().id());
				} catch (RuntimeException | LinkageError ignored) {
				}
			}
		} finally {
			LOADING.remove(k);
		}
	}
}
