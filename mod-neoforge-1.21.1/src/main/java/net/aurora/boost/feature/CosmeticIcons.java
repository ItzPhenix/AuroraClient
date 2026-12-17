package net.aurora.boost.feature;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.aurora.boost.AuroraBoost;
import net.minecraft.client.Minecraft;
import net.aurora.boost.compat.AuroraTexture;
import net.minecraft.resources.ResourceLocation;

public final class CosmeticIcons {
	private CosmeticIcons() {
	}

	public static int SIZE = 108;
	private static int skinVersion;
	private static long budget;
	private static final Map<String, ResourceLocation> CACHE = new HashMap<>();
	private static final Map<String, Long> FAILED = new HashMap<>();

	public static ResourceLocation get(String kind, String id) {
		if (!kind.equals("cape")) {
			int want = Math.max(48, 36 * (int) Minecraft.getInstance().getWindow().getGuiScale()), skin = SkinPixels.version();
			if (want != SIZE || skin != skinVersion) {
				SIZE = want;
				skinVersion = skin;
				CACHE.keySet().removeIf(k -> !k.startsWith("cape:"));
				budget = 0;
			}
		}
		String key = kind + ":" + id;
		ResourceLocation have = CACHE.get(key);
		if (have != null || CACHE.containsKey(key)) return have;
		long now = System.nanoTime();
		Long failed = FAILED.get(key);
		if (failed != null && now - failed < 2_000_000_000L) return null;
		if (!kind.equals("cape")) {
			if (now - budget < 2_000_000L) return null;
			budget = now;
		}
		ResourceLocation made = null;
		try {
			BufferedImage img = switch (kind) {
				case "cape" -> cape(id);
				case "wing3" -> model(CosmeticModels.get("wing", id), "wing");
				case "hat", "pet", "aura", "back", "face" -> model(CosmeticModels.get(kind, id), kind);
				default -> null;
			};
			if (img != null) made = register(kind + "_" + id, img);
		} catch (Exception | LinkageError e) {
			made = null;
		}
		if (made == null && !kind.equals("cape") && CosmeticModels.get(kind.equals("wing3") ? "wing" : kind, id) != null) {
			FAILED.put(key, now);
			return null;
		}
		CACHE.put(key, made);
		return made;
	}

