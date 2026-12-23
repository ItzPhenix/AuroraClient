package net.aurora.boost.compat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.aurora.boost.feature.HandView;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class HandViewMixin {
	@Inject(method = "applyItemArmTransform", at = @At("TAIL"), require = 0)
	private void aurora$handView(PoseStack ps, HumanoidArm arm, float equip, CallbackInfo ci) {
		HandView.apply(ps, arm);
	}
}
