package net.aurora.boost.feature;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.aurora.boost.AuroraBoost;

public final class CosmeticModels {
	private CosmeticModels() {
	}

	private static final int NONE = 0, SPIN = 1, SWAY = 2, BOB = 3, FLAME = 4, PULSE = 5, ROLL = 6;

	public static final class Group {
		public int quads;
		public float[] pos;
		public float[] nrm;
		public int[] col;
		public float glow;
		public boolean clear;
		int anim;
		float px;
		float py;
		float pz;
		float w;
		byte[] tok;
		public float[] uv;
		float side = 1;
		public boolean ground;
		public boolean mist;
	}

	public static final class Model {
		public boolean wing;
		public boolean elytra;
		public float[] fp = {1.5F, 4F, 2.4F};
		public float[] flap = {6F, 16F};
		public float[] glide = {18F, 0.8F, 0.3F, 0.075F, 5F};
		public float[] mb;
		public Group[] groups = new Group[0];
	}

	public interface Sink {
		void vertex(float x, float y, float z, float nx, float ny, float nz, int argb, float u, float v);
	}

	public static final class Pose {
		public float x;
		public float y;
		public float z;
		public float dy;
		public float bend;
		public float flex;
		public float flexPhase;
		public float beat;
		public float lag = 0.075F;
		public float skew;
		public float fold;
		public int[] colors = {0xFFFFFF, 0xFFFFFF, 0xFFFFFF};
	}

	public record CapeElytra(String shape, int[] colors) {
	}

	private static Map<String, CapeElytra> capes = Map.of();

	public static CapeElytra elytraFor(String cape) {
		if (models == null) load();
		return capes.get(cape);
	}

	public static double beat(double phase, float skew) {
		return Math.sin(phase + skew * Math.sin(phase));
	}

	public static float glow(Group g, float t) {
		return g.anim == PULSE ? (float) (g.glow * (0.86 + 0.28 * Math.sin(t * 2.6 + g.pos[0] * 0.5))) : g.glow;
	}

