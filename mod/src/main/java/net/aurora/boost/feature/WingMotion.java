package net.aurora.boost.feature;

import java.util.HashMap;
import java.util.Map;

public final class WingMotion {
	private static final Map<Integer, WingMotion> ALL = new HashMap<>();

	private float last = Float.NaN;
	public double phase;
	public float glide;
	public float effort = 1;
	public float amp;
	public float base = Float.NaN;

	public static WingMotion of(int entity) {
		if (ALL.size() > 256) ALL.clear();
		return ALL.computeIfAbsent(entity, k -> new WingMotion());
	}

	public void advance(float age, boolean flying, float pitch, float[] style, float idle) {
		float dt = Float.isNaN(last) ? 0 : age - last;
		if (Float.isNaN(last) || dt > 0 || dt < -40) last = age;
		dt = Math.max(0, Math.min(dt, 10)) / 20F;
		if (dt == 0) return;
		glide += ((flying ? 1 : 0) - glide) * ease(dt, 3.2F);
		float want = pitch < 0 ? 1 + Math.min(1, -pitch / 55F) * 0.3F : 1 - Math.min(1, Math.max(0, pitch - 12) / 42F) * 0.85F;
		effort += (want - effort) * ease(dt, 2.2F);
		double fast = style[1] * Math.PI * 2 * (0.88 + 0.12 * effort);
		phase += dt * (idle + (fast - idle) * glide);
		if (phase > 1e5) phase -= Math.PI * 2 * 10000;
	}

	public void toward(float base, float amp, float dtTicks) {
		if (Float.isNaN(this.base)) {
			this.base = base;
			this.amp = amp;
			return;
		}
		float k = ease(Math.max(0, Math.min(dtTicks, 10)) / 20F, 6F);
		this.base += (base - this.base) * k;
		this.amp += (amp - this.amp) * k;
	}

	public float lastAge() {
		return last;
	}

	public float glideAmp(float[] style) {
		double w = 0.5 + 0.5 * Math.sin(phase * 0.16);
		double s = w * w * (3 - 2 * w), pause = Math.min(1, style[2] * 2);
		return (float) (style[0] * effort * (1 - pause * (1 - s)));
	}

	private static float ease(float dt, float rate) {
		return (float) (1 - Math.exp(-dt * rate));
	}
}
