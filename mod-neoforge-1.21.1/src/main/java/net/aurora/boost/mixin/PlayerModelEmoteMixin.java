package net.aurora.boost.mixin;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerModelEmoteMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
	private void aurora$emote(LivingEntity entity, float a, float b, float c, float d, float e, CallbackInfo ci) {
		net.aurora.boost.feature.Emotes.apply((PlayerModel<?>) (Object) this, entity);
	}
}
