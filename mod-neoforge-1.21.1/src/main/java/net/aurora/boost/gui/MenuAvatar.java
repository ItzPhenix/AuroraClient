package net.aurora.boost.gui;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.aurora.boost.feature.CosmeticLayer;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.skin.LocalSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.Pose;

public final class MenuAvatar {
	private final long born = System.nanoTime();
	private final CosmeticLayer.State st = new CosmeticLayer.State();
	private CosmeticLayer layer;
	private PlayerSkin.Model layerModel;
	private float look;
	private float tilt;
	private long last;
	private boolean failed;

	public MenuAvatar() {
	}

	@SuppressWarnings("unchecked")
	private LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer(PlayerSkin.Model m) {
		return (LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) Minecraft.getInstance().getEntityRenderDispatcher().getSkinMap().get(m);
	}

	public void draw(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, float figureH, int mouseX, int mouseY) {
		if (failed || x1 - x0 < 8 || y1 - y0 < 8) return;
		Minecraft mc = Minecraft.getInstance();
		long now = System.nanoTime();
		float dt = last == 0 ? 0F : Math.min(0.1F, (now - last) / 1e9F);
		last = now;
		float cx = (x0 + x1) / 2F, cy = (y0 + y1) / 2F;
		float tx = (float) Math.atan((cx - mouseX) / 80F);
		float ty = (float) Math.atan((cy - figureH * 0.35F - mouseY) / 80F);
		float k = 1F - (float) Math.exp(-dt * 6F);
		look += (tx - look) * k;
		tilt += (ty - tilt) * k;
		float age = (now - born) / 5e7F;
		PlayerSkin skin = LocalSkin.apply(mc.getSkinManager().getInsecureSkin(mc.getGameProfile()), mc.getUser().getName());
		var renderer = renderer(skin.model());
		if (renderer == null) {
			failed = true;
			return;
		}
		if (layer == null || layerModel != skin.model()) {
			layer = new CosmeticLayer(renderer);
			layerModel = skin.model();
		}
		PlayerModel<AbstractClientPlayer> model = renderer.getModel();
		st.id = CosmeticLayer.MENU_ID;
		st.ageInTicks = age;
		st.scale = 1F;
		st.pose = Pose.STANDING;
		st.capeFlap = 0.08F + (float) Math.sin(age * 0.07F) * 0.05F;
		float sway = (float) Math.sin(age * 0.035F) * 4F;
		float bodyRot = 180F + 18F + look * 16F + sway;
		float scale = figureH / 1.8F;
		GuiGraphics gg = g.raw();
		try {
			model.young = false;
			model.setAllVisible(true);
			for (var part : new net.minecraft.client.model.geom.ModelPart[] {model.head, model.hat, model.body, model.jacket, model.leftArm, model.rightArm, model.leftSleeve, model.rightSleeve, model.leftLeg, model.rightLeg, model.leftPants, model.rightPants}) part.resetPose();
			model.head.yRot = look * 24F * ((float) Math.PI / 180F);
			model.head.xRot = tilt * 16F * ((float) Math.PI / 180F);
			model.hat.copyFrom(model.head);
			model.rightArm.zRot = 0.05F + (float) Math.sin(age * 0.067F) * 0.03F;
			model.leftArm.zRot = -0.05F - (float) Math.sin(age * 0.067F) * 0.03F;
			model.leftSleeve.copyFrom(model.leftArm);
			model.rightSleeve.copyFrom(model.rightArm);
			gg.enableScissor(x0, y0, x1, y1);
			gg.pose().pushPose();
			gg.pose().translate(cx, cy, 50.0);
			gg.pose().scale(scale, scale, -scale);
			gg.pose().translate(0F, 0.9F, 0F);
			gg.pose().mulPose(Axis.ZP.rotationDegrees(180F));
			gg.pose().mulPose(Axis.XP.rotationDegrees(-(11F + tilt * 6F)));
			Lighting.setupForEntityInInventory();
			var ps = gg.pose();
			ps.pushPose();
			ps.mulPose(Axis.YP.rotationDegrees(180F - bodyRot));
			ps.scale(-1F, -1F, 1F);
			ps.scale(0.9375F, 0.9375F, 0.9375F);
			ps.translate(0F, -1.501F, 0F);
			var buf = gg.bufferSource();
			RenderSystem.runAsFancy(() -> {
				model.renderToBuffer(ps, buf.getBuffer(RenderType.entityTranslucent(skin.texture())), 15728880, OverlayTexture.NO_OVERLAY, -1);
				layer.render(ps, buf, 15728880, st, null);
			});
			ps.popPose();
			gg.flush();
			gg.pose().popPose();
			gg.disableScissor();
			Lighting.setupFor3DItems();
		} catch (RuntimeException e) {
			failed = true;
		}
	}
}
