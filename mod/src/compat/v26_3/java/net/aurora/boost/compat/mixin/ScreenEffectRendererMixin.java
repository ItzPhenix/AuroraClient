package net.aurora.boost.compat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
abstract class ScreenEffectRendererMixin {
	@Shadow
	private static void buildFireQuad(TextureAtlasSprite sprite, VertexConsumer builder, Matrix4f pose) {
		throw new AssertionError();
	}

	@Inject(method = "submitWater", at = @At("HEAD"), cancellable = true, require = 0)
	private static void aurora$water(PlayerRenderState.WaterOverlay overlay, PoseStack poseStack, SubmitNodeCollector collector, CallbackInfo ci) {
		if (AuroraConfig.get().hideWaterOverlay) ci.cancel();
	}

	@Inject(method = "submitFire", at = @At("HEAD"), cancellable = true, require = 0)
	private static void aurora$fire(PoseStack poseStack, SubmitNodeCollector collector, TextureAtlasSprite sprite, CallbackInfo ci) {
		int lower = AuroraConfig.get().fireOverlayLower;
		if (lower <= 0) return;
		ci.cancel();
		if (lower >= 100) return;
		float dy = -0.3F - 0.4F * lower / 100F;
		collector.submitCustomGeometry(poseStack, RenderTypes.fireScreenEffect(sprite.atlasLocation()), (basePose, builder) -> {
			Matrix4f pose = new Matrix4f();
			pose.set(basePose.pose());
			pose.translate(0.24F, dy, 0.0F);
			pose.rotateY((float) (-Math.PI / 18));
			buildFireQuad(sprite, builder, pose);
			pose.set(basePose.pose());
			pose.translate(-0.24F, dy, 0.0F);
			pose.rotateY((float) (Math.PI / 18));
			buildFireQuad(sprite, builder, pose);
		});
	}
}
