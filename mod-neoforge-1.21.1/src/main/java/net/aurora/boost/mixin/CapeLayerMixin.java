package net.aurora.boost.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CapeLayer.class)
abstract class CapeLayerMixin {
	@Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$hide(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p, float a, float b, float c, float d, float e, float f, CallbackInfo ci) {
		var mc = net.minecraft.client.Minecraft.getInstance();
		String me = mc.getUser() == null ? "" : mc.getUser().getName();
		String name = p.getGameProfile().getName();
		if (!name.equalsIgnoreCase(me) && !net.aurora.boost.social.Social.isAurora(name)) return;
		if (!net.aurora.boost.feature.Cosmetics.of(name, me).cape().isEmpty()) ci.cancel();
	}
}
