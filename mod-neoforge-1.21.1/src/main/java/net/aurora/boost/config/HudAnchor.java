package net.aurora.boost.config;

public enum HudAnchor {
	TOP_LEFT(false, false),
	TOP_RIGHT(true, false),
	BOTTOM_LEFT(false, true),
	BOTTOM_RIGHT(true, true);

	public final boolean right;
	public final boolean bottom;

	HudAnchor(boolean right, boolean bottom) {
		this.right = right;
		this.bottom = bottom;
	}

	public static HudAnchor of(boolean right, boolean bottom) {
		return bottom ? (right ? BOTTOM_RIGHT : BOTTOM_LEFT) : (right ? TOP_RIGHT : TOP_LEFT);
	}

	public HudAnchor next() {
		return values()[(ordinal() + 1) % values().length];
	}
}
