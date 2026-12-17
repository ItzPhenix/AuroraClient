package net.aurora.boost.mixin;

import net.aurora.boost.feature.Freecam;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
abstract class CameraMixin {
	@ModifyVariable(method = "setPosition(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"), argsOnly = true, require = 0)
	private Vec3 aurora$freecamPos(Vec3 v) {
		return Freecam.isActive() ? Freecam.position(net.minecraft.client.Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true)) : v;
	}

	@ModifyVariable(method = "setRotation(FFF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
	private float aurora$freecamYaw(float v) {
		return Freecam.isActive() ? Freecam.yaw() : v;
	}

	@ModifyVariable(method = "setRotation(FFF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
	private float aurora$freecamPitch(float v) {
		return Freecam.isActive() ? Freecam.pitch() : v;
	}

	@Inject(method = "isDetached", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$freecamDetached(CallbackInfoReturnable<Boolean> cir) {
		if (Freecam.isActive()) cir.setReturnValue(true);
	}
}
