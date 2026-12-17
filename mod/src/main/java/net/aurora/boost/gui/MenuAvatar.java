package net.aurora.boost.gui;

import java.util.function.Supplier;
import net.aurora.boost.feature.CosmeticLayer;
import net.aurora.boost.skin.LocalSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class MenuAvatar {
	private static final EntityType<?> PLAYER = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("player"));
	private final AvatarRenderState st = new AvatarRenderState();
	private final Supplier<PlayerSkin> skin;
	private final long born = System.nanoTime();
	private float look;
	private float tilt;
	private long last;
	private boolean failed;

	public MenuAvatar() {
		Minecraft mc = Minecraft.getInstance();
		Supplier<PlayerSkin> base = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
		String name = mc.getUser().getName();
		skin = () -> LocalSkin.apply(base.get(), name);
	}

	public void draw(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, float figureH, int mouseX, int mouseY) {
		if (failed || x1 - x0 < 8 || y1 - y0 < 8) return;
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
		st.skin = skin.get();
		st.id = CosmeticLayer.MENU_ID;
		st.entityType = PLAYER;
		st.ageInTicks = age;
		st.boundingBoxWidth = 0.6F;
		st.boundingBoxHeight = 1.8F;
		st.eyeHeight = 1.62F;
		st.scale = 1F;
		st.ageScale = 1F;
		st.pose = Pose.STANDING;
		st.lightCoords = 0xF000F0;
		st.outlineColor = 0;
		st.shadowPieces.clear();
		st.nameTag = null;
		st.isInvisible = false;
		st.showHat = true;
		st.showJacket = true;
		st.showLeftPants = true;
		st.showRightPants = true;
		st.showLeftSleeve = true;
		st.showRightSleeve = true;
		st.showCape = false;
		st.walkAnimationPos = 0F;
		st.walkAnimationSpeed = 0F;
		float sway = (float) Math.sin(age * 0.035F) * 4F;
		st.bodyRot = 180F + 18F + look * 16F + sway;
		st.yRot = look * 24F;
		st.xRot = -tilt * 16F;
		st.capeFlap = 0.08F + (float) Math.sin(age * 0.07F) * 0.05F;
		st.capeLean = 0F;
		st.capeLean2 = 0F;
		float scale = figureH / 1.8F;
		Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI);
		Quaternionf cam = new Quaternionf().rotateX((11F + tilt * 6F) * ((float) Math.PI / 180F));
		rot.mul(cam);
		Vector3f t = new Vector3f(0F, 0.9F, 0F);
		try {
			g.entity(st, scale, t, rot, cam, x0, y0, x1, y1);
		} catch (RuntimeException e) {
			failed = true;
		}
	}
}
