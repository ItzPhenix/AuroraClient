package net.aurora.boost.compat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.aurora.boost.feature.RenderLimits;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityRenderDispatcher.class)
abstract class BlockEntityLimitMixin {
	@Inject(method = "render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$limit(BlockEntity blockEntity, float partialTicks, PoseStack ps, MultiBufferSource buf, CallbackInfo ci) {
		if (RenderLimits.skipBlockEntity(blockEntity)) ci.cancel();
	}
}
