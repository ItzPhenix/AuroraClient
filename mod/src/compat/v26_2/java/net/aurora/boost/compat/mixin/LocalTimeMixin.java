package net.aurora.boost.compat.mixin;

import net.aurora.boost.feature.LocalWorld;
import net.minecraft.client.ClientClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientClockManager.class)
abstract class LocalTimeMixin {
	@Inject(method = "getTotalTicks", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$time(CallbackInfoReturnable<Long> cir) {
		if (LocalWorld.timeOn()) cir.setReturnValue(LocalWorld.time());
	}
}
