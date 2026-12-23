package net.aurora.boost;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.compat.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class SceneShots {
	private record View(double x, double y, double z, float yaw, float pitch, double score) {}

	private static volatile List<View> found = List.of();

	private SceneShots() {}

	private static void cmd(Minecraft mc, String c) {
		var srv = mc.getSingleplayerServer();
		srv.execute(() -> srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(srv.getPlayerList().getPlayers().get(0)).withSuppressedOutput(), c));
	}

	private static void shaders(boolean on) {
		try {
			Object api = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null);
			Object cfg = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getConfig").invoke(api);
			Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig").getMethod("setShadersEnabledAndApply", boolean.class).invoke(cfg, on);
		} catch (ReflectiveOperationException e) {
			AuroraBoost.LOGGER.error("STYLETEST Shader", e);
		}
	}

	static void plan(Minecraft mc, String spec) {
		Compat.hideHud(mc);
		mc.options.renderDistance().set(24);
		mc.options.fov().set(70);
		mc.options.fovEffectScale().set(0.0);
		for (String c : new String[] {"gamerule advance_time false", "gamerule spawn_mobs false", "weather clear 1000000", "gamemode spectator @a", "difficulty peaceful"}) cmd(mc, c);
		for (String entry : spec.split(";")) {
			String[] p = entry.split("\\|");
			if (p[0].equals("find")) find(mc, p);
			else fixed(mc, p);
		}
	}

	private static void find(Minecraft mc, String[] p) {
		String dim = p[1];
		String biome = p[2];
		String want = p[3];
		int time = Integer.parseInt(p[4]);
		int count = Integer.parseInt(p[5]);
		String tag = biome + (p.length > 6 ? "_" + p[6] : "");
		int far = p.length > 6 ? Integer.parseInt(p[6]) : 0;
		StyleTest.add("x_go_" + tag, 5, () -> {
			cmd(mc, "time set " + time);
			cmd(mc, "execute in minecraft:" + dim + " run tp @s " + far + " 90 " + far + " 0 10");
		});
		StyleTest.add("x_load_" + tag, 100, () -> {});
		StyleTest.add("x_biome_" + tag, 5, () -> mc.getSingleplayerServer().execute(() -> {
			ServerPlayer pl = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
			ServerLevel level = (ServerLevel) pl.level();
			var key = ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(biome));
			var hit = level.findClosestBiome3d(h -> h.is(key), pl.blockPosition(), 6400, 32, 64);
			if (hit == null) {
				AuroraBoost.LOGGER.info("STYLETEST Biom {} fehlt", biome);
				return;
			}
			BlockPos b = hit.getFirst();
			AuroraBoost.LOGGER.info("STYLETEST Biom {} bei {}", biome, b);
			pl.connection.teleport(b.getX(), Math.max(70, b.getY()), b.getZ(), 0F, 10F);
		}));
		StyleTest.add("x_chunks_" + tag, 260, () -> {});
		StyleTest.add("x_scan_" + tag, 200, () -> mc.getSingleplayerServer().execute(() -> scan(mc, dim, want, count)));
		for (int i = 0; i < count; i++) {
			int n = i;
			StyleTest.add("scene_" + tag + "_" + n, 90, () -> {
				if (n >= found.size()) return;
				View v = found.get(n);
				AuroraBoost.LOGGER.info("STYLETEST Blick {}_{}: {} {} {} {} {} ({})", tag, n, v.x, v.y, v.z, v.yaw, v.pitch, String.format("%.2f", v.score));
				cmd(mc, "execute in minecraft:" + dim + " run tp @s " + v.x + " " + v.y + " " + v.z + " " + v.yaw + " " + v.pitch);
			});
		}
	}

	private static void scan(Minecraft mc, String dim, String want, int count) {
		ServerPlayer pl = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
		ServerLevel level = (ServerLevel) pl.level();
		var rnd = new java.util.Random(7);
		boolean over = dim.equals("overworld");
		List<View> all = new ArrayList<>();
		long t0 = System.currentTimeMillis();
		for (int i = 0; i < 500 && System.currentTimeMillis() - t0 < 9000; i++) {
			int x = pl.getBlockX() + rnd.nextInt(161) - 80;
			int z = pl.getBlockZ() + rnd.nextInt(161) - 80;
			int y;
			if (dim.equals("the_nether")) y = 36 + rnd.nextInt(55);
			else y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 3 + rnd.nextInt(over ? 12 : 22);
			if (!level.getBlockState(new BlockPos(x, y, z)).isAir() || !level.getBlockState(new BlockPos(x, y + 2, z)).isAir()) continue;
			Vec3 eye = new Vec3(x + .5, y + 1.62, z + .5);
			for (int yaw = 0; yaw < 360; yaw += 45) {
				double near = 0, hits = 0, sky = 0, low = 0, sum = 0, sq = 0;
				int n = 0, upper = 0, lower = 0;
				for (int a = -44; a <= 44; a += 11) for (int e = -28; e <= 32; e += 12) {
					n++;
					Vec3 dir = Vec3.directionFromRotation(e, yaw + a);
					BlockHitResult h = level.clip(new ClipContext(eye, eye.add(dir.scale(110)), ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, pl));
					boolean miss = h.getType() == HitResult.Type.MISS;
					double d = miss ? 110 : h.getLocation().distanceTo(eye);
					if (d < 7) near++;
					double l = Math.log(d);
					sum += l;
					sq += l * l;
					if (e < 0) {
						upper++;
						if (miss) sky++;
					} else {
						lower++;
						if (!miss) low++;
					}
					if (!miss && d > 6) {
						String id = level.getBlockState(h.getBlockPos()).toString();
						for (String w : want.split(",")) if (id.contains(w)) hits++;
					}
				}
				double dev = Math.sqrt(Math.max(0, sq / n - (sum / n) * (sum / n)));
				double score = -4 * near / n + 2.5 * Math.min(.4, hits / n) + .6 * dev;
				if (over) score += .9 * Math.min(.75, sky / upper) + .5 * low / lower;
				else score += .25 * sum / n;
				all.add(new View(eye.x, y, eye.z, yaw, over ? 4 : 6, score));
			}
		}
		all.sort((a, b) -> Double.compare(b.score, a.score));
		List<View> out = new ArrayList<>();
		for (View v : all) {
			if (out.size() >= count) break;
			if (out.stream().noneMatch(o -> Math.hypot(o.x - v.x, o.z - v.z) < 22 && Math.abs(o.yaw - v.yaw) < 60)) out.add(v);
		}
		found = out;
		AuroraBoost.LOGGER.info("STYLETEST Suche {} Blicke in {} ms", all.size(), System.currentTimeMillis() - t0);
	}

	private static volatile boolean maskDone;

	private static void mask(Minecraft mc, String name, Vec3 eye, float yaw, float pitch, int w, int h) {
		var level = mc.level;
		var pl = mc.player;
		double tan = Math.tan(Math.toRadians(70) / 2);
		Vec3 fwd = Vec3.directionFromRotation(pitch, yaw);
		Vec3 up = Vec3.directionFromRotation(pitch - 90F, yaw);
		Vec3 right = fwd.cross(up);
		var img = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
		Thread t = new Thread(() -> {
			long t0 = System.currentTimeMillis();
			java.util.stream.IntStream.range(0, h).parallel().forEach(y -> {
				for (int x = 0; x < w; x++) {
					double u = (2.0 * (x + .5) / w - 1) * tan * w / h;
					double v = (1 - 2.0 * (y + .5) / h) * tan;
					Vec3 dir = fwd.add(right.scale(u)).add(up.scale(v)).normalize();
					BlockHitResult r = level.clip(new ClipContext(eye, eye.add(dir.scale(400)), ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, pl));
					int c = 0;
					int d = 255;
					int light = 0;
					if (r.getType() != HitResult.Type.MISS) {
						BlockPos b = r.getBlockPos();
						var st = level.getBlockState(b);
						d = (int) Math.min(254, r.getLocation().distanceTo(eye) / 400 * 254);
						c = 80;
						if (st.getCollisionShape(level, b).isEmpty()) c = 120;
						var fl = level.getFluidState(b);
						boolean top = r.getLocation().y >= b.getY() + .8;
						if (!fl.isEmpty() && st.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) c = fl.is(net.minecraft.tags.FluidTags.LAVA) ? 255 : 200;
						else if (!fl.isEmpty() && top) c = 200;
						light = st.getLightEmission() * 16;
					}
					img.setRGB(x, y, c << 16 | d << 8 | light);
				}
			});
			try {
				javax.imageio.ImageIO.write(img, "png", new java.io.File(mc.gameDirectory, "screenshots/mask_" + name + ".png"));
			} catch (java.io.IOException e) {
				AuroraBoost.LOGGER.error("STYLETEST Maske", e);
			}
			maskDone = true;
			AuroraBoost.LOGGER.info("STYLETEST Maske {} fertig in {} ms", name, System.currentTimeMillis() - t0);
		}, "scene-mask");
		t.setDaemon(true);
		t.start();
	}

	private static void fixed(Minecraft mc, String[] p) {
		String name = p[1];
		String dim = p[2];
		String at = p[3];
		StyleTest.add("x_fix_" + name, 320, () -> {
			cmd(mc, "execute in minecraft:" + dim + " run tp @s " + at);
			if (dim.equals("the_end")) cmd(mc, "execute in minecraft:the_end run kill @e[type=minecraft:ender_dragon]");
			for (int i = 5; i < p.length; i++) cmd(mc, "execute in minecraft:" + dim + " run " + p[i]);
		});
		for (String t : p[4].split(",")) StyleTest.add("fix_" + name + "_" + t, 140, () -> {
			cmd(mc, "time set " + t);
			cmd(mc, "execute in minecraft:" + dim + " run tp @s " + at);
			for (int i = 5; i < p.length; i++) cmd(mc, "execute in minecraft:" + dim + " run " + p[i]);
		});
		StyleTest.add("x_plain_" + name, 60, () -> {
			shaders(false);
			cmd(mc, "time set 6000");
			mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
		});
		StyleTest.add("fix_" + name + "_plain", 120, () -> {});
		StyleTest.add("x_mask_" + name, 5, () -> {
			maskDone = false;
			Vec3 eye = mc.player.getEyePosition();
			float yaw = mc.player.getYRot();
			float pitch = mc.player.getXRot();
			int w = mc.getWindow().getWidth();
			int h = mc.getWindow().getHeight();
			AuroraBoost.LOGGER.info("STYLETEST Maske {} {} {} {} {}x{}", name, eye, yaw, pitch, w, h);
			mask(mc, name, eye, yaw, pitch, w, h);
		});
		StyleTest.add("x_maskwait_" + name, 70, () -> {});
		StyleTest.add("x_shader_" + name, 200, () -> shaders(true));
	}
}
