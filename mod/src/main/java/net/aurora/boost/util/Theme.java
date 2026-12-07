package net.aurora.boost.util;

public final class Theme {
	public static final String AURORA = "aurora";
	public static final String CLEAN = "clean";
	public static final String MONO = "mono";
	public static final String FROST = "frost";
	public static final java.util.List<String> ALL = java.util.List.of(AURORA, CLEAN, MONO, FROST);
	public static boolean clean;
	public static boolean mono;
	public static boolean frost;
	public static String style = CLEAN;

	public static int VIOLET;
	public static int CYAN;
	public static int BG;
	public static int PANEL;
	public static int PANEL_LIGHT;
	public static int BORDER;
	public static int TEXT;
	public static int TEXT_DIM;
	public static int GOOD;
	public static int WARN;
	public static int BAD;

	static {
		apply(CLEAN);
	}

	public static void apply(String style) {
		applyBase(style);
		int rgb = net.aurora.boost.config.AuroraConfig.get().accentRgb;
		if (rgb >= 0) {
			VIOLET = 0xFF000000 | rgb & 0xFFFFFF;
			CYAN = lerp(VIOLET, 0xFFFFFFFF, mono ? 0.0F : frost ? 0.25F : 0.55F);
			if (mono) CYAN = lerp(VIOLET, 0xFF000000, 0.35F);
		}
	}

	private static void applyBase(String style) {
		Theme.style = ALL.contains(style) ? style : CLEAN;
		mono = MONO.equals(Theme.style);
		frost = FROST.equals(Theme.style);
		clean = !AURORA.equals(Theme.style);
		if (mono) {
			VIOLET = 0xFFF2F2F2;
			CYAN = 0xFFA3A3A3;
			BG = 0xF2050505;
			PANEL = 0xF20B0B0C;
			PANEL_LIGHT = 0x14FFFFFF;
			BORDER = 0x26FFFFFF;
			TEXT = 0xFFEDEDED;
			TEXT_DIM = 0xFF8F8F8F;
			GOOD = 0xFF4ADE80;
			WARN = 0xFFFACC15;
			BAD = 0xFFF87171;
			return;
		}
		if (frost) {
			VIOLET = 0xFF0A84FF;
			CYAN = 0xFF5AC8FA;
			BG = 0xC8EEF2F8;
			PANEL = 0xD8F6F8FC;
			PANEL_LIGHT = 0x14000814;
			BORDER = 0x1A000814;
			TEXT = 0xFF0B1220;
			TEXT_DIM = 0xFF5B6475;
			GOOD = 0xFF16A34A;
			WARN = 0xFFB45309;
			BAD = 0xFFDC2626;
			return;
		}
		VIOLET = clean ? 0xFF2F7DFF : 0xFF8B5CF6;
		CYAN = clean ? 0xFF9CC7FF : 0xFF22D3EE;
		BG = clean ? 0xB80B1220 : 0xF0101018;
		PANEL = clean ? 0xB8101A2C : 0xF0161622;
		PANEL_LIGHT = clean ? 0x2EFFFFFF : 0xFF20202F;
		BORDER = clean ? 0x24FFFFFF : 0xFF2C2C40;
		TEXT = clean ? 0xFFF4F7FC : 0xFFECECF4;
		TEXT_DIM = clean ? 0xFFBFCADB : 0xFF9A9AB0;
		GOOD = clean ? 0xFF5BE08F : 0xFF4ADE80;
		WARN = clean ? 0xFFFFD166 : 0xFFFACC15;
		BAD = clean ? 0xFFFF7B7B : 0xFFF87171;
	}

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

	public static int ink(int alpha) {
		return (alpha & 255) << 24 | (frost ? 0x0B1A33 : 0xFFFFFF);
	}

	public static int onAccent() {
		int c = VIOLET;
		double lum = 0.299 * (c >> 16 & 255) + 0.587 * (c >> 8 & 255) + 0.114 * (c & 255);
		return lum > 170 ? 0xFF0A0A0A : 0xFFFFFFFF;
	}

	public static int accent(float t) {
		return lerp(VIOLET, CYAN, t);
	}
}
