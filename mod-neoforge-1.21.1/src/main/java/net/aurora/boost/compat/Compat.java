package net.aurora.boost.compat;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.nio.file.Path;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.gfx.KeyEvent;
import net.aurora.boost.gfx.Pipe;
import net.aurora.boost.platform.Bridge;
import net.aurora.boost.platform.Events;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;

public final class Compat {
	private Compat() {
	}

	public static final Pipe GUI_TEXTURED = Pipe.GUI_TEXTURED;

	public static net.minecraft.core.particles.DustParticleOptions dust(int rgb, float size) {
		return new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(((rgb >> 16) & 255) / 255F, ((rgb >> 8) & 255) / 255F, (rgb & 255) / 255F), size);
	}

	public static net.minecraft.client.renderer.RenderType translucentNoDepth(ResourceLocation tex) {
		return NoDepth.translucent(tex);
	}

	public static org.joml.Matrix4f viewProj() {
		return Bridge.viewProj;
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
		return new net.minecraft.client.gui.screens.options.OptionsScreen(parent, mc.options);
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

	public static net.minecraft.client.renderer.texture.TextureAtlasSprite mobEffectSprite(Holder<MobEffect> effect) {
		return Minecraft.getInstance().getMobEffectTextures().get(effect);
	}

	public static void openPath(Path p) {
		net.minecraft.Util.getPlatform().openFile(p.toFile());
	}

	public static net.minecraft.client.renderer.RenderType[] cutout(ResourceLocation tex, boolean foil) {
		return new net.minecraft.client.renderer.RenderType[] {foil ? net.minecraft.client.renderer.RenderType.armorCutoutNoCull(tex) : net.minecraft.client.renderer.RenderType.entityCutout(tex)};
	}

	public static int intMax(OptionInstance<Integer> opt, int fallback) {
		return opt.values() instanceof OptionInstance.IntRangeBase r ? r.maxInclusive() : fallback;
	}

	public static int intMin(OptionInstance<Integer> opt, int fallback) {
		return opt.values() instanceof OptionInstance.IntRangeBase r ? r.minInclusive() : fallback;
	}

	public static boolean publish(IntegratedServer srv, int port) {
		return srv.publishServer(null, false, port);
	}

	public static void unpublish(IntegratedServer srv) {
		srv.halt(false);
	}

	public static void face(GuiGraphicsExtractor g, java.util.UUID id, int x, int y, int size) {
		var info = Minecraft.getInstance().getConnection() == null ? null : Minecraft.getInstance().getConnection().getPlayerInfo(id);
		ResourceLocation skin = info != null ? info.getSkin().texture() : net.minecraft.client.resources.DefaultPlayerSkin.get(id).texture();
		net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g.g, skin, x, y, size);
	}

	public interface Extract {
		void run(Screen s, GuiGraphicsExtractor g, int mouseX, int mouseY, float a);
	}

	public interface HudWrap {
		void run(GuiGraphicsExtractor g, Runnable vanilla);
	}

	public static void afterExtract(Screen screen, Extract e) {
		Events.afterExtract(screen, e);
	}

	public static void hud(ResourceLocation id, java.util.function.BiConsumer<GuiGraphicsExtractor, net.minecraft.client.DeltaTracker> fn) {
		Events.hud(id, fn);
	}

	public static void wrapHud(ResourceLocation id, HudWrap w) {
		Events.wrapHud(id, w);
	}

	public static void render(Renderable r, GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		r.render(g.g, mouseX, mouseY, a);
	}

	public static boolean visible(AbstractWidget w) {
		return w.visible;
	}

	public static void setVisible(AbstractWidget w, boolean v) {
		w.visible = v;
	}

	public static KeyEvent enterKey() {
		return new KeyEvent(257, 0, 0);
	}

	public static void uiSound(Holder<net.minecraft.sounds.SoundEvent> sound, float pitch, float volume) {
		Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(sound.value(), pitch, volume));
	}

	public static double mouseX(Minecraft mc) {
		return mc.mouseHandler.xpos();
	}

	public static double mouseY(Minecraft mc) {
		return mc.mouseHandler.ypos();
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
			api = acc.aurora$authService().createUserApiService(user.getAccessToken());
		} catch (Exception e) {
			api = com.mojang.authlib.minecraft.UserApiService.OFFLINE;
		}
		acc.aurora$setUserApiService(api);
		acc.aurora$setProfileKeyPairManager(net.minecraft.client.multiplayer.ProfileKeyPairManager.create(api, user, mc.gameDirectory.toPath()));
		acc.aurora$setReportingContext(net.minecraft.client.multiplayer.chat.report.ReportingContext.create(net.minecraft.client.multiplayer.chat.report.ReportEnvironment.local(), api));
		acc.aurora$setProfileFuture(java.util.concurrent.CompletableFuture.supplyAsync(() -> mc.getMinecraftSessionService().fetchProfile(user.getProfileId(), true), net.minecraft.Util.nonCriticalIoPool()));
	}

	public static void hideHud(Minecraft mc) {
		mc.options.hideGui = true;
	}

	public static boolean hudHidden(Minecraft mc) {
		return mc.options.hideGui;
	}

	public static void showHud(Minecraft mc) {
		mc.options.hideGui = false;
	}
}
