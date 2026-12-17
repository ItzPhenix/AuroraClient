package net.aurora.boost.feature;

import net.aurora.boost.social.Social;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;

public final class CosmeticFx {
	private static int tickN;
	private static final java.util.Random RND = new java.util.Random();

	private CosmeticFx() {
	}

	public static void tick(Minecraft mc) {
		tickN++;
		ClientLevel level = mc.level;
		if (level == null || mc.player == null) {
			clearAll();
			return;
		}
		String me = mc.getUser() == null ? "" : mc.getUser().getName();
		for (Player p : level.players()) {
			if (p.isInvisible() || p.isSpectator() || mc.player.distanceToSqr(p) > 48 * 48) continue;
			String name = p.getGameProfile().getName();
			if (!name.equalsIgnoreCase(me) && !Social.isAurora(name)) continue;
			Cosmetics.Cosm c = Cosmetics.of(name, me);
			if (c.wings().isEmpty() && c.halo().isEmpty() && c.trail().isEmpty()) continue;
			boolean firstPersonSelf = p == mc.player && mc.options.getCameraType().isFirstPerson();
			if (!firstPersonSelf) {
				if (!c.wings().isEmpty()) wings(mc, p, c);
				if (!c.halo().isEmpty()) halo(mc, p, c.halo());
			}
			if (!c.trail().isEmpty()) trail(level, p, c.trail());
		}
		sweep(WING);
		sweep(HALO);
	}


	private static final int LIFE = 80;

	private static final class Group {
		String key = "";
		int seen;
		final WingMotion motion = new WingMotion();
		Particle[] cur = new Particle[0];
		int[] born = new int[0];
		final java.util.List<Object[]> dying = new java.util.ArrayList<>();

		void clear() {
			for (Particle pt : cur) if (pt != null) pt.remove();
			for (Object[] d : dying) ((Particle) d[0]).remove();
			cur = new Particle[0];
			born = new int[0];
			dying.clear();
			key = "";
		}
	}

	private static final java.util.Map<java.util.UUID, Group> WING = new java.util.HashMap<>();
	private static final java.util.Map<java.util.UUID, Group> HALO = new java.util.HashMap<>();

	private static void sweep(java.util.Map<java.util.UUID, Group> map) {
		map.values().removeIf(g -> {
			if (g.seen == tickN) return false;
			g.clear();
			return true;
		});
	}

	private static void clearAll() {
		for (Group g : WING.values()) g.clear();
		for (Group g : HALO.values()) g.clear();
		WING.clear();
		HALO.clear();
	}

	private static void place(Minecraft mc, Group g, String key, double[] xs, double[] ys, double[] zs, int[] rgb, float size) {
		g.seen = tickN;
		int n = xs.length;
		if (!key.equals(g.key) || g.cur.length != n) {
			g.clear();
			g.key = key;
			g.cur = new Particle[n];
			g.born = new int[n];
		}
		for (int i = 0; i < n; i++) {
			Particle pt = g.cur[i];
			boolean due = pt == null || !pt.isAlive() || tickN - g.born[i] >= LIFE - 8;
			if (due) {
				Particle np = mc.particleEngine.createParticle(net.aurora.boost.compat.Compat.dust(rgb[i], size), xs[i], ys[i], zs[i], 0, 0, 0);
				if (np != null) {
					np.setLifetime(LIFE);
					if (pt != null && pt.isAlive()) g.dying.add(new Object[] {pt, i, tickN + 6});
					g.cur[i] = np;
					g.born[i] = pt == null ? tickN - RND.nextInt(LIFE - 24) : tickN;
				}
			} else {
				pt.setPos(xs[i], ys[i], zs[i]);
			}
		}
		for (java.util.Iterator<Object[]> it = g.dying.iterator(); it.hasNext();) {
			Object[] d = it.next();
			Particle pt = (Particle) d[0];
			int slot = (Integer) d[1];
			if (tickN >= (Integer) d[2] || !pt.isAlive() || slot >= n) {
				pt.remove();
				it.remove();
			} else {
				pt.setPos(xs[slot], ys[slot], zs[slot]);
			}
		}
	}


