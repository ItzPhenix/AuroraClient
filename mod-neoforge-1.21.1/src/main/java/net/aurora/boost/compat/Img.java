package net.aurora.boost.compat;

import com.mojang.blaze3d.platform.NativeImage;

public final class Img {
	private Img() {
	}

	public static int swap(int c) {
		return (c & 0xFF00FF00) | ((c >> 16) & 0xFF) | ((c & 0xFF) << 16);
	}

	public static void set(NativeImage img, int x, int y, int argb) {
		img.setPixelRGBA(x, y, swap(argb));
	}

	public static int get(NativeImage img, int x, int y) {
		return swap(img.getPixelRGBA(x, y));
	}
}
