package net.aurora.boost.mixin;

import net.aurora.boost.feature.CpsCounter;
import net.aurora.boost.feature.Zoom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$zoomScroll(long handle, double xoffset, double yoffset, CallbackInfo ci) {
		if (handle == minecraft.getWindow().handle() && Zoom.onScroll(yoffset)) ci.cancel();
	}

	@Inject(method = "onButton", at = @At("HEAD"), require = 0)
	private void aurora$cps(long handle, MouseButtonInfo info, int action, CallbackInfo ci) {
		if (action == 1 && handle == minecraft.getWindow().handle() && net.aurora.boost.compat.Compat.screen(minecraft) == null) CpsCounter.click(info.button());
	}

	@Shadow
	private double accumulatedDX;
	@Shadow
	private double accumulatedDY;

	@Inject(method = "turnPlayer", at = @At("HEAD"), require = 0)
	private void aurora$freecamLook(double d, CallbackInfo ci) {
		if (!net.aurora.boost.feature.Freecam.isActive()) return;
		double ss = minecraft.options.sensitivity().get() * 0.6F + 0.2F;
		double sens = ss * ss * ss * 8.0;
		net.aurora.boost.feature.Freecam.turn(accumulatedDX * sens, accumulatedDY * sens);
	}

	@ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 0, require = 0)
	private double aurora$zoomSensX(double x) {
		return net.aurora.boost.feature.Freecam.isActive() ? 0 : x * Zoom.sensitivityScale();
	}

	@ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 1, require = 0)
	private double aurora$zoomSensY(double y) {
		return net.aurora.boost.feature.Freecam.isActive() ? 0 : y * Zoom.sensitivityScale();
	}
}
