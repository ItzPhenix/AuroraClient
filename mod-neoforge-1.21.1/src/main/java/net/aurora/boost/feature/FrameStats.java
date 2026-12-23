package net.aurora.boost.feature;


public final class FrameStats {
	private static final int CAPACITY = 16384;
	private static final long WINDOW_NS = 5_000_000_000L;
	private static final long[] frameNs = new long[CAPACITY];
	private static final long[] stampNs = new long[CAPACITY];
	private static final long[] slowest = new long[CAPACITY / 100 + 1];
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
			n++;
			sum += frameNs[idx];
		}
		if (n < 10) {
			onePercentLow = 0;
			average = 0;
			return;
		}
		average = (int) Math.round(1e9 / (sum / (double) n));
		int worst = Math.max(1, n / 100);
		int kept = 0;
		for (int i = 0; i < n; i++) {
			long dt = frameNs[(head - 1 - i + CAPACITY) % CAPACITY];
			if (kept == worst && dt <= slowest[0]) continue;
			int at = kept < worst ? kept++ : 0;
			if (at == 0 && kept == worst) {
				while (at + 1 < kept && slowest[at + 1] < dt) {
					slowest[at] = slowest[at + 1];
					at++;
				}
			} else {
				while (at > 0 && slowest[at - 1] > dt) {
					slowest[at] = slowest[at - 1];
					at--;
				}
			}
			slowest[at] = dt;
		}
		long worstSum = 0;
		for (int i = 0; i < kept; i++) worstSum += slowest[i];
		onePercentLow = (int) Math.round(1e9 / (worstSum / (double) worst));
	}

	public static int onePercentLow() {
		return onePercentLow;
	}

	public static int averageFps() {
		return average;
	}
}
