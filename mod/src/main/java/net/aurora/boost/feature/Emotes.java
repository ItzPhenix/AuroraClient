package net.aurora.boost.feature;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.aurora.boost.AuroraBoost;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.joml.Matrix4f;

public final class Emotes {
	private Emotes() {
	}

	private record Key(float t, float x, float y, float z) {
	}

	private record Def(float len, boolean loop, Map<String, Key[]> parts, Key[] root, Key[] move, float pivot, boolean linear) {
	}

	private record Frame(Def def, float t, float w) {
	}

	private static final class Play {
		final String id;
		final long start = System.currentTimeMillis();
		long stop = -1;

		Play(String id) {
			this.id = id;
		}
	}

	private static Map<String, Def> defs;
	private static final Map<String, Play> playing = new ConcurrentHashMap<>();
	private static CameraType before;
	private static double lx, lz;
	private static int grace;

	private static synchronized Map<String, Def> defs() {
		if (defs != null) return defs;
		Map<String, Def> m = new LinkedHashMap<>();
		try (var in = Emotes.class.getResourceAsStream("/assets/aurora_boost/emotes.json")) {
			if (in != null) {
				JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				for (String id : root.keySet()) {
					JsonObject o = root.getAsJsonObject(id);
					Map<String, Key[]> parts = new LinkedHashMap<>();
					JsonObject p = o.getAsJsonObject("parts");
					for (String part : p.keySet()) parts.put(part, keys(p.getAsJsonArray(part)));
					m.put(id, new Def(o.get("len").getAsFloat(), o.has("loop") && o.get("loop").getAsBoolean(), parts, o.has("root") ? keys(o.getAsJsonArray("root")) : null, o.has("move") ? keys(o.getAsJsonArray("move")) : null,
						o.has("pivot") ? o.get("pivot").getAsFloat() : 12F, o.has("lin") && o.get("lin").getAsBoolean()));
				}
			}
		} catch (Exception e) {
			AuroraBoost.LOGGER.warn("emotes.json nicht lesbar: {}", e.toString());
		}
		return defs = m;
	}

	private static Key[] keys(JsonArray a) {
		Key[] k = new Key[a.size()];
		for (int i = 0; i < k.length; i++) {
			JsonArray e = a.get(i).getAsJsonArray();
			k[i] = new Key(e.get(0).getAsFloat(), e.get(1).getAsFloat(), e.get(2).getAsFloat(), e.get(3).getAsFloat());
		}
		return k;
	}

	public static List<String> ids() {
		return new ArrayList<>(defs().keySet());
	}

	public static boolean exists(String id) {
		return id != null && defs().containsKey(id);
	}

	public static void start(String name, String id) {
		if (name == null || !exists(id)) return;
		playing.put(name.toLowerCase(Locale.ROOT), new Play(id));
	}

	public static void stop(String name) {
		Play p = name == null ? null : playing.get(name.toLowerCase(Locale.ROOT));
		if (p != null && p.stop < 0) p.stop = System.currentTimeMillis();
	}

	private static String self(Minecraft mc) {
		return mc.getUser() == null ? "" : mc.getUser().getName();
	}

	public static boolean playingSelf(Minecraft mc) {
		Play p = playing.get(self(mc).toLowerCase(Locale.ROOT));
		return p != null && p.stop < 0;
	}

	public static void play(Minecraft mc, String id) {
		if (mc.player == null || !exists(id) || !Cosmetics.allowed("emote", id)) return;
		start(self(mc), id);
		net.aurora.boost.social.Social.sendEmote(id);
		if (mc.options.getCameraType() == CameraType.FIRST_PERSON) {
			before = CameraType.FIRST_PERSON;
			mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		}
		lx = mc.player.getX();
		lz = mc.player.getZ();
		grace = 6;
	}

	public static void tick(Minecraft mc) {
		long now = System.currentTimeMillis();
		String me = self(mc).toLowerCase(Locale.ROOT);
		Play mine = playing.get(me);
		if (mine != null && mc.player != null && mine.stop < 0) {
			double d = Math.hypot(mc.player.getX() - lx, mc.player.getZ() - lz);
			if (grace > 0) grace--;
			else if (d > 0.05 || mc.player.getDeltaMovement().y > 0.2 || mc.options.keyAttack.isDown()) {
				mine.stop = now;
				net.aurora.boost.social.Social.sendEmote("");
			}
			lx = mc.player.getX();
			lz = mc.player.getZ();
		}
		playing.entrySet().removeIf(e -> done(e.getValue(), now));
		if (before != null && !playing.containsKey(me)) {
			if (mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) mc.options.setCameraType(before);
			before = null;
		}
	}