	public static void emit(Model m, Group g, float t, float base, float amp, float phase, Pose pose, Sink out) {
		float cs = 1, sn = 0, bob = 0;
		switch (g.anim) {
			case SPIN, ROLL -> {
				double a = Math.toRadians((t * g.w) % 360F);
				cs = (float) Math.cos(a);
				sn = (float) Math.sin(a);
			}
			case SWAY -> {
				double a = Math.toRadians(Math.sin(t * 1.9 + g.px) * g.w);
				cs = (float) Math.cos(a);
				sn = (float) Math.sin(a);
			}
			case BOB -> bob = (float) Math.sin(t * 2 + g.px * 0.7 + g.pz) * g.w;
			default -> {
			}
		}
		float mbY = 0, mbC = 1, mbS = 0;
		if (m.mb != null) {
			mbY = (float) Math.sin(t * m.mb[1]) * m.mb[0];
			double a = Math.toRadians(Math.sin(t * m.mb[1] * 0.5 + 0.7) * m.mb[2]);
			mbC = (float) Math.cos(a);
			mbS = (float) Math.sin(a);
		}
		float root = m.fp[0] * g.side;
		float[] rot = null;
		if (m.elytra && pose != null) {
			float cx = (float) Math.cos(pose.x), sx = (float) Math.sin(pose.x), cy = (float) Math.cos(pose.y * g.side), sy = (float) Math.sin(pose.y * g.side), cz = (float) Math.cos(pose.z * g.side), sz = (float) Math.sin(pose.z * g.side);
			rot = new float[] {cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx, sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx, -sy, cy * sx, cy * cx};
		}
		float fold = m.wing && pose != null ? pose.fold : 0;
		float lag = pose == null ? 0.075F : pose.lag, skew = pose == null ? 0 : pose.skew;
		double fa = Math.toRadians(58 * fold) * g.side;
		float fc = (float) Math.cos(fa), fs = (float) Math.sin(fa), fk = 1 - 0.22F * fold;
		for (int v = 0, i = 0; v < g.quads * 4; v++, i += 3) {
			float x = g.pos[i], y = g.pos[i + 1], z = g.pos[i + 2];
			float nx = g.nrm[i], ny = g.nrm[i + 1], nz = g.nrm[i + 2];
			switch (g.anim) {
				case SPIN -> {
					float dx = x - g.px, dz = z - g.pz, n0 = nx;
					x = g.px + dx * cs + dz * sn;
					z = g.pz - dx * sn + dz * cs;
					nx = n0 * cs + nz * sn;
					nz = -n0 * sn + nz * cs;
				}
				case SWAY -> {
					float dx = x - g.px, dy = y - g.py, n0 = nx;
					x = g.px + dx * cs - dy * sn;
					y = g.py + dx * sn + dy * cs;
					nx = n0 * cs - ny * sn;
					ny = n0 * sn + ny * cs;
				}
				case ROLL -> {
					float dx = x - g.px, dy = y - g.py, n0 = nx;
					x = g.px + dx * cs - dy * sn;
					y = g.py + dx * sn + dy * cs;
					nx = n0 * cs - ny * sn;
					ny = n0 * sn + ny * cs;
				}
				case BOB -> y += bob;
				case FLAME -> {
					float dx = x - g.px, dy = y - g.py;
					float d = (float) Math.sqrt(dx * dx + dy * dy), k = g.w * d;
					x += k * (float) Math.sin(t * 6 - d * 0.55 + g.px);
					y += k * 0.6F * (float) Math.sin(t * 7.3 - d * 0.5 + g.py);
					z += k * 0.5F * (float) Math.sin(t * 5.1 - d * 0.4);
				}
				default -> {
				}
			}
			if (rot != null) {
				float d = (float) Math.sqrt(x * x + y * y) / 20F;
				z += d * d * (pose.bend + pose.flex * (float) Math.sin(pose.flexPhase - d * 2.2F));
				float x0 = x, y0 = y, z0 = z, a0 = nx, b0 = ny, c0 = nz;
				x = rot[0] * x0 + rot[1] * y0 + rot[2] * z0 + 5 * g.side;
				y = rot[3] * x0 + rot[4] * y0 + rot[5] * z0 + pose.dy;
				z = rot[6] * x0 + rot[7] * y0 + rot[8] * z0 + 2 + (g.side > 0 ? 0.12F : 0);
				nx = rot[0] * a0 + rot[1] * b0 + rot[2] * c0;
				ny = rot[3] * a0 + rot[4] * b0 + rot[5] * c0;
				nz = rot[6] * a0 + rot[7] * b0 + rot[8] * c0;
				if (pose.beat != 0) {
					float dx = x - 5 * g.side, dz = z - 2;
					double a = Math.toRadians(pose.beat * beat(pose.flexPhase - Math.abs(dx) * pose.lag, pose.skew)) * g.side;
					float ca = (float) Math.cos(a), sa = (float) Math.sin(a), n0 = nx;
					x = 5 * g.side + dx * ca - dz * sa;
					z = 2 + dx * sa + dz * ca;
					nx = n0 * ca - nz * sa;
					nz = n0 * sa + nz * ca;
				}
			}
			if (fold > 0) {
				float dx = (x - root) * fk, dy = (y - m.fp[1]) * fk, n0 = nx;
				x = root + dx * fc - dy * fs;
				y = m.fp[1] + dx * fs + dy * fc;
				nx = n0 * fc - ny * fs;
				ny = n0 * fs + ny * fc;
			}
			if (m.wing) {
				float dx = x - root, dz = z - m.fp[2];
				if (fold > 0 && dx * g.side < 0) dx = dx * (1 - fold * 0.8F);
				double a = fold > 0 && dx * g.side < 0 ? 0 : Math.toRadians(base + amp * beat(phase - Math.abs(dx) * lag, skew)) * g.side;
				float ca = (float) Math.cos(a), sa = (float) Math.sin(a), n0 = nx;
				x = root + dx * ca - dz * sa;
				z = m.fp[2] + dx * sa + dz * ca;
				nx = n0 * ca - nz * sa;
				nz = n0 * sa + nz * ca;
			}
			if (m.mb != null) {
				float dx = x - m.mb[3], dy = y - m.mb[4], n0 = nx;
				x = m.mb[3] + dx * mbC - dy * mbS;
				y = m.mb[4] + dx * mbS + dy * mbC + mbY;
				nx = n0 * mbC - ny * mbS;
				ny = n0 * mbS + ny * mbC;
			}
			int c = g.col[v];
			if (g.tok != null && g.tok[v] >= 0 && pose != null) {
				int k = c & 255, rgb = pose.colors[g.tok[v]];
				c = 0xFF000000 | Math.min(255, (rgb >> 16 & 255) * k / 200) << 16 | Math.min(255, (rgb >> 8 & 255) * k / 200) << 8 | Math.min(255, (rgb & 255) * k / 200);
			}
			out.vertex(x, y, z, nx, ny, nz, c, g.uv == null ? 0.5F : g.uv[v * 2], g.uv == null ? 0.5F : g.uv[v * 2 + 1]);
		}
	}

