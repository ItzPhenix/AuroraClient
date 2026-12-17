package net.aurora.boost.mixin;

import net.aurora.boost.social.Social;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.renderer.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
abstract class NameBadgeMixin {
	@Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true, require = 1)
	private void aurora$badge(Entity entity, CallbackInfoReturnable<Component> cir) {
		if (entity instanceof Player p) cir.setReturnValue(Social.decorate(cir.getReturnValue(), p.getGameProfile().name()));
	}
}
