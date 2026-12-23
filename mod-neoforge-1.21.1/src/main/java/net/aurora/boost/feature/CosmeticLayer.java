package net.aurora.boost.feature;

import com.mojang.blaze3d.vertex.PoseStack;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.social.Social;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

public final class CosmeticLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
	private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "textures/cosmetic/white.png");
	private static final int FULL_BRIGHT = 0xF000F0;
	public static final int MENU_ID = -0x41C0;
	public CosmeticLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
		super(parent);
	}

	public static final class State {
		public int id;
		public boolean isInvisible;
		public boolean isSpectator;
		public boolean isFallFlying;
		public boolean isCrouching;
		public float ageInTicks;
		public float xRot;
		public float walkAnimationSpeed;
		public float scale = 1F;
		public float capeFlap;
		public float capeLean;
		public float capeLean2;
		public float elytraRotX;
		public float elytraRotY;
		public float elytraRotZ;
		public double x;
		public double y;
		public double z;
		public net.minecraft.world.entity.Pose pose = net.minecraft.world.entity.Pose.STANDING;
		public net.minecraft.world.item.ItemStack headEquipment = net.minecraft.world.item.ItemStack.EMPTY;
		public net.minecraft.world.item.ItemStack chestEquipment = net.minecraft.world.item.ItemStack.EMPTY;
	}

	static void run(MultiBufferSource nc, PoseStack ps, RenderType rt, java.util.function.BiConsumer<PoseStack.Pose, VertexConsumer> f) {
		f.accept(ps.last(), nc.getBuffer(rt));
	}

	public static State stateOf(AbstractClientPlayer p, float pt, float age, float walk, float headPitch) {
		State st = new State();
		st.id = p.getId();
		st.isInvisible = p.isInvisible();
		st.isSpectator = p.isSpectator();
		st.isFallFlying = p.isFallFlying();
		st.isCrouching = p.isCrouching();
		st.ageInTicks = age;
		st.xRot = headPitch;
		st.walkAnimationSpeed = walk;
		st.scale = 1F;
		st.pose = p.getPose();
		st.x = net.minecraft.util.Mth.lerp(pt, p.xo, p.getX());
		st.y = net.minecraft.util.Mth.lerp(pt, p.yo, p.getY());
		st.z = net.minecraft.util.Mth.lerp(pt, p.zo, p.getZ());
		st.headEquipment = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
		st.chestEquipment = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
		double d0 = net.minecraft.util.Mth.lerp(pt, p.xCloakO, p.xCloak) - st.x;
		double d1 = net.minecraft.util.Mth.lerp(pt, p.yCloakO, p.yCloak) - st.y;
		double d2 = net.minecraft.util.Mth.lerp(pt, p.zCloakO, p.zCloak) - st.z;
		float body = net.minecraft.util.Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
		double sin = net.minecraft.util.Mth.sin(body * 0.017453292F);
		double cos = -net.minecraft.util.Mth.cos(body * 0.017453292F);
		float f1 = net.minecraft.util.Mth.clamp((float) d1 * 10F, -6F, 32F);
		float f2 = net.minecraft.util.Mth.clamp((float) (d0 * sin + d2 * cos) * 100F, 0F, 150F);
		float f3 = net.minecraft.util.Mth.clamp((float) (d0 * cos - d2 * sin) * 100F, -20F, 20F);
		float bob = net.minecraft.util.Mth.lerp(pt, p.oBob, p.bob);
		f1 += net.minecraft.util.Mth.sin(net.minecraft.util.Mth.lerp(pt, p.walkDistO, p.walkDist) * 6F) * 32F * bob;
		st.capeFlap = f1;
		st.capeLean = f2;
		st.capeLean2 = f3;
		float rx = 0.2617994F, rz = -0.2617994F, ry = 0F;
		if (st.isFallFlying) {
			float k = 1F;
			net.minecraft.world.phys.Vec3 v = p.getDeltaMovement();
			if (v.y < 0.0) k = 1F - (float) Math.pow(-v.normalize().y, 1.5);
			rx = k * 0.34906584F + (1F - k) * rx;
			rz = k * (-1.5707964F) + (1F - k) * rz;
		} else if (st.isCrouching) {
			rx = 0.6981317F;
			rz = -0.7853982F;
			ry = 0.08726646F;
		}
		st.elytraRotX = rx;
		st.elytraRotY = ry;
		st.elytraRotZ = rz;
		return st;
	}

	@Override
	public void render(PoseStack ps, MultiBufferSource nc, int light, AbstractClientPlayer entity, float limbSwing, float walk, float pt, float age, float headYaw, float headPitch) {
		render(ps, nc, light, stateOf(entity, pt, age, walk, headPitch), entity);
	}

	public void render(PoseStack ps, MultiBufferSource nc, int light, State st, AbstractClientPlayer pl0) {
		if (st.isInvisible || st.isSpectator) return;
		Minecraft mc = Minecraft.getInstance();
		String me = mc.getUser() == null ? "" : mc.getUser().getName();
		AbstractClientPlayer pl = pl0;
		String name;
		if (st.id == MENU_ID) name = me;
		else {
			if (pl == null) return;
			name = pl.getGameProfile().getName();
		}
		if (!name.equalsIgnoreCase(me) && !Social.isAurora(name)) return;
		Cosmetics.Cosm c = Cosmetics.of(name, me);
		boolean glider = wearsGlider(st);
		boolean own = glider && AuroraConfig.get().elytraCosmetics;
		if (!c.cape().isEmpty() && !st.isFallFlying && !glider) cloth(ps, nc, st, c.cape(), light);
		if (own && c.wing3().isEmpty()) elytra(ps, nc, st, c.cape(), light);
		if (c.wing3().isEmpty() && c.hat().isEmpty() && c.pet().isEmpty() && c.aura().isEmpty() && c.back().isEmpty() && c.face().isEmpty()) return;
		if (pl != null && mc.player != null && pl.distanceToSqr(mc.player) > 80 * 80) return;
		PlayerModel<AbstractClientPlayer> model = getParentModel();
		if (!c.wing3().isEmpty() && (own || !st.isFallFlying)) {
			CosmeticModels.Model m = CosmeticModels.get("wing", c.wing3());
			if (m != null) {
				ps.pushPose();
				model.body.translateAndRotate(ps);
				ps.translate(0F, 0F, (c.cape().isEmpty() || glider ? 0.9F : 1.9F) / 16F);
				WingMotion mo = WingMotion.of(st.id);
				float dt = Float.isNaN(mo.lastAge()) ? 0 : st.ageInTicks - mo.lastAge();
				mo.advance(st.ageInTicks, own && st.isFallFlying, st.xRot, m.glide, own ? 1.6F : 4F);
				CosmeticModels.Pose pose = new CosmeticModels.Pose();
				if (own) {
					float spread = spread(st);
					float k = mo.glide * spread;
					pose.fold = 1 - spread;
					pose.lag = 0.075F + (m.glide[3] - 0.075F) * k;
					pose.skew = 0.4F * k;
					mo.toward(44 - 41 * spread + (m.glide[4] - 3) * k, 2, dt);
					draw(ps, nc, m, st.ageInTicks, mo.base, mo.amp + (mo.glideAmp(m.glide) * strength(c, c.wing3()) - mo.amp) * k, (float) mo.phase, pose, light, null, false);
				} else {
					float amp = st.walkAnimationSpeed > 0.05F ? m.flap[1] : m.flap[0];
					mo.toward(amp * 0.6F, amp, dt);
					draw(ps, nc, m, st.ageInTicks, mo.base, mo.amp, (float) mo.phase, pose, light, null, false);
				}
				ps.popPose();
			}
		}
		extras(ps, nc, st, pl, c, glider, light);
		if (!c.hat().isEmpty() && st.headEquipment.isEmpty()) {
			CosmeticModels.Model m = CosmeticModels.get("hat", c.hat());
			if (m != null) {
				ps.pushPose();
				model.head.translateAndRotate(ps);
				draw(ps, nc, m, st.ageInTicks, 0F, 0F, 0F, null, light, null, false);
				ps.popPose();
			}
		}
	}

	private void extras(PoseStack ps, MultiBufferSource nc, State st, AbstractClientPlayer pl, Cosmetics.Cosm c, boolean glider, int light) {
		PlayerModel<AbstractClientPlayer> model = getParentModel();
		org.joml.Matrix4f root = pl == null ? null : Emotes.root(pl);
		if (root != null) {
			ps.pushPose();
			ps.mulPose(root.invert());
		}
		if (!c.aura().isEmpty()) aura(ps, nc, st, CosmeticModels.get("aura", c.aura()), light);
		if (!c.pet().isEmpty()) drawAt(ps, nc, CosmeticModels.get("pet", c.pet()), st, light, null, 0F);
		if (root != null) ps.popPose();
		if (!c.back().isEmpty() && !glider) {
			float dz = !c.cape().isEmpty() ? 1.2F : st.chestEquipment.isEmpty() ? 0F : 0.8F;
			drawAt(ps, nc, CosmeticModels.get("back", c.back()), st, light, model.body, dz);
		}
		if (!c.face().isEmpty() && st.headEquipment.isEmpty()) drawAt(ps, nc, CosmeticModels.get("face", c.face()), st, light, model.head, 0F);
	}

	private static final float GROUND_FADE = 2.5F;

	private static void aura(PoseStack ps, MultiBufferSource nc, State st, CosmeticModels.Model m, int light) {
		if (m == null) return;
		drawAt(ps, nc, m, st, light, null, 0F);
		float h = groundGap(st);
		if (!(h < GROUND_FADE)) return;
		float k = h / GROUND_FADE;
		float fade = (1F - k) * (1F - k * 0.5F);
		if (fade < 0.02F) return;
		float sc = st.scale > 0F ? st.scale : 1F;
		float s = 1F - 0.35F * k;
		ps.pushPose();
		ps.translate(0F, (24F + h * 16F / sc - (st.isCrouching ? 2F : 0F)) / 16F, 0F);
		ps.scale(s, 1F, s);
		ps.translate(0F, -24F / 16F, 0F);
		drawGround(ps, nc, m, st.ageInTicks, light, fade);
		ps.popPose();
	}

	private static float groundGap(State st) {
		if (st.id == MENU_ID) return Float.NaN;
		if (st.pose != net.minecraft.world.entity.Pose.STANDING && st.pose != net.minecraft.world.entity.Pose.CROUCHING) return Float.NaN;
		net.minecraft.client.multiplayer.ClientLevel lv = Minecraft.getInstance().level;
		if (lv == null) return Float.NaN;
		double best = Double.NEGATIVE_INFINITY;
		for (int i = 0; i < 5; i++) {
			double x = st.x + (i == 1 ? 0.29 : i == 2 ? -0.29 : 0), z = st.z + (i == 3 ? 0.29 : i == 4 ? -0.29 : 0);
			best = Math.max(best, groundBelow(lv, x, st.y, z));
		}
		return best == Double.NEGATIVE_INFINITY ? Float.NaN : (float) Math.max(0D, st.y - best);
	}

	private static double groundBelow(net.minecraft.client.multiplayer.ClientLevel lv, double x, double y, double z) {
		net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
		int bx = net.minecraft.util.Mth.floor(x), bz = net.minecraft.util.Mth.floor(z);
		int low = net.minecraft.util.Mth.floor(y - GROUND_FADE) - 1;
		for (int by = net.minecraft.util.Mth.floor(y + 0.05); by >= low; by--) {
			p.set(bx, by, bz);
			net.minecraft.world.phys.shapes.VoxelShape sh = lv.getBlockState(p).getCollisionShape(lv, p);
			if (sh.isEmpty()) continue;
			double top = by + sh.max(net.minecraft.core.Direction.Axis.Y);
			if (top > y + 0.05) return Double.NEGATIVE_INFINITY;
			return top;
		}
		return Double.NEGATIVE_INFINITY;
	}

	private static void drawGround(PoseStack ps, MultiBufferSource nc, CosmeticModels.Model m, float age, int light, float fade) {
		final float t = (age % 72000F) / 20F;
		for (int pass = 0; pass < 2; pass++) {
			final boolean mist = pass == 0;
			boolean any = false;
			for (CosmeticModels.Group g : m.groups) any |= g.ground && g.mist == mist && g.uv == null;
			if (!any) continue;
			run(nc, ps, mist ? RenderType.entityShadow(WHITE) : clear(), (pose0, vc) -> {
				for (CosmeticModels.Group g : m.groups) {
					if (!g.ground || g.mist != mist || g.uv != null) continue;
					final float glow = Math.min(1F, CosmeticModels.glow(g, t));
					final int lit = light(light, glow);
					final float k = Math.min(1F, glow * 1.25F);
					CosmeticModels.emit(m, g, t, 0F, 0F, 0F, null, (x, y, z, nx, ny, nz, c, u, v) ->
						vc.addVertex(pose0, x / 16F, y / 16F, z / 16F).setColor(c >> 16 & 255, c >> 8 & 255, c & 255, Math.round((c >>> 24) * fade)).setUv(u, v)
							.setOverlay(OverlayTexture.NO_OVERLAY).setLight(lit).setNormal(pose0, nx * (1 - k), ny * (1 - k) - k, nz * (1 - k)));
				}
			});
		}
	}

	private static void drawAt(PoseStack ps, MultiBufferSource nc, CosmeticModels.Model m, State st, int light, net.minecraft.client.model.geom.ModelPart part, float dz) {
		if (m == null) return;
		ps.pushPose();
		if (part != null) part.translateAndRotate(ps);
		if (dz != 0F) ps.translate(0F, 0F, dz / 16F);
		draw(ps, nc, m, st.ageInTicks, 0F, 0F, 0F, null, light, null, false);
		ps.popPose();
	}

	static float strength(Cosmetics.Cosm c, String wing) {
		return "phoenix".equals(wing) ? c.flap() / 100F : 1F;
	}

	private static boolean wearsGlider(State st) {
		return st.chestEquipment.is(net.minecraft.world.item.Items.ELYTRA);
	}

	private static Cosmetics.Cosm of(State st, AbstractClientPlayer pl) {
		Minecraft mc = Minecraft.getInstance();
		String me = mc.getUser() == null ? "" : mc.getUser().getName();
		String name = pl.getGameProfile().getName();
		return name.equalsIgnoreCase(me) || Social.isAurora(name) ? Cosmetics.of(name, me) : null;
	}

	public static boolean replacesElytra(AbstractClientPlayer pl) {
		return replacesElytra(stateOf(pl, 1F, pl.tickCount, 0F, 0F), pl);
	}

	public static boolean replacesElytra(State st, AbstractClientPlayer pl) {
		if (!AuroraConfig.get().elytraCosmetics || st.isInvisible || st.isSpectator || !wearsGlider(st)) return false;
		Cosmetics.Cosm c = of(st, pl);
		if (c == null) return false;
		if (!c.wing3().isEmpty()) return CosmeticModels.get("wing", c.wing3()) != null;
		return !c.cape().isEmpty() && CosmeticModels.elytraFor(c.cape()) != null;
	}

	private static float spread(State st) {
		if (!st.isFallFlying && st.isCrouching) return 0.12F;
		return Math.max(0F, Math.min(1F, (-st.elytraRotZ - 0.2618F) / 1.309F));
	}

	private static void elytra(PoseStack ps, MultiBufferSource nc, State st, String cape, int light) {
		CosmeticModels.CapeElytra ce = CosmeticModels.elytraFor(cape);
		CosmeticModels.Model m = ce == null ? null : CosmeticModels.get("elytra", ce.shape());
		if (m == null) return;
		float spread = spread(st);
		CosmeticModels.Pose pose = new CosmeticModels.Pose();
		pose.x = st.elytraRotX;
		pose.y = st.elytraRotY;
		pose.z = st.elytraRotZ;
		pose.dy = st.isCrouching ? 3 : 0;
		pose.bend = 0.5F + 0.5F * spread;
		pose.flex = 0.35F + 0.9F * spread;
		WingMotion mo = WingMotion.of(st.id);
		mo.advance(st.ageInTicks, st.isFallFlying, st.xRot, m.glide, 1.6F);
		pose.flexPhase = (float) mo.phase;
		pose.beat = mo.glideAmp(m.glide) * mo.glide * spread;
		pose.lag = m.glide[3];
		pose.skew = 0.4F;
		pose.colors = ce.colors();
		draw(ps, nc, m, st.ageInTicks, 0F, 0F, 0F, pose, light, ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "textures/elytra/" + cape + ".png"), st.chestEquipment.hasFoil());
	}

	private static void draw(PoseStack ps, MultiBufferSource nc, CosmeticModels.Model m, float age, float base, float amp, float phase, CosmeticModels.Pose pose, int light, ResourceLocation tex, boolean foil) {
		final float t = (age % 72000F) / 20F;
		for (int pass = 0; pass < 3; pass++) {
			final int part = pass;
			boolean any = false;
			for (CosmeticModels.Group g : m.groups) any |= !g.ground && part(g) == part;
			if (!any || part == 2 && tex == null) continue;
			RenderType[] types = part == 2 ? net.aurora.boost.compat.Compat.cutout(tex, foil) : new RenderType[] {part == 1 ? clear() : RenderType.entityCutout(WHITE)};
			for (RenderType type : types) {
				run(nc, ps, type, (pose0, vc) -> {
					for (CosmeticModels.Group g : m.groups) {
						if (g.ground || part(g) != part) continue;
						final float glow = Math.min(1F, CosmeticModels.glow(g, t));
						final int lit = light(light, glow);
						final float k = Math.min(1F, glow * 1.25F);
						CosmeticModels.emit(m, g, t, base, amp, phase, pose, (x, y, z, nx, ny, nz, c, u, v) ->
							vc.addVertex(pose0, x / 16F, y / 16F, z / 16F).setColor(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24).setUv(u, v)
								.setOverlay(OverlayTexture.NO_OVERLAY).setLight(lit).setNormal(pose0, nx * (1 - k), ny * (1 - k) - k, nz * (1 - k)));
					}
				});
			}
		}
	}

	public static boolean legacyDepth;

	private static RenderType clear() {
		return legacyDepth ? RenderType.entityTranslucent(WHITE) : net.aurora.boost.compat.Compat.translucentNoDepth(WHITE);
	}

	private static int part(CosmeticModels.Group g) {
		return g.uv != null ? 2 : g.clear ? 1 : 0;
	}

	private static int light(int light, float glow) {
		if (glow >= 0.85F) return FULL_BRIGHT;
		int min = 9 + Math.round(glow * 6F);
		return Math.max(light >>> 20 & 15, min) << 20 | Math.max(light >>> 4 & 15, min) << 4;
	}

	private void cloth(PoseStack ps, MultiBufferSource nc, State st, String cape, int light) {
		int[] an = anim(cape);
		ResourceLocation tex = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "textures/cape/" + cape + (an == null ? "" : "_anim") + ".png");
		final float vs = 32F * (an == null ? 1 : an[0]);
		final float vo = an == null ? 0F : 32F * ((int) (st.ageInTicks / 20F * an[1]) % an[0]);
		final int n = 16;
		final float seg = 16F / n;
		float speed = Math.min(1F, st.walkAnimationSpeed * 1.6F);
		float baseX = 6F + st.capeLean / 2F + st.capeFlap;
		float baseZ = st.capeLean2 / 2F;
		if (st.isCrouching) baseX += 12F;
		final org.joml.Vector3f[][] p = new org.joml.Vector3f[n + 1][4];
		org.joml.Matrix4f mat = new org.joml.Matrix4f();
		for (int i = 0; i <= n; i++) {
			if (i < n) {
				float k = i * 12F / n;
				float wave = (float) Math.sin(st.ageInTicks * 0.2F - k * 0.55F);
				float waveZ = (float) Math.sin(st.ageInTicks * 0.15F + k * 0.45F);
				float ax = (baseX / 12F * (1F + k * 0.06F) + wave * (0.5F + 2.4F * speed) * (0.6F + k * 0.08F)) * 12F / n;
				float az = (baseZ / 12F + waveZ * (0.25F + 1.2F * speed)) * 12F / n;
				mat.rotateZYX((float) Math.toRadians(az), 0F, (float) Math.toRadians(ax));
			}
			p[i][0] = mat.transformPosition(new org.joml.Vector3f(-5F, 0F, 0F));
			p[i][1] = mat.transformPosition(new org.joml.Vector3f(5F, 0F, 0F));
			p[i][2] = mat.transformPosition(new org.joml.Vector3f(-5F, 0F, 1F));
			p[i][3] = mat.transformPosition(new org.joml.Vector3f(5F, 0F, 1F));
			mat.translate(0F, seg, 0F);
		}
		ps.pushPose();
		getParentModel().body.translateAndRotate(ps);
		ps.translate(0F, 0F, (st.chestEquipment.isEmpty() ? 2.5F : 3.15F) / 16F);
		run(nc, ps, RenderType.entityCutout(tex), (pose, vc) -> {
			for (int i = 0; i < n; i++) {
				org.joml.Vector3f[] a = p[i], b = p[i + 1];
				float v0 = 1F + i * seg, v1 = v0 + seg;
				face(vc, pose, light, a[3], a[2], b[2], b[3], 1, 11, v0 + vo, v1 + vo, vs, 0, 0, 1);
				face(vc, pose, light, a[0], a[1], b[1], b[0], 12, 22, v0 + vo, v1 + vo, vs, 0, 0, -1);
				face(vc, pose, light, a[2], a[0], b[0], b[2], 11, 12, v0 + vo, v1 + vo, vs, -1, 0, 0);
				face(vc, pose, light, a[1], a[3], b[3], b[1], 0, 1, v0 + vo, v1 + vo, vs, 1, 0, 0);
			}
			org.joml.Vector3f[] t = p[0], u = p[n];
			face(vc, pose, light, t[1], t[0], t[2], t[3], 1, 11, vo, 1 + vo, vs, 0, -1, 0);
			face(vc, pose, light, u[3], u[2], u[0], u[1], 11, 21, vo, 1 + vo, vs, 0, 1, 0);
		});
		ps.popPose();
	}

	private static java.util.Map<String, int[]> anims;

	static int[] anim(String cape) {
		if (anims == null) {
			java.util.Map<String, int[]> m = new java.util.HashMap<>();
			try (var in = CosmeticLayer.class.getResourceAsStream("/assets/aurora_boost/cape_anim.json")) {
				if (in != null) {
					var o = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
					for (String k : o.keySet()) m.put(k, new int[] {Math.max(1, o.getAsJsonArray(k).get(0).getAsInt()), Math.max(1, o.getAsJsonArray(k).get(1).getAsInt())});
				}
			} catch (Exception e) {
				AuroraBoost.LOGGER.warn("cape_anim.json nicht lesbar: {}", e.toString());
			}
			anims = m;
		}
		return anims.get(cape);
	}

	private static void face(com.mojang.blaze3d.vertex.VertexConsumer vc, PoseStack.Pose pose, int light, org.joml.Vector3f a, org.joml.Vector3f b, org.joml.Vector3f c, org.joml.Vector3f d, float u0, float u1, float v0, float v1, float vs, float nx, float ny, float nz) {
		org.joml.Vector3f[] q = {a, b, c, d};
		for (int k = 0; k < 4; k++) {
			vc.addVertex(pose, q[k].x / 16F, q[k].y / 16F, q[k].z / 16F).setColor(255, 255, 255, 255)
				.setUv((k == 0 || k == 3 ? u0 : u1) / 64F, (k < 2 ? v0 : v1) / vs).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
		}
	}
}