	private static int mix(int a, int b, double t) {
		t = Math.max(0, Math.min(1, t));
		int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return r << 16 | g << 8 | bl;
	}

	private record Pt(double l, double h, double b, int rgb) {
	}

	private static float[] glide(String style) {
		return switch (style) {
			case "angel" -> new float[] {24, 0.75F, 0.45F};
			case "dragon" -> new float[] {34, 0.6F, 0.3F};
			case "butterfly" -> new float[] {38, 1.9F, 0.35F};
			case "phoenix" -> new float[] {30, 0.85F, 0.15F};
			case "bat" -> new float[] {30, 2.2F, 0.3F};
			case "ender" -> new float[] {20, 1.0F, 0.3F};
			default -> new float[] {18, 0.5F, 0};
		};
	}

	private static void wings(Minecraft mc, Player p, Cosmetics.Cosm cosm) {
		String style = cosm.wings();
		double speed = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
		Group grp = WING.computeIfAbsent(p.getUUID(), u -> new Group());
		float[] gl = glide(style);
		boolean flying = p.isFallFlying();
		grp.motion.advance(tickN, flying, p.getXRot(), gl, 4.4F);
		double ground = speed > 0.03 && !flying ? 16 : 7, air = grp.motion.glideAmp(gl) * CosmeticLayer.strength(cosm, style);
		double k0 = grp.motion.glide;
		grp.motion.toward(0, (float) ground, 1);
		double flap = CosmeticModels.beat(grp.motion.phase, 0.4F * (float) k0) * Math.toRadians(grp.motion.amp + (air - grp.motion.amp) * k0);
		double sneak = p.isCrouching() ? 0.84 : 1.0;
		double yaw = Math.toRadians(p.yBodyRot);
		double fx = -Math.sin(yaw), fz = Math.cos(yaw);
		double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
		double tilt = Math.toRadians(90 + p.getXRot()) * Math.min(1, flying ? p.getFallFlyingTicks() * p.getFallFlyingTicks() / 100.0 : 0);
		double ct = Math.cos(tilt), st = Math.sin(tilt);
		java.util.List<Pt> pts = new java.util.ArrayList<>();
		build(style, pts, flap);
		int n = pts.size() * 2;
		double[] xs = new double[n], ys = new double[n], zs = new double[n];
		int[] rgb = new int[n];
		int k = 0;
		for (Pt pt : pts) {
			double h = pt.h * sneak;
			double fwd = h * st - pt.b * ct, up = h * ct + pt.b * st;
			for (int s = -1; s <= 1; s += 2) {
				xs[k] = p.getX() + rx * (s * pt.l) + fx * fwd;
				zs[k] = p.getZ() + rz * (s * pt.l) + fz * fwd;
				ys[k] = p.getY() + up;
				rgb[k] = pt.rgb;
				k++;
			}
		}
		place(mc, grp, style, xs, ys, zs, rgb, 0.8F);
	}

	private static void feather(java.util.List<Pt> out, double h0, double deg, double len, double flap, int c0, int c1) {
		double phi = Math.toRadians(deg);
		for (int i = 0; i <= 13; i++) {
			double t = i / 13.0;
			double l = 0.14 + len * t * Math.cos(phi);
			double h = h0 + len * t * Math.sin(phi) * 0.95 - 0.28 * t * t;
			double b = 0.2 + 0.28 * t;
			double dl = l - 0.14, db = b - 0.2;
			double l2 = 0.14 + dl * Math.cos(flap) - db * Math.sin(flap);
			double b2 = 0.2 + dl * Math.sin(flap) + db * Math.cos(flap);
			out.add(new Pt(l2, h, b2, mix(c0, c1, t)));
		}
	}

