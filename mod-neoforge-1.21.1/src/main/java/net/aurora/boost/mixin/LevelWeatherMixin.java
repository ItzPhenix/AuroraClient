package net.aurora.boost.mixin;

import net.aurora.boost.feature.LocalWorld;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LevelWeatherMixin {
	@Inject(method = "getRainLevel", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$rain(float a, CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof ClientLevel) cir.setReturnValue(LocalWorld.rain(cir.getReturnValueF()));
	}

	@Inject(method = "getThunderLevel", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$thunder(float a, CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof ClientLevel) cir.setReturnValue(LocalWorld.thunder(cir.getReturnValueF()));
	}
}
