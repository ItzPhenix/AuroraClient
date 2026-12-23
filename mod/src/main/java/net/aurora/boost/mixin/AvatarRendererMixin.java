package net.aurora.boost.mixin;

import net.aurora.boost.feature.CosmeticLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	@Inject(method = "<init>", at = @At("TAIL"), require = 1)
	@SuppressWarnings({"unchecked", "rawtypes"})
	private void aurora$layer(CallbackInfo ci) {
		((LivingEntityRendererInvoker) this).aurora$addLayer(new CosmeticLayer((net.minecraft.client.renderer.entity.RenderLayerParent) this));
	}

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("RETURN"), require = 0)
	private void aurora$hideCape(net.minecraft.world.entity.Avatar avatar, net.minecraft.client.renderer.entity.state.AvatarRenderState state, float partial, CallbackInfo ci) {
		if (!(avatar instanceof net.minecraft.client.player.AbstractClientPlayer p)) return;
		var mc = net.minecraft.client.Minecraft.getInstance();
		String me = mc.getUser() == null ? "" : mc.getUser().getName();
		String name = p.getGameProfile().name();
		if (!name.equalsIgnoreCase(me) && !net.aurora.boost.social.Social.isAurora(name)) return;
		if (!net.aurora.boost.feature.Cosmetics.of(name, me).cape().isEmpty()) state.showCape = false;
	}

	@Inject(method = "scale(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V", at = @At("TAIL"), require = 0)
	private void aurora$emoteBody(net.minecraft.client.renderer.entity.state.AvatarRenderState state, com.mojang.blaze3d.vertex.PoseStack ps, CallbackInfo ci) {
		net.aurora.boost.feature.Emotes.body(ps, state.id);
	}
}