	private static boolean done(Play p, long now) {
		Def d = defs().get(p.id);
		if (d == null) return true;
		if (p.stop >= 0) return now - p.stop > 300;
		return !d.loop && (now - p.start) / 1000F >= d.len;
	}

	private static float value(Key[] k, float t, int axis, boolean linear) {
		if (t <= k[0].t) return pick(k[0], axis);
		for (int i = 0; i + 1 < k.length; i++) {
			if (t < k[i + 1].t) {
				float u = (t - k[i].t) / Math.max(1e-4F, k[i + 1].t - k[i].t);
				if (!linear) u = u * u * (3 - 2 * u);
				return pick(k[i], axis) + (pick(k[i + 1], axis) - pick(k[i], axis)) * u;
			}
		}
		return pick(k[k.length - 1], axis);
	}

	private static float pick(Key k, int axis) {
		return axis == 0 ? k.x : axis == 1 ? k.y : k.z;
	}

	public static void apply(PlayerModel m, AvatarRenderState st) {
		if (playing.isEmpty()) return;
		Frame f = frame(st.id);
		if (f == null) return;
		for (Map.Entry<String, Key[]> e : f.def.parts.entrySet()) {
			ModelPart part = switch (e.getKey()) {
				case "head" -> m.head;
				case "body" -> m.body;
				case "rightArm" -> m.rightArm;
				case "leftArm" -> m.leftArm;
				case "rightLeg" -> m.rightLeg;
				case "leftLeg" -> m.leftLeg;
				default -> null;
			};
			if (part == null) continue;
			Key[] k = e.getValue();
			part.xRot += ((float) Math.toRadians(value(k, f.t, 0, false)) - part.xRot) * f.w;
			part.yRot += ((float) Math.toRadians(value(k, f.t, 1, false)) - part.yRot) * f.w;
			part.zRot += ((float) Math.toRadians(value(k, f.t, 2, false)) - part.zRot) * f.w;
		}
	}

	private static Frame frame(int entityId) {
		Minecraft mc = Minecraft.getInstance();
		return mc.level != null && mc.level.getEntity(entityId) instanceof AbstractClientPlayer pl ? frame(pl.getGameProfile().name()) : null;
	}

	private static Frame frame(String name) {
		Play p = playing.get(name.toLowerCase(Locale.ROOT));
		Def d = p == null ? null : defs().get(p.id);
		if (d == null) return null;
		long now = System.currentTimeMillis();
		float t = (now - p.start) / 1000F;
		float w = Math.min(1F, t / 0.15F);
		if (!d.loop) w = Math.min(w, (d.len - t) / 0.25F);
		if (p.stop >= 0) w = Math.min(w, 1F - (now - p.stop) / 300F);
		if (w <= 0F) return null;
		return new Frame(d, d.loop ? t % d.len : Math.min(t, d.len), Math.min(1F, w));
	}

	private static float turn(Frame f, int axis) {
		if (f.def.root == null) return 0F;
		float v = value(f.def.root, f.t, axis, f.def.linear);
		if (f.w < 1F) v = (v - 360F * Math.round(v / 360F)) * f.w;
		return (float) Math.toRadians(v);
	}

	private static float shift(Frame f, int axis) {
		return f.def.move == null ? 0F : value(f.def.move, f.t, axis, false) * f.w / 16F;
	}

	public static Matrix4f root(int entityId) {
		if (playing.isEmpty()) return null;
		Frame f = frame(entityId);
		if (f == null || f.def.root == null && f.def.move == null) return null;
		float pivot = (24F - f.def.pivot) / 16F;
		return new Matrix4f().translate(shift(f, 0), shift(f, 1) + pivot, shift(f, 2)).rotateZYX(turn(f, 2), turn(f, 1), turn(f, 0)).translate(0F, -pivot, 0F);
	}

	public static void body(PoseStack ps, int entityId) {
		Matrix4f m = root(entityId);
		if (m == null) return;
		ps.translate(0F, -1.501F, 0F);
		ps.mulPose(m);
		ps.translate(0F, 1.501F, 0F);
	}
}
