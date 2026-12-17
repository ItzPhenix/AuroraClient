package net.aurora.boost.compat.mixin;

import net.aurora.boost.feature.LocalWorld;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
abstract class LocalTimeMixin {
	@Inject(method = "getDayTime", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$time(CallbackInfoReturnable<Long> cir) {
		if ((Object) this instanceof ClientLevel && LocalWorld.timeOn()) cir.setReturnValue(LocalWorld.time());
	}
}
