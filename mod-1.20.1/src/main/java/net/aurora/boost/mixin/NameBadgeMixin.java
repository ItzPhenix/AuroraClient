package net.aurora.boost.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.aurora.boost.social.Social;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.renderer.entity.EntityRenderer.class)
abstract class NameBadgeMixin {
	private static final ThreadLocal<Boolean> AURORA_BUSY = ThreadLocal.withInitial(() -> false);

	@Shadow
	protected abstract void renderNameTag(Entity entity, Component name, PoseStack pose, MultiBufferSource buf, int light);

	@Inject(method = "renderNameTag", at = @At("HEAD"), cancellable = true)
	private void aurora$badge(Entity entity, Component name, PoseStack pose, MultiBufferSource buf, int light, CallbackInfo ci) {
		if (AURORA_BUSY.get() || !(entity instanceof Player p)) return;
		Component d = Social.decorate(name, p.getGameProfile().getName());
		if (d == name) return;
		AURORA_BUSY.set(true);
		try {
			renderNameTag(entity, d, pose, buf, light);
		} finally {
			AURORA_BUSY.set(false);
		}
		ci.cancel();
	}
}