	private static Map<String, Model> models;

	public static Model get(String slot, String id) {
		if (models == null) load();
		return models.get(slot + ":" + id);
	}

	public static final String[][] EXTRA = {{"pet", "pets"}, {"aura", "auras"}, {"back", "backs"}, {"face", "faces"}};
	private static Map<String, java.util.List<String>> order = Map.of();

	public static java.util.List<String> ids(String slot) {
		if (models == null) load();
		return order.getOrDefault(slot, java.util.List.of(""));
	}

	private static synchronized void load() {
		if (models != null) return;
		Map<String, Model> m = new HashMap<>();
		try (var in = CosmeticModels.class.getResourceAsStream("/assets/aurora_boost/cosmetics3d.json")) {
			if (in != null) {
				JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				Map<String, CapeElytra> ce = new HashMap<>();
				JsonObject cp = root.getAsJsonObject("capes");
				for (String id : cp.keySet()) {
					JsonArray a = cp.getAsJsonArray(id);
					ce.put(id, new CapeElytra(a.get(0).getAsString(), new int[] {Integer.parseInt(a.get(1).getAsString(), 16), Integer.parseInt(a.get(2).getAsString(), 16), Integer.parseInt(a.get(3).getAsString(), 16)}));
				}
				capes = ce;
				for (String group : new String[] {"wings", "hats", "elytra"}) {
					JsonObject g = root.getAsJsonObject(group);
					for (String id : g.keySet()) m.put((group.equals("wings") ? "wing:" : group.equals("hats") ? "hat:" : "elytra:") + id, parse(g.getAsJsonObject(id)));
				}
				Map<String, java.util.List<String>> ord = new HashMap<>();
				for (String[] e : EXTRA) {
					java.util.List<String> ids = new java.util.ArrayList<>();
					ids.add("");
					JsonObject g = root.has(e[1]) ? root.getAsJsonObject(e[1]) : new JsonObject();
					for (String id : g.keySet()) {
						m.put(e[0] + ":" + id, parse(g.getAsJsonObject(id)));
						ids.add(id);
					}
					ord.put(e[0], java.util.List.copyOf(ids));
				}
				order = ord;
			}
		} catch (Exception e) {
			AuroraBoost.LOGGER.warn("3D-Cosmetics nicht lesbar: {}", e.toString());
		}
		models = m;
	}

	private static float[] arr(JsonArray a) {
		float[] f = new float[a.size()];
		for (int i = 0; i < f.length; i++) f[i] = a.get(i).getAsFloat();
		return f;
	}

	private static Model parse(JsonObject o) {
		Model m = new Model();
		m.wing = "wing".equals(o.get("slot").getAsString());
		m.elytra = "elytra".equals(o.get("slot").getAsString());
		boolean mirror = o.has("m");
		if (o.has("fp")) m.fp = arr(o.getAsJsonArray("fp"));
		if (o.has("flap")) m.flap = arr(o.getAsJsonArray("flap"));
		if (o.has("glide")) m.glide = arr(o.getAsJsonArray("glide"));
		if (o.has("mb")) m.mb = arr(o.getAsJsonArray("mb"));
		JsonArray pa = o.getAsJsonArray("pal");
		int[] pal = new int[pa.size()];
		for (int i = 0; i < pal.length; i++) {
			String c = pa.get(i).getAsString();
			if (c.charAt(0) == '@') {
				pal[i] = (c.charAt(1) - '0' + 1) << 24 | Integer.parseInt(c.substring(2), 16);
				continue;
			}
			pal[i] = Integer.parseInt(c.substring(0, 6), 16) | (c.length() > 6 ? Integer.parseInt(c.substring(6, 8), 16) : 255) << 24;
		}
		float[] pos = arr(o.getAsJsonArray("v"));
		for (int i = 0; i < pos.length; i++) pos[i] /= 50F;
		JsonArray ca = o.getAsJsonArray("c");
		int[] col = new int[ca.size()];
		for (int i = 0; i < col.length; i++) col[i] = pal[ca.get(i).getAsInt()];
		JsonArray gs = o.getAsJsonArray("groups");
		m.groups = new Group[gs.size() * (mirror ? 2 : 1)];
		int n = 0;
		for (var e : gs) {
			m.groups[n++] = group(e.getAsJsonObject(), pos, col, 1, m.elytra);
			if (mirror) m.groups[n++] = group(e.getAsJsonObject(), pos, col, -1, m.elytra);
		}
		return m;
	}

