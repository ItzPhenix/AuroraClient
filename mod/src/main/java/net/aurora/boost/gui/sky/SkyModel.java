package net.aurora.boost.gui.sky;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.time.ZonedDateTime;
import java.util.TimeZone;

public final class SkyModel {
	public static final double FOV = 1.22;
	public static final String[] PHASES = {"night", "dusk", "gold", "day"};
	public static final double[] COVER = {0.1, 0.3, 0.42, 0.6};
	private static final double[] PRESET = {Double.NaN, 0.1, 1.15, Math.PI - 0.13, Math.PI + 0.13, Math.PI + 0.62, Double.NaN};
	private static final double[][] KEYS = {{-0.2, -0.2}, {-0.07, -0.07}, {0.04, 0.16}, {0.42, 0.42}};
	private static final double CYCLE = 360.0;

	public final int w;
	public final int h;
	public final int rows;
	public final double horizon;
	public final double aspect;
	private final float[][][][] grad;

	private SkyModel(int w, int h, int rows, double horizon, float[][][][] grad) {
		this.w = w;
		this.h = h;
		this.rows = rows;
		this.horizon = horizon;
		this.aspect = w / (double) h;
		this.grad = grad;
	}

	public static SkyModel parse(String json) {
		JsonObject o = JsonParser.parseString(json).getAsJsonObject();
		int rows = o.get("rows").getAsInt();
		JsonObject g = o.getAsJsonObject("grad");
		float[][][][] grad = new float[4][3][rows][3];
		for (int p = 0; p < 4; p++) {
			JsonArray thirds = g.getAsJsonArray(PHASES[p]);
			for (int t = 0; t < 3; t++) {
				JsonArray col = thirds.get(t).getAsJsonArray();
				for (int r = 0; r < rows; r++) {
					JsonArray c = col.get(r).getAsJsonArray();
					for (int k = 0; k < 3; k++) grad[p][t][r][k] = c.get(k).getAsFloat();
				}
			}
		}
		return new SkyModel(o.get("w").getAsInt(), o.get("h").getAsInt(), rows, o.get("horizon").getAsDouble(), grad);
	}

	public static double autoTheta(ZonedDateTime now) {
		int doy = now.getDayOfYear();
		double len = 12 - 4.1 * Math.cos(2 * Math.PI * (doy + 10) / 365.0);
		boolean dst = TimeZone.getDefault().inDaylightTime(java.util.Date.from(now.toInstant()));
		double noon = 12.35 + (dst ? 1 : 0);
		double rise = noon - len / 2, set = noon + len / 2;
		double hour = now.getHour() + now.getMinute() / 60.0 + now.getSecond() / 3600.0;
		if (hour >= rise && hour <= set) return Math.PI * (hour - rise) / len;
		double dt = ((hour - set) % 24 + 24) % 24;
		return Math.PI + Math.PI * dt / (24 - len);
	}

	public static double theta(int mode, double sec) {
		if (mode == 6) return ((sec / CYCLE) * 2 * Math.PI + 0.9) % (2 * Math.PI);
		if (mode > 0 && mode < PRESET.length && !Double.isNaN(PRESET[mode])) return PRESET[mode];
		return autoTheta(ZonedDateTime.now());
	}

	public static double[] weights(double e) {
		double[] w = new double[4];
		for (int i = 0; i < 4; i++) {
			if ((e >= KEYS[i][0] && e <= KEYS[i][1]) || (i == 0 && e < KEYS[0][0]) || (i == 3 && e > KEYS[3][1])) {
				w[i] = 1;
				return w;
			}
			if (i < 3 && e > KEYS[i][1] && e < KEYS[i + 1][0]) {
				double t = (e - KEYS[i][1]) / (KEYS[i + 1][0] - KEYS[i][1]);
				double s = t * t * (3 - 2 * t);
				w[i] = 1 - s;
				w[i + 1] = s;
				return w;
			}
		}
		return w;
	}

	public static double[] body(double th) {
		double az = -0.95 + 1.9 * Math.max(0, Math.min(1, th / Math.PI));
		double el = Math.asin(Math.sin(th) * 0.75);
		return new double[] {Math.sin(az) * Math.cos(el), Math.sin(el), Math.cos(az) * Math.cos(el)};
	}

	public void skyColor(double qx, double qy, double[] w, double[] out) {
		double f = Math.max(0, Math.min(2, qx * 3 - 0.5));
		int i = Math.min(1, (int) f);
		double tx = f - i;
		double r = Math.max(0, Math.min(1, qy / horizon)) * (rows - 1);
		int r0 = Math.min(rows - 2, (int) r);
		double ty = r - r0;
		out[0] = out[1] = out[2] = 0;
		for (int p = 0; p < 4; p++) {
			double wp = w[p];
			if (wp <= 0) continue;
			float[][] a = grad[p][i], b = grad[p][i + 1];
			for (int k = 0; k < 3; k++) {
				double top = a[r0][k] + (b[r0][k] - a[r0][k]) * tx;
				double bot = a[r0 + 1][k] + (b[r0 + 1][k] - a[r0 + 1][k]) * tx;
				out[k] += wp * (top + (bot - top) * ty);
			}
		}
	}

	public double[] project(double[] d) {
		double el = Math.asin(Math.max(-1, Math.min(1, d[1])));
		double az = Math.atan2(d[0], d[2]);
		return new double[] {0.5 + az / (aspect * FOV), horizon - el / FOV};
	}
}
