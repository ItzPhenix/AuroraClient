package net.aurora.boost.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.aurora.boost.feature.CosmeticLayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WingsLayer.class)
abstract class WingsLayerMixin {
	@Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V", at = @At("HEAD"), cancellable = true, require = 1)
	private void aurora$replace(PoseStack ps, SubmitNodeCollector nc, int light, HumanoidRenderState state, float yRot, float xRot, CallbackInfo ci) {
		if (state instanceof AvatarRenderState a && CosmeticLayer.replacesElytra(a)) ci.cancel();
	}
}
