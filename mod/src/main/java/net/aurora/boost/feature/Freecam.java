package net.aurora.boost.feature;

import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class Freecam {
	private static boolean active;
	private static Vec3 pos = Vec3.ZERO;
	private static Vec3 prev = Vec3.ZERO;
	private static Vec3 vel = Vec3.ZERO;
	private static float yaw;
	private static float pitch;

	private Freecam() {
	}

	public static boolean isActive() {
		return active;
	}

	public static void toggle(Minecraft mc) {
		if (active) {
			active = false;
			return;
		}
		if (mc.player == null) return;
		pos = prev = mc.player.getEyePosition();
		vel = Vec3.ZERO;
		yaw = mc.player.getYRot();
		pitch = mc.player.getXRot();
		active = true;
	}

	public static void tick(Minecraft mc) {
		if (!active) return;
		if (mc.player == null || mc.level == null) {
			active = false;
			return;
		}
		prev = pos;
		if (net.aurora.boost.compat.Compat.screen(mc) != null) {
			vel = vel.scale(0.6);
		} else {
			var o = mc.options;
			double fwd = (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0);
			double side = (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0);
			double up = (o.keyJump.isDown() ? 1 : 0) - (o.keyShift.isDown() ? 1 : 0);
			double yr = Math.toRadians(yaw);
			double pr = Math.toRadians(pitch);
			Vec3 look = new Vec3(-Math.sin(yr) * Math.cos(pr), -Math.sin(pr), Math.cos(yr) * Math.cos(pr));
			Vec3 left = new Vec3(Math.cos(yr), 0, Math.sin(yr));
			Vec3 want = look.scale(fwd).add(left.scale(side)).add(0, up, 0);
			double speed = AuroraConfig.get().freecamSpeed * 0.25 * (o.keySprint.isDown() ? 2.5 : 1.0);
			if (want.lengthSqr() > 1.0E-6) want = want.normalize().scale(speed);
			vel = vel.scale(0.55).add(want.scale(0.45));
		}
		pos = pos.add(vel);
	}

	public static void turn(double dx, double dy) {
		yaw += (float) (dx * 0.15);
		pitch = Math.max(-90F, Math.min(90F, pitch + (float) (dy * 0.15)));
	}

	public static Vec3 position(float partial) {
		return prev.add(pos.subtract(prev).scale(partial));
	}

	public static float yaw() {
		return yaw;
	}

	public static float pitch() {
		return pitch;
	}
}
