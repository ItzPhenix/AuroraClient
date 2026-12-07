package net.aurora.boost.feature;

import com.mojang.blaze3d.platform.InputConstants;

public final class CpsCounter {
	private static final long[] left = new long[64];
	private static final long[] right = new long[64];
	private static int leftHead;
	private static int rightHead;

	private CpsCounter() {
	}

	public static void click(int button) {
		long now = System.currentTimeMillis();
		if (button == InputConstants.MOUSE_BUTTON_LEFT) {
			left[leftHead++ & 63] = now;
			HitStats.attack();
		}
		else if (button == InputConstants.MOUSE_BUTTON_RIGHT) right[rightHead++ & 63] = now;
	}

	private static int count(long[] buf) {
		long now = System.currentTimeMillis();
		int n = 0;
		for (long t : buf) if (now - t <= 1000) n++;
		return n;
	}

	public static int left() {
		return count(left);
	}

	public static int right() {
		return count(right);
	}
}
