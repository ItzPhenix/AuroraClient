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

	public static void setOverlay(Minecraft mc, net.minecraft.client.gui.screens.Overlay o) {
		mc.setOverlay(o);
	}

	public static net.minecraft.client.gui.screens.Overlay overlay(Minecraft mc) {
		return mc.getOverlay();
	}

	public static Screen optionsScreen(Minecraft mc, Screen parent) {
		return new net.minecraft.client.gui.screens.options.OptionsScreen(parent, mc.options, mc.level != null);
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

	public static int refreshRate(net.minecraft.client.Minecraft mc) {
		var monitor = mc.getWindow().findBestMonitor();
		return monitor == null || monitor.getCurrentMode() == null ? 0 : Math.round(monitor.getCurrentMode().getRefreshRate());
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

	public static final com.mojang.blaze3d.pipeline.RenderPipeline GUI_TEXTURED = net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED;

	public interface Extract {
		void run(Screen s, net.minecraft.client.gui.GuiGraphicsExtractor g, int mouseX, int mouseY, float a);
	}

	public interface HudWrap {
		void run(net.minecraft.client.gui.GuiGraphicsExtractor g, Runnable vanilla);
	}

	public static void afterExtract(Screen screen, Extract e) {
		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterExtract(screen).register((s, g, mx, my, d) -> e.run(s, g, mx, my, d));
	}

	public static void hud(Identifier id, java.util.function.BiConsumer<net.minecraft.client.gui.GuiGraphicsExtractor, net.minecraft.client.DeltaTracker> fn) {
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(id, fn::accept);
	}

	public static void wrapHud(Identifier id, HudWrap w) {
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.replaceElement(id, old -> (g, t) -> w.run(g, () -> old.extractRenderState(g, t)));
	}

	public static void render(net.minecraft.client.gui.components.Renderable r, net.minecraft.client.gui.GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		r.extractRenderState(g, mouseX, mouseY, a);
	}

	public static boolean visible(net.minecraft.client.gui.components.AbstractWidget w) {
		return w.visible;
	}

	public static void setVisible(net.minecraft.client.gui.components.AbstractWidget w, boolean v) {
		w.visible = v;
	}

	public static net.minecraft.client.input.KeyEvent enterKey() {
		return new net.minecraft.client.input.KeyEvent(257, 0, 0);
	}

	public static void uiSound(net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound, float pitch, float volume) {
		Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(sound.value(), pitch, volume));
	}

	public static double mouseX(Minecraft mc) {
		return mc.mouseHandler.xpos();
	}

	public static double mouseY(Minecraft mc) {
		return mc.mouseHandler.ypos();
	}

	public static void chunkGrid(net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, net.minecraft.server.level.progress.ChunkLoadStatusView status) {
		net.minecraft.client.gui.screens.LevelLoadingScreen.extractChunksForRendering(g, x, y, 2, 0, status);
	}

	public static void visitStyled(net.minecraft.network.chat.FormattedText t, java.util.function.BiConsumer<net.minecraft.network.chat.Style, String> c) {
		t.visit((style, text) -> {
			c.accept(style, text);
			return java.util.Optional.empty();
		}, net.minecraft.network.chat.Style.EMPTY);
	}

	public static net.minecraft.world.inventory.Slot hoveredSlot(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> s) {
		return ((net.aurora.boost.compat.mixin.ContainerScreenAccessor) s).aurora$hoveredSlot();
	}

	public static void rebindSession(Minecraft mc) {
		var acc = (net.aurora.boost.compat.mixin.MinecraftSessionAccessor) mc;
		net.minecraft.client.User user = mc.getUser();
		com.mojang.authlib.minecraft.UserApiService api;
		try {
			api = new com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService(acc.aurora$proxy()).createUserApiService(user.getAccessToken());
		} catch (Exception e) {
			api = com.mojang.authlib.minecraft.UserApiService.OFFLINE;
		}
		acc.aurora$setUserApiService(api);
		acc.aurora$setProfileKeyPairManager(net.minecraft.client.multiplayer.ProfileKeyPairManager.create(api, user, mc.gameDirectory.toPath()));
		acc.aurora$setReportingContext(net.minecraft.client.multiplayer.chat.report.ReportingContext.create(net.minecraft.client.multiplayer.chat.report.ReportEnvironment.local(), api));
		acc.aurora$setProfileFuture(java.util.concurrent.CompletableFuture.supplyAsync(() -> mc.services().sessionService().fetchProfile(user.getProfileId(), true), net.minecraft.util.Util.nonCriticalIoPool()));
	}

	public static void hideHud(Minecraft mc) {
	}

	public static boolean hudHidden(Minecraft mc) {
		return false;
	}

	public static void showHud(Minecraft mc) {
	}
}