	private static ResourceLocation register(String name, BufferedImage img) {
		Minecraft mc = Minecraft.getInstance();
		AuroraTexture t = new AuroraTexture("aurora_icon_" + name, img.getWidth(), img.getHeight());
		var pix = t.getPixels();
		for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) net.aurora.boost.compat.Img.set(pix, x, y, img.getRGB(x, y));
		t.upload();
		ResourceLocation tid = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "icon/" + name);
		t.register(tid);
		return tid;
	}

	public static BufferedImage export(String kind, String id, int size) {
		SIZE = size;
		skinVersion = SkinPixels.version();
		return switch (kind) {
			case "wing3" -> model(CosmeticModels.get("wing", id), "wing");
			case "hat", "pet", "aura", "back", "face" -> model(CosmeticModels.get(kind, id), kind);
			default -> null;
		};
	}

	private static BufferedImage cape(String id) throws Exception {
		Minecraft mc = Minecraft.getInstance();
		var res = mc.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "textures/cape/" + id + ".png"));
		if (res.isEmpty()) return null;
		BufferedImage src;
		try (InputStream in = res.get().open()) {
			src = javax.imageio.ImageIO.read(in);
		}
		final int ow = 60, oh = 96;
		BufferedImage out = new BufferedImage(ow, oh, BufferedImage.TYPE_INT_ARGB);
		double sx = src.getWidth() / 64.0, sy = src.getHeight() / 32.0;
		for (int y = 0; y < oh; y++) {
			for (int x = 0; x < ow; x++) {
				double x0 = (1 + x / (double) ow * 10) * sx, x1 = (1 + (x + 1) / (double) ow * 10) * sx;
				double y0 = (1 + y / (double) oh * 16) * sy, y1 = (1 + (y + 1) / (double) oh * 16) * sy;
				int ia = (int) Math.floor(x0), ib = Math.max(ia, (int) Math.ceil(x1) - 1), ja = (int) Math.floor(y0), jb = Math.max(ja, (int) Math.ceil(y1) - 1);
				long r = 0, g = 0, b = 0, a = 0;
				int n = 0;
				for (int j = ja; j <= jb; j++) {
					for (int i = ia; i <= ib; i++) {
						int c = src.getRGB(Math.min(src.getWidth() - 1, i), Math.min(src.getHeight() - 1, j));
						a += (c >>> 24) & 255; r += (c >> 16) & 255; g += (c >> 8) & 255; b += c & 255;
						n++;
					}
				}
				out.setRGB(x, y, ((int) (a / n) << 24) | ((int) (r / n) << 16) | ((int) (g / n) << 8) | (int) (b / n));
			}
		}
		return out;
	}


	private static final class Raster {
		final int n;
		boolean soft;
		final float[] z;
		final float[] r;
		final float[] g;
		final float[] b;
		final float[] a;
		final double cy, sy, cp, sp, scale, ox, oy;

		Raster(int n, double yaw, double pitch, double scale, double ox, double oy) {
			this.n = n;
			this.z = new float[n * n];
			java.util.Arrays.fill(z, Float.MAX_VALUE);
			this.r = new float[n * n];
			this.g = new float[n * n];
			this.b = new float[n * n];
			this.a = new float[n * n];
			cy = Math.cos(yaw);
			sy = Math.sin(yaw);
			cp = Math.cos(pitch);
			sp = Math.sin(pitch);
			this.scale = scale;
			this.ox = ox;
			this.oy = oy;
		}

		float[] at(float x, float y, float z) {
			double X = x * cy + z * sy, Z = -x * sy + z * cy;
			return new float[] {(float) (ox + X * scale), (float) (oy + (y * cp - Z * sp) * scale), (float) (y * sp + Z * cp)};
		}

		float shade(float nx, float ny, float nz, float glow) {
			double X = nx * cy + nz * sy, Z0 = -nx * sy + nz * cy;
			double Y = ny * cp - Z0 * sp, Z = ny * sp + Z0 * cp;
			double d = Math.max(0, -(X * 0.413 + Y * 0.767 + Z * 0.492)), f = Math.max(0, X * 0.74 - Y * 0.16 - Z * 0.64);
			double lit = 0.40 + 0.16 * (0.5 - 0.5 * Y) + 0.56 * d + 0.14 * f;
			return (float) (lit + (1.06 - lit) * Math.min(1, glow));
		}

		boolean away(float[] nrm) {
			return nrm[1] * sp + (-nrm[0] * sy + nrm[2] * cy) * cp >= 0;
		}

		void tri(float[] p0, float[] p1, float[] p2, float[] c0, float[] c1, float[] c2, BufferedImage tex, float[] uv0, float[] uv1, float[] uv2) {
			float area = (p1[0] - p0[0]) * (p2[1] - p0[1]) - (p1[1] - p0[1]) * (p2[0] - p0[0]);
			if (Math.abs(area) < 1e-6F) return;
			int x0 = Math.max(0, (int) Math.floor(Math.min(p0[0], Math.min(p1[0], p2[0])))), x1 = Math.min(n - 1, (int) Math.ceil(Math.max(p0[0], Math.max(p1[0], p2[0]))));
			int y0 = Math.max(0, (int) Math.floor(Math.min(p0[1], Math.min(p1[1], p2[1])))), y1 = Math.min(n - 1, (int) Math.ceil(Math.max(p0[1], Math.max(p1[1], p2[1]))));
			for (int y = y0; y <= y1; y++) {
				for (int x = x0; x <= x1; x++) {
					float px = x + 0.5F, py = y + 0.5F;
					float w0 = ((p1[0] - px) * (p2[1] - py) - (p1[1] - py) * (p2[0] - px)) / area;
					float w1 = ((p2[0] - px) * (p0[1] - py) - (p2[1] - py) * (p0[0] - px)) / area;
					float w2 = 1 - w0 - w1;
					if (w0 < -1e-4F || w1 < -1e-4F || w2 < -1e-4F) continue;
					float d = w0 * p0[2] + w1 * p1[2] + w2 * p2[2];
					int i = y * n + x;
					if (d > z[i]) continue;
					float cr = w0 * c0[0] + w1 * c1[0] + w2 * c2[0], cg = w0 * c0[1] + w1 * c1[1] + w2 * c2[1], cb = w0 * c0[2] + w1 * c1[2] + w2 * c2[2], ca = w0 * c0[3] + w1 * c1[3] + w2 * c2[3];
					if (tex != null) {
						int u = Math.max(0, Math.min(63, (int) (w0 * uv0[0] + w1 * uv1[0] + w2 * uv2[0]))), v = Math.max(0, Math.min(63, (int) (w0 * uv0[1] + w1 * uv1[1] + w2 * uv2[1])));
						int t = tex.getRGB(u, v);
						float ta = (t >>> 24) / 255F;
						if (ta < (soft ? 0.02F : 0.1F)) continue;
						if (soft) ca *= ta;
						cr *= (t >> 16 & 255) / 255F;
						cg *= (t >> 8 & 255) / 255F;
						cb *= (t & 255) / 255F;
					}
					cr = Math.min(1, cr);
					cg = Math.min(1, cg);
					cb = Math.min(1, cb);
					r[i] = cr * ca + r[i] * (1 - ca);
					g[i] = cg * ca + g[i] * (1 - ca);
					b[i] = cb * ca + b[i] * (1 - ca);
					a[i] = ca + a[i] * (1 - ca);
					if (ca > 0.98F) z[i] = d;
				}
			}
		}

		void quad(float[][] p, float[][] c) {
			tri(p[0], p[1], p[2], c[0], c[1], c[2], null, null, null, null);
			tri(p[0], p[2], p[3], c[0], c[2], c[3], null, null, null, null);
		}

		BufferedImage image(int size, int ss) {
			BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
			for (int y = 0; y < size; y++) {
				for (int x = 0; x < size; x++) {
					float R = 0, G = 0, B = 0, A = 0;
					for (int j = 0; j < ss; j++) {
						for (int i = 0; i < ss; i++) {
							int k = (y * ss + j) * n + x * ss + i;
							R += r[k];
							G += g[k];
							B += b[k];
							A += a[k];
						}
					}
					if (A < 0.01F) continue;
					img.setRGB(x, y, Math.round(A / (ss * ss) * 255) << 24 | Math.round(Math.min(1, R / A) * 255) << 16 | Math.round(Math.min(1, G / A) * 255) << 8 | Math.round(Math.min(1, B / A) * 255));
				}
			}
			return img;
		}
	}

	private static final int SS = 3;

	private record View(double yaw, double pitch, double scale, double fx, double fy, float[] focus, int body) {
	}

	private static final int HEAD = 0, BUST = 1, FULL = 2, NONE = 3;

	private static View view(String kind) {
		return switch (kind) {
			case "wing" -> new View(155, 10, 0.82, 24, 23, new float[] {0, 0, 0}, BUST);
			case "face" -> new View(24, 6, 1.7, 24, 25, new float[] {0, -4, 0}, HEAD);
			case "pet" -> new View(30, 8, 2.7, 24, 24, new float[] {12.5F, -6.5F, 2.5F}, NONE);
			case "aura" -> new View(24, 16, 1.25, 24, 24, new float[] {0, 7, 0}, FULL);
			case "back" -> new View(150, 8, 1.3, 24, 24, new float[] {0, 6, 2}, FULL);
			default -> new View(28, 14, 1.55, 24, 37, new float[] {0, 0, 0}, HEAD);
		};
	}

	private static BufferedImage model(CosmeticModels.Model m, String kind) {
		if (m == null) return null;
		int n = SIZE * SS;
		double u = n / 48.0;
		View vw = view(kind);
		boolean wing = kind.equals("wing");
		double yaw = Math.toRadians(vw.yaw()), pitch = Math.toRadians(vw.pitch()), sc = vw.scale() * u;
		float[] f = vw.focus();
		double X = f[0] * Math.cos(yaw) + f[2] * Math.sin(yaw), Z = -f[0] * Math.sin(yaw) + f[2] * Math.cos(yaw), Y = f[1] * Math.cos(pitch) - Z * Math.sin(pitch);
		Raster ra = new Raster(n, yaw, pitch, sc, vw.fx() * u - X * sc, vw.fy() * u - Y * sc);
		BufferedImage skin = SkinPixels.get();
		int arm = SkinPixels.slim() ? 3 : 4;
		int body = vw.body();
		if (body != NONE) box(ra, skin, -4, -8, -4, 8, 8, 8, 0, 0, 0);
		if (body == BUST || body == FULL) {
			box(ra, skin, -4, 0, -2, 8, 12, 4, 16, 16, 0);
			box(ra, skin, -4 - arm, 0, -2, arm, 12, 4, 40, 16, 0);
			box(ra, skin, 4, 0, -2, arm, 12, 4, 32, 48, 0);
		}
		if (body == FULL) {
			box(ra, skin, -4, 12, -2, 4, 12, 4, 0, 16, 0);
			box(ra, skin, 0, 12, -2, 4, 12, 4, 16, 48, 0);
		}
		for (int pass = 0; pass < 2; pass++) {
			if (pass == 1 && skin != null && body != NONE) {
				ra.soft = true;
				if (body == BUST || body == FULL) {
					box(ra, skin, -4, 0, -2, 8, 12, 4, 16, 32, 0.25F);
					box(ra, skin, -4 - arm, 0, -2, arm, 12, 4, 40, 32, 0.25F);
					box(ra, skin, 4, 0, -2, arm, 12, 4, 48, 48, 0.25F);
				}
				if (body == FULL) {
					box(ra, skin, -4, 12, -2, 4, 12, 4, 0, 32, 0.25F);
					box(ra, skin, 0, 12, -2, 4, 12, 4, 0, 48, 0.25F);
				}
				box(ra, skin, -4, -8, -4, 8, 8, 8, 32, 0, 0.5F);
				ra.soft = false;
			}
			for (CosmeticModels.Group g : m.groups) {
				if (g.clear != (pass == 1)) continue;
				float glow = CosmeticModels.glow(g, 0.6F);
				float[][] p = new float[4][], c = new float[4][];
				int[] k = {0};
				CosmeticModels.emit(m, g, 0.6F, wing ? 8 : 0, 0, 0, null, (x, y, z, nx, ny, nz, col, tu, tv) -> {
					float s = ra.shade(nx, ny, nz, glow);
					p[k[0]] = ra.at(x, y, z + (wing ? 0.4F : 0));
					c[k[0]] = new float[] {(col >> 16 & 255) / 255F * s, (col >> 8 & 255) / 255F * s, (col & 255) / 255F * s, (col >>> 24) / 255F};
					if (++k[0] == 4) {
						k[0] = 0;
						ra.quad(p, c);
					}
				});
			}
		}
		return ra.image(SIZE, SS);
	}

	private static void box(Raster ra, BufferedImage skin, float x, float y, float z, float w, float h, float d, int u, int v, float grow) {
		float[][] org = {{x, y, z}, {x + w, y, z + d}, {x, y, z + d}, {x + w, y, z}, {x, y, z + d}, {x, y + h, z}};
		float[][] du = {{w, 0, 0}, {-w, 0, 0}, {0, 0, -d}, {0, 0, d}, {w, 0, 0}, {w, 0, 0}};
		float[][] dv = {{0, h, 0}, {0, h, 0}, {0, h, 0}, {0, h, 0}, {0, 0, -d}, {0, 0, d}};
		float[][] nr = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}};
		float[][] uv = {{u + d, v + d, w, h}, {u + d + w + d, v + d, w, h}, {u, v + d, d, h}, {u + d + w, v + d, d, h}, {u + d, v, w, d}, {u + d + w, v, w, d}};
		float mx = x + w / 2, my = y + h / 2, mz = z + d / 2;
		for (int f = 0; f < 6; f++) {
			if (ra.soft && ra.away(nr[f])) continue;
			float s = ra.shade(nr[f][0], nr[f][1], nr[f][2], 0);
			float[][] p = new float[4][], t = new float[4][];
			for (int i = 0; i < 4; i++) {
				int a = i == 1 || i == 2 ? 1 : 0, b = i >= 2 ? 1 : 0;
				float px = org[f][0] + du[f][0] * a + dv[f][0] * b, py = org[f][1] + du[f][1] * a + dv[f][1] * b, pz = org[f][2] + du[f][2] * a + dv[f][2] * b;
				p[i] = ra.at(px + Math.signum(px - mx) * grow, py + Math.signum(py - my) * grow, pz + Math.signum(pz - mz) * grow);
				t[i] = new float[] {uv[f][0] + uv[f][2] * (a == 1 ? 0.999F : 0.001F), uv[f][1] + uv[f][3] * (b == 1 ? 0.999F : 0.001F)};
			}
			float[] c = skin != null ? new float[] {s, s, s, 1} : new float[] {0.79F * s, 0.59F * s, 0.44F * s, 1};
			ra.tri(p[0], p[1], p[2], c, c, c, skin, t[0], t[1], t[2]);
			ra.tri(p[0], p[2], p[3], c, c, c, skin, t[0], t[2], t[3]);
		}
	}
}
