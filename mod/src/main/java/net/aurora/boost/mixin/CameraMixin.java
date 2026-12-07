package net.aurora.boost.mixin;

import net.aurora.boost.feature.Freecam;
import net.aurora.boost.feature.Zoom;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
abstract class CameraMixin {
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$zoom(float partialTicks, CallbackInfoReturnable<Float> cir) {
		float factor = Zoom.factor();
		if (factor > 1.0001F) cir.setReturnValue(cir.getReturnValueF() / factor);
	}

	@ModifyVariable(method = "setPosition(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"), argsOnly = true, require = 0)
	private Vec3 aurora$freecamPos(Vec3 v) {
		return Freecam.isActive() ? Freecam.position(net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)) : v;
	}

	@ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
	private float aurora$freecamYaw(float v) {
		return Freecam.isActive() ? Freecam.yaw() : v;
	}

	@ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
	private float aurora$freecamPitch(float v) {
		return Freecam.isActive() ? Freecam.pitch() : v;
	}

	@Inject(method = "isDetached", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$freecamDetached(CallbackInfoReturnable<Boolean> cir) {
		if (Freecam.isActive()) cir.setReturnValue(true);
	}
}