	private static Group group(JsonObject o, float[] pos, int[] col, int side, boolean elytra) {
		Group g = new Group();
		g.side = side;
		JsonArray f = o.getAsJsonArray("f");
		g.quads = f.size() / 4;
		g.glow = o.has("g") ? o.get("g").getAsFloat() : 0;
		g.clear = o.has("t");
		g.ground = o.has("gr");
		g.mist = g.ground && o.get("gr").getAsInt() == 2;
		g.anim = o.has("a") ? switch (o.get("a").getAsString()) {
			case "spin" -> SPIN;
			case "sway" -> SWAY;
			case "bob" -> BOB;
			case "flame" -> FLAME;
			case "pulse" -> PULSE;
			case "roll" -> ROLL;
			default -> NONE;
		} : NONE;
		if (o.has("p")) {
			float[] p = arr(o.getAsJsonArray("p"));
			g.px = p[0] * side;
			g.py = p[1];
			g.pz = p[2];
		}
		g.w = (o.has("w") ? o.get("w").getAsFloat() : 0) * (g.anim == SPIN || g.anim == SWAY || g.anim == ROLL ? side : 1);
		float[] fn = new float[g.quads * 3];
		Map<Long, float[]> smooth = o.has("s") ? new HashMap<>() : null;
		int[] idx = new int[f.size()];
		for (int i = 0; i < idx.length; i++) idx[i] = f.get(i).getAsInt();
		for (int k = 0; k < g.quads; k++) {
			int a = idx[k * 4] * 3, b = idx[k * 4 + 1] * 3, c = idx[k * 4 + 2] * 3, d = idx[k * 4 + 3] * 3;
			float ux = pos[c] - pos[a], uy = pos[c + 1] - pos[a + 1], uz = pos[c + 2] - pos[a + 2];
			float vx = pos[d] - pos[b], vy = pos[d + 1] - pos[b + 1], vz = pos[d + 2] - pos[b + 2];
			float x = -(uy * vz - uz * vy), y = -(uz * vx - ux * vz), z = -(ux * vy - uy * vx);
			float l = Math.max(1e-6F, (float) Math.sqrt(x * x + y * y + z * z));
			fn[k * 3] = x / l;
			fn[k * 3 + 1] = y / l;
			fn[k * 3 + 2] = z / l;
			if (smooth != null) {
				for (int j = 0; j < 4; j++) {
					float[] s = smooth.computeIfAbsent(key(pos, idx[k * 4 + j]), q -> new float[3]);
					s[0] += x;
					s[1] += y;
					s[2] += z;
				}
			}
		}
		g.pos = new float[g.quads * 12];
		g.nrm = new float[g.quads * 12];
		g.col = new int[g.quads * 4];
		if (elytra) g.tok = new byte[g.quads * 4];
		if (o.has("x")) g.uv = new float[g.quads * 8];
		for (int k = 0; k < g.quads; k++) {
			for (int j = 0; j < 4; j++) {
				int i = idx[k * 4 + (side < 0 ? j : 3 - j)], v = k * 4 + j;
				g.pos[v * 3] = pos[i * 3] * side;
				g.pos[v * 3 + 1] = pos[i * 3 + 1];
				g.pos[v * 3 + 2] = pos[i * 3 + 2];
				float nx = fn[k * 3], ny = fn[k * 3 + 1], nz = fn[k * 3 + 2];
				if (smooth != null) {
					float[] s = smooth.get(key(pos, i));
					float l = Math.max(1e-6F, (float) Math.sqrt(s[0] * s[0] + s[1] * s[1] + s[2] * s[2]));
					nx = s[0] / l;
					ny = s[1] / l;
					nz = s[2] / l;
				}
				g.nrm[v * 3] = nx * side;
				g.nrm[v * 3 + 1] = ny;
				g.nrm[v * 3 + 2] = nz;
				g.col[v] = col[i];
				if (elytra) g.tok[v] = (byte) (col[i] >>> 24 <= 3 ? (col[i] >>> 24) - 1 : -1);
				if (g.uv != null) {
					g.uv[v * 2] = Math.max(0.01F, Math.min(0.99F, (1 - pos[i * 3]) / 12F));
					g.uv[v * 2 + 1] = Math.max(0.01F, Math.min(0.99F, pos[i * 3 + 1] / 22F));
				}
			}
		}
		return g;
	}

	private static long key(float[] pos, int i) {
		long x = Math.round(pos[i * 3] * 50) & 0x1FFFFF, y = Math.round(pos[i * 3 + 1] * 50) & 0x1FFFFF, z = Math.round(pos[i * 3 + 2] * 50) & 0x1FFFFF;
		return x << 42 | y << 21 | z;
	}
}
