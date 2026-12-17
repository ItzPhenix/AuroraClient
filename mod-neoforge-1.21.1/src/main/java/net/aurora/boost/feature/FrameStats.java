package net.aurora.boost.feature;

import java.util.Arrays;

public final class FrameStats {
	private static final int CAPACITY = 2048;
	private static final long WINDOW_NS = 5_000_000_000L;
	private static final long[] frameNs = new long[CAPACITY];
	private static final long[] stampNs = new long[CAPACITY];
	private static final long[] scratch = new long[CAPACITY];
	private static int head;
	private static int count;
	private static long lastFrame;
	private static long lastCompute;
	private static int onePercentLow;
	private static int average;

	private FrameStats() {
	}

	public static void onFrame() {
		long now = System.nanoTime();
		if (lastFrame != 0) {
			long dt = now - lastFrame;
			if (dt < 2_000_000_000L) {
				frameNs[head] = dt;
				stampNs[head] = now;
				head = (head + 1) % CAPACITY;
				if (count < CAPACITY) count++;
			}
		}
		lastFrame = now;
		if (now - lastCompute > 500_000_000L) {
			lastCompute = now;
			compute(now);
		}
	}

	private static void compute(long now) {
		int n = 0;
		long sum = 0;
		for (int i = 0; i < count; i++) {
			int idx = (head - 1 - i + CAPACITY) % CAPACITY;
			if (now - stampNs[idx] > WINDOW_NS) break;
			scratch[n++] = frameNs[idx];
			sum += frameNs[idx];
		}
		if (n < 10) {
			onePercentLow = 0;
			average = 0;
			return;
		}
		average = (int) Math.round(1e9 / (sum / (double) n));
		Arrays.sort(scratch, 0, n);
		int worst = Math.max(1, n / 100);
		long worstSum = 0;
		for (int i = n - worst; i < n; i++) worstSum += scratch[i];
		onePercentLow = (int) Math.round(1e9 / (worstSum / (double) worst));
	}

	public static int onePercentLow() {
		return onePercentLow;
	}

	public static int averageFps() {
		return average;
	}
}
