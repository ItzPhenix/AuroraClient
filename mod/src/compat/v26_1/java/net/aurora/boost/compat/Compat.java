package net.aurora.boost.compat;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.nio.file.Path;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;

public final class Compat {
	private Compat() {
	}

	public static Screen screen(Minecraft mc) {
		return mc.screen;
	}

	public static void setScreen(Minecraft mc, Screen s) {
		mc.setScreen(s);
	}

	public static RenderTarget mainTarget(Minecraft mc) {
		return mc.getMainRenderTarget();
	}

	public static Camera camera(Minecraft mc) {
		return mc.gameRenderer.getMainCamera();
	}

	public static ChatComponent chat(Minecraft mc) {
		return mc.gui.getChat();
	}

	public static Identifier mobEffectSprite(Holder<MobEffect> effect) {
		return net.minecraft.client.gui.Gui.getMobEffectSprite(effect);
	}

	public static void openPath(Path p) {
		net.minecraft.util.Util.getPlatform().openPath(p);
	}

	private static int range(OptionInstance<Integer> opt, String method, int fallback) {
		try {
			Object values = opt.values();
			var m = Class.forName("net.minecraft.client.OptionInstance$IntRangeBase").getMethod(method);
			m.setAccessible(true);
			return (int) m.invoke(values);
		} catch (ReflectiveOperationException | RuntimeException e) {
			return fallback;
		}
	}

	public static net.minecraft.client.renderer.rendertype.RenderType[] cutout(Identifier tex, boolean foil) {
		return foil ? new net.minecraft.client.renderer.rendertype.RenderType[] {net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(tex), net.minecraft.client.renderer.rendertype.RenderTypes.entityGlint()} : new net.minecraft.client.renderer.rendertype.RenderType[] {net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(tex)};
	}

	public static int intMax(OptionInstance<Integer> opt, int fallback) {
		return range(opt, "maxInclusive", fallback);
	}

	public static int intMin(OptionInstance<Integer> opt, int fallback) {
		return range(opt, "minInclusive", fallback);
	}

	public static boolean publish(IntegratedServer srv, int port) {
		return srv.publishServer(srv.getDefaultGameType(), false, port);
	}

	public static void unpublish(IntegratedServer srv) {
	}

	private static final java.util.Map<Identifier, net.minecraft.client.renderer.rendertype.RenderType> NO_DEPTH = new java.util.HashMap<>();
	private static com.mojang.blaze3d.pipeline.RenderPipeline noDepthPipeline;

	public static net.minecraft.client.renderer.rendertype.RenderType translucentNoDepth(Identifier tex) {
		return NO_DEPTH.computeIfAbsent(tex, t -> {
			if (noDepthPipeline == null) {
				com.mojang.blaze3d.pipeline.RenderPipeline vanilla = net.minecraft.client.renderer.RenderPipelines.ENTITY_TRANSLUCENT;
				noDepthPipeline = com.mojang.blaze3d.pipeline.RenderPipeline.builder(net.minecraft.client.renderer.RenderPipelines.ENTITY_SNIPPET)
					.withLocation("aurora_boost/pipeline/entity_translucent_nodepth")
					.withShaderDefine("ALPHA_CUTOUT", 0.1F)
					.withShaderDefine("PER_FACE_LIGHTING")
					.withSampler("Sampler1")
					.withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(com.mojang.blaze3d.pipeline.BlendFunction.TRANSLUCENT))
					.withCull(false)
					.withDepthStencilState(new com.mojang.blaze3d.pipeline.DepthStencilState(vanilla.getDepthStencilState().depthTest(), false))
					.build();
			}
			var setup = net.minecraft.client.renderer.rendertype.RenderSetup.builder(noDepthPipeline)
				.withTexture("Sampler0", t)
				.useLightmap()
				.useOverlay()
				.sortOnUpload()
				.createRenderSetup();
			return net.minecraft.client.renderer.rendertype.RenderType.create("aurora_translucent_nodepth", setup);
		});
	}

	public static void face(net.minecraft.client.gui.GuiGraphicsExtractor g, java.util.UUID id, int x, int y, int size) {
		var mc = net.minecraft.client.Minecraft.getInstance();
		var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(id);
		var skin = info != null ? info.getSkin() : net.minecraft.client.resources.DefaultPlayerSkin.get(id);
		net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(g, skin, x, y, size);
	}
}