	private static void build(String style, java.util.List<Pt> out, double flap) {
		double h0 = 1.14;
		switch (style) {
			case "angel", "phoenix", "aurora", "ender" -> {
				double[] deg = {24, 37, 50, 63, 76, 89, 102};
				double[] len = {1.2, 1.32, 1.28, 1.14, 0.98, 0.8, 0.6};
				for (int k = 0; k < deg.length; k++) {
					int c0, c1;
					switch (style) {
						case "angel" -> { c0 = 0xFFFFFF; c1 = 0xBFDFFF; }
						case "phoenix" -> { c0 = 0xFF3A00; c1 = 0xFFD23A; }
						case "aurora" -> { c0 = mix(0x8B5CF6, 0x22D3EE, k / 6.0); c1 = mix(0xC4B5FD, 0x99F6E4, k / 6.0); }
						default -> { c0 = 0xB43CFF; c1 = 0xFF6EFF; }
					}
					feather(out, h0, deg[k], len[k], flap, c0, c1);
				}
			}
			case "dragon", "bat" -> {
				int c0 = style.equals("dragon") ? 0xA0141E : 0x3C2850;
				int c1 = style.equals("dragon") ? 0x30102A : 0x8C64B4;
				double[][] tips = {{1.05, h0 + 0.95}, {1.3, h0 + 0.35}, {1.05, h0 - 0.35}};
				double[] ctrl = {0.45, h0 + 0.6};
				for (int i = 0; i <= 5; i++) {
					double t = i / 5.0;
					out.add(new Pt(0.14 + (ctrl[0] - 0.14) * t, h0 + (ctrl[1] - h0) * t, 0.2 + 0.1 * t, c0));
				}
				for (double[] tp : tips) {
					for (int i = 1; i <= 6; i++) {
						double t = i / 6.0;
						double l = ctrl[0] + (tp[0] - ctrl[0]) * t, h = ctrl[1] + (tp[1] - ctrl[1]) * t;
						double b = 0.3 + 0.3 * t;
						double dl = l - 0.14, db = b - 0.2;
						out.add(new Pt(0.14 + dl * Math.cos(flap) - db * Math.sin(flap), h, 0.2 + dl * Math.sin(flap) + db * Math.cos(flap), mix(c0, c1, t)));
					}
				}
				for (int k = 0; k < tips.length - 1; k++) {
					double ml = (tips[k][0] + tips[k + 1][0]) / 2 * 0.7 + 0.14 * 0.3, mh = (tips[k][1] + tips[k + 1][1]) / 2 * 0.9 + h0 * 0.1;
					for (int i = 1; i < 6; i++) {
						double t = i / 6.0, u = 1 - t;
						double l = u * u * tips[k][0] + 2 * u * t * ml + t * t * tips[k + 1][0];
						double h = u * u * tips[k][1] + 2 * u * t * mh + t * t * tips[k + 1][1];
						double b = 0.6;
						double dl = l - 0.14, db = b - 0.2;
						out.add(new Pt(0.14 + dl * Math.cos(flap) - db * Math.sin(flap), h, 0.2 + dl * Math.sin(flap) + db * Math.cos(flap), mix(c0, c1, 0.6)));
					}
				}
			}
			case "butterfly" -> {
				double[][] lobes = {{0.62, h0 + 0.5, 0.55, 0.48}, {0.45, h0 - 0.4, 0.34, 0.32}};
				int[] cols = {0xFF78C8, 0x50C8FF};
				for (int k = 0; k < lobes.length; k++) {
					for (int i = 0; i < 14; i++) {
						double a = i / 14.0 * Math.PI * 2;
						double l = lobes[k][0] + Math.cos(a) * lobes[k][2];
						double h = lobes[k][1] + Math.sin(a) * lobes[k][3];
						double b = 0.2 + 0.1 * Math.abs(l);
						double dl = l - 0.14, db = b - 0.2;
						out.add(new Pt(0.14 + dl * Math.cos(flap) - db * Math.sin(flap), h, 0.2 + dl * Math.sin(flap) + db * Math.cos(flap), mix(cols[k], 0xFFE070, (Math.sin(a) + 1) / 2 * 0.5)));
					}
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * Math.PI * 2 + 0.6;
						double l = lobes[k][0] + Math.cos(a) * lobes[k][2] * 0.45;
						double h = lobes[k][1] + Math.sin(a) * lobes[k][3] * 0.45;
						out.add(new Pt(l, h, 0.24, 0xFFFFFF));
					}
				}
			}
			default -> {
			}
		}
	}


	private static void halo(Minecraft mc, Player p, String style) {
		double y = p.getY() + p.getBbHeight() + 0.3;
		double rot = tickN * 0.09;
		int n = 8;
		double[] xs = new double[n], ys = new double[n], zs = new double[n];
		int[] rgb = new int[n];
		for (int i = 0; i < n; i++) {
			double a = rot + i * Math.PI * 2 / n;
			xs[i] = p.getX() + Math.cos(a) * 0.34;
			zs[i] = p.getZ() + Math.sin(a) * 0.34;
			ys[i] = y;
			rgb[i] = switch (style) {
				case "gold" -> 0xFFD23C;
				case "ice" -> 0xAAE6FF;
				case "fire" -> mix(0xFF4A00, 0xFFC83C, (Math.sin(i * 0.9) + 1) / 2);
				case "pink" -> 0xFF78C8;
				case "toxic" -> i % 2 == 0 ? 0x84FF2E : 0x3A9D0A;
				case "void" -> i % 3 == 0 ? 0xC084FC : 0x3B0A78;
				case "rainbow" -> java.awt.Color.HSBtoRGB(i / 8F, 0.65F, 1F) & 0xFFFFFF;
				default -> i % 2 == 0 ? 0x8B5CF6 : 0x22D3EE;
			};
		}
		place(mc, HALO.computeIfAbsent(p.getUUID(), u -> new Group()), style, xs, ys, zs, rgb, 0.8F);
	}


	private static void trail(ClientLevel level, Player p, String style) {
		double speed = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
		if (speed < 0.02) return;
		double x = p.getX() + (RND.nextDouble() - 0.5) * 0.4, z = p.getZ() + (RND.nextDouble() - 0.5) * 0.4;
		double y = p.getY() + 0.1 + RND.nextDouble() * 0.15;
		ParticleOptions o;
		double vx = 0, vy = 0.02, vz = 0;
		switch (style) {
			case "flame" -> o = ParticleTypes.FLAME;
			case "hearts" -> {
				if (tickN % 4 != 0) return;
				o = ParticleTypes.HEART;
				y += 0.6;
			}
			case "notes" -> {
				if (tickN % 4 != 0) return;
				o = ParticleTypes.NOTE;
				y += 0.6;
				vx = RND.nextDouble();
			}
			case "snow" -> o = ParticleTypes.SNOWFLAKE;
			case "stardust" -> {
				o = ParticleTypes.END_ROD;
				vy = 0.01;
			}
			case "enchant" -> {
				o = ParticleTypes.ENCHANT;
				y += 0.8;
			}
			case "soul" -> o = ParticleTypes.SOUL_FIRE_FLAME;
			case "cherry" -> {
				o = ParticleTypes.CHERRY_LEAVES;
				y += 0.9;
			}
			case "spark" -> o = ParticleTypes.ELECTRIC_SPARK;
			case "bubbles" -> {
				if (tickN % 2 != 0) return;
				o = ParticleTypes.BUBBLE_POP;
				y += RND.nextDouble() * 0.9;
			}
			case "glow" -> {
				o = ParticleTypes.GLOW;
				y += RND.nextDouble() * 0.6;
			}
			default -> o = ParticleTypes.WITCH;
		}
		level.addParticle(o, true, x, y, z, vx, vy, vz);
	}
}
