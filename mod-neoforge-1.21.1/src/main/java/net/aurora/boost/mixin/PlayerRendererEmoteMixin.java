package net.aurora.boost.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.aurora.boost.feature.Emotes;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
abstract class PlayerRendererEmoteMixin {
	@Inject(method = "scale(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;F)V", at = @At("TAIL"), require = 0)
	private void aurora$emoteBody(AbstractClientPlayer player, PoseStack ps, float partial, CallbackInfo ci) {
		Emotes.body(ps, player);
	}
}
