package net.aurora.boost.mixin;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.Cosmetics;
import net.aurora.boost.social.Social;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class StatusTextMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"), require = 0)
	private void aurora$status(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
		if (!(entity instanceof Player p) || state.nameTag == null || state.scoreText != null || !AuroraConfig.get().showAuroraBadge) return;
		String name = p.getGameProfile().name();
		if (!Social.isAurora(name)) return;
		String status = Cosmetics.of(name, Social.selfName()).extra().status();
		if (!status.isEmpty()) state.scoreText = Component.literal(status).withStyle(s -> s.withColor(0xC4B5FD));
	}
}
