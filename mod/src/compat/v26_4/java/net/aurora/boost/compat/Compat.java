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
		return mc.gui.screen();
	}

	public static void setOverlay(Minecraft mc, net.minecraft.client.gui.screens.Overlay o) {
		mc.gui.setOverlay(o);
	}

	public static net.minecraft.client.gui.screens.Overlay overlay(Minecraft mc) {
		return mc.gui.overlay();
	}

	public static Screen optionsScreen(Minecraft mc, Screen parent) {
		return new net.minecraft.client.gui.screens.options.OptionsScreen(parent, mc.options);
	}

	public static void setScreen(Minecraft mc, Screen s) {
		mc.gui.setScreen(s);
	}

	public static RenderTarget mainTarget(Minecraft mc) {
		return mc.gameRenderer.mainRenderTarget();
	}

	public static Camera camera(Minecraft mc) {
		return mc.gameRenderer.mainCamera();
	}

	public static ChatComponent chat(Minecraft mc) {
		return mc.gui.hud.getChat();
	}

	public static Identifier mobEffectSprite(Holder<MobEffect> effect) {
		return net.minecraft.client.gui.Hud.getMobEffectSprite(effect);
	}

	public static void openPath(Path p) {
		com.mojang.blaze3d.Blaze3D.openPath(p);
	}

	public static net.minecraft.client.renderer.rendertype.RenderType[] cutout(Identifier tex, boolean foil) {
		return new net.minecraft.client.renderer.rendertype.RenderType[] {foil ? net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCullGlint(tex) : net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(tex)};
	}

	public static int intMax(OptionInstance<Integer> opt, int fallback) {
		return opt.values() instanceof OptionInstance.IntRangeBase r ? r.maxInclusive() : fallback;
	}

	public static int refreshRate(net.minecraft.client.Minecraft mc) {
		var monitor = mc.getWindow().findBestMonitor();
		return monitor == null || monitor.currentMode() == null ? 0 : Math.round(monitor.currentMode().getRefreshRate());
	}

	public static int intMin(OptionInstance<Integer> opt, int fallback) {
		return opt.values() instanceof OptionInstance.IntRangeBase r ? r.minInclusive() : fallback;
	}

	public static boolean publish(IntegratedServer srv, int port) {
		return srv.publishServer(net.minecraft.server.MinecraftServer.MultiplayerScope.LAN, port);
	}

	public static void unpublish(IntegratedServer srv) {
		srv.unpublishServer();
	}

	private static final java.util.Map<Identifier, net.minecraft.client.renderer.rendertype.RenderType> NO_DEPTH = new java.util.HashMap<>();
	private static final net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant NO_DEPTH_VARIANT = new net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant(
		"aurora_translucent_nodepth",
		new com.mojang.renderpearl.api.pipeline.ColorTargetState(com.mojang.renderpearl.api.pipeline.BlendFunction.TRANSLUCENT),
		new com.mojang.renderpearl.api.pipeline.DepthStencilState(com.mojang.renderpearl.api.pipeline.CompareOp.GREATER_THAN_OR_EQUAL, false),
		net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant.Lighting.PER_FACE,
		true, true, true, false, false, false, false, false, false);

	public static net.minecraft.client.renderer.rendertype.RenderType translucentNoDepth(Identifier tex) {
		return NO_DEPTH.computeIfAbsent(tex, t -> {
			var setup = net.minecraft.client.renderer.rendertype.RenderSetup.builder(stage -> net.minecraft.client.renderer.pipeline.RenderPipelines.entity(new net.minecraft.client.renderer.pipeline.RenderPipelines.EntityParameters(NO_DEPTH_VARIANT, stage)))
				.withTexture("Sampler0", t)
				.useLightmap()
				.useOverlay()
				.sortOnUpload()
				.createRenderSetup();
			return net.minecraft.client.renderer.rendertype.RenderType.create("aurora_translucent_nodepth", setup);
		});
	}

	public static void face(net.minecraft.client.gui.GuiGraphicsExtractor g, java.util.UUID id, int x, int y, int size) {
		net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(g, net.minecraft.world.item.component.ResolvableProfile.createUnresolved(id), x, y, size);
	}

	public static final net.minecraft.client.gui.GuiPipeline GUI_TEXTURED = net.minecraft.client.gui.GuiPipeline.TEXTURED;

	public interface Extract {
		void run(Screen s, net.minecraft.client.gui.GuiGraphicsExtractor g, int mouseX, int mouseY, float a);
	}

	public interface HudWrap {
		void run(net.minecraft.client.gui.GuiGraphicsExtractor g, Runnable vanilla);
	}

	public static void afterExtract(Screen screen, Extract e) {
		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterExtract(screen).register((s, g) -> e.run(s, g, g.mouseX(), g.mouseY(), g.partialTicks()));
	}

	public static void hud(Identifier id, java.util.function.BiConsumer<net.minecraft.client.gui.GuiGraphicsExtractor, net.minecraft.client.DeltaTracker> fn) {
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(id, g -> fn.accept(g, g.deltaTracker()));
	}

	public static void wrapHud(Identifier id, HudWrap w) {
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.replaceElement(id, old -> g -> w.run(g, () -> old.extractRenderState(g)));
	}

	public static void render(net.minecraft.client.gui.components.Renderable r, net.minecraft.client.gui.GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		r.extractRenderState(g);
	}

	public static boolean visible(net.minecraft.client.gui.components.AbstractWidget w) {
		return w.isVisible();
	}

	public static void setVisible(net.minecraft.client.gui.components.AbstractWidget w, boolean v) {
		w.setVisible(v);
	}

	public static net.minecraft.client.input.KeyEvent enterKey() {
		return new net.minecraft.client.input.KeyEvent(257, 0, 0, false);
	}

	public static void uiSound(net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound, float pitch, float volume) {
		Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(sound, pitch, volume));
	}

	public static double mouseX(Minecraft mc) {
		return mc.mouseHandler.getScaledXPos(mc.getWindow());
	}

	public static double mouseY(Minecraft mc) {
		return mc.mouseHandler.getScaledYPos(mc.getWindow());
	}

	public static void chunkGrid(net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y, net.minecraft.server.level.progress.ChunkLoadStatusView status) {
		net.minecraft.client.gui.screens.LevelLoadingScreen.extractChunksForRendering(g, x, y, 2, 0, status, false);
	}

	public static void visitStyled(net.minecraft.network.chat.FormattedText t, java.util.function.BiConsumer<net.minecraft.network.chat.Style, String> c) {
		t.visitUnbounded((style, text) -> {
			c.accept(style, text);
			return java.util.Optional.empty();
		}, net.minecraft.network.chat.Style.EMPTY);
	}

	public static net.minecraft.world.inventory.Slot hoveredSlot(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> s) {
		var w = ((net.aurora.boost.compat.mixin.ContainerScreenAccessor) s).aurora$hoveredWidget();
		return w == null ? null : w.slot();
	}

	public static void rebindSession(Minecraft mc) {
		var acc = (net.aurora.boost.compat.mixin.MinecraftSessionAccessor) mc;
		net.minecraft.client.User user = mc.getUser();
		com.mojang.authlib.minecraft.UserApiService api;
		try {
			api = com.mojang.authlib.services.MinecraftServicesDiscoveryService.create(acc.aurora$proxy(), true, net.minecraft.SharedConstants.getCurrentVersion().id()).createUserApiService(user.getAccessToken());
		} catch (Exception e) {
			api = com.mojang.authlib.minecraft.UserApiService.OFFLINE;
		}
		acc.aurora$setUserApiService(api);
		acc.aurora$setProfileKeyPairManager(net.minecraft.client.multiplayer.ProfileKeyPairManager.create(api, user, mc.gameDirectory.toPath()));
		acc.aurora$setReportingContext(net.minecraft.client.multiplayer.chat.report.ReportingContext.create(net.minecraft.client.multiplayer.chat.report.ReportEnvironment.local(), api));
		acc.aurora$setProfileFuture(java.util.concurrent.CompletableFuture.supplyAsync(() -> mc.services().sessionService().fetchProfile(user.getProfileId(), true), net.minecraft.util.Util.nonCriticalIoPool()));
	}

	public static void hideHud(Minecraft mc) {
		if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
	}

	public static boolean hudHidden(Minecraft mc) {
		return mc.gui.hud.isHidden();
	}

	public static void showHud(Minecraft mc) {
		if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
	}
}
