package net.aurora.boost.util;

public final class Theme {
	public static final int VIOLET = 0xFF8B5CF6;
	public static final int CYAN = 0xFF22D3EE;
	public static final int BG = 0xF0101018;
	public static final int PANEL = 0xF0161622;
	public static final int PANEL_LIGHT = 0xFF20202F;
	public static final int BORDER = 0xFF2C2C40;
	public static final int TEXT = 0xFFECECF4;
	public static final int TEXT_DIM = 0xFF9A9AB0;
	public static final int GOOD = 0xFF4ADE80;
	public static final int WARN = 0xFFFACC15;
	public static final int BAD = 0xFFF87171;

	private Theme() {
	}

	public static int lerp(int a, int b, float t) {
		t = Math.max(0, Math.min(1, t));
		int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
		int ba = b >>> 24, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
		return (int) (aa + (ba - aa) * t) << 24 | (int) (ar + (br - ar) * t) << 16 | (int) (ag + (bg - ag) * t) << 8 | (int) (ab + (bb - ab) * t);
	}

	public static int withAlpha(int color, float alpha) {
		int a = (int) ((color >>> 24) * Math.max(0, Math.min(1, alpha)));
		return a << 24 | color & 0xFFFFFF;
	}

	public static int accent(float t) {
		return lerp(VIOLET, CYAN, t);
	}
}
