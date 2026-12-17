package net.aurora.boost.feature;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.function.Consumer;
import net.aurora.boost.config.AuroraConfig;

public final class HitColor {
	private HitColor() {
	}

	private static Consumer<NativeImage> writer;
	private static int applied = Integer.MIN_VALUE;

	public static void capture(Consumer<NativeImage> w) {
		writer = w;
		applied = Integer.MIN_VALUE;
		apply();
	}

	public static void apply() {
		if (writer == null) return;
		AuroraConfig c = AuroraConfig.get();
		int rgb = c.hitColorCustom ? c.hitColor & 0xFFFFFF : 0xFF0000;
		int alpha = c.hitColorCustom ? Math.max(0, Math.min(255, c.hitColorAlpha * 255 / 100)) : 0xB2;
		int key = rgb ^ (alpha << 24);
		if (key == applied) return;
		applied = key;
		int argb = (alpha << 24) | rgb;
		try (NativeImage img = new NativeImage(16, 16, false)) {
			for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
				if (y < 8) net.aurora.boost.compat.Img.set(img, x, y, argb);
				else net.aurora.boost.compat.Img.set(img, x, y, ((int) ((1.0F - x / 15.0F * 0.75F) * 255.0F) << 24) | 0xFFFFFF);
			}
			writer.accept(img);
		}
	}
}
