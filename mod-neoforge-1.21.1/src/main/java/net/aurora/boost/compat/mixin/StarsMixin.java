package net.aurora.boost.compat.mixin;

import net.aurora.boost.config.AuroraConfig;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
abstract class StarsMixin {
	@Inject(method = "getStarBrightness", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$stars(float partial, CallbackInfoReturnable<Float> cir) {
		if (AuroraConfig.get().hideStars && (Object) this instanceof net.minecraft.client.multiplayer.ClientLevel) cir.setReturnValue(0F);
	}
}
