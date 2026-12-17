package net.aurora.boost.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.gfx.KeyEvent;
import net.aurora.boost.gfx.MouseButtonEvent;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

public final class Bridge {
	private Bridge() {
	}

	public static final org.joml.Matrix4f viewProj = new org.joml.Matrix4f();
	private static final List<KeyMapping> KEYS = new ArrayList<>();
	private static final List<Consumer<Minecraft>> TICKS = new ArrayList<>();
	private static final List<Consumer<ScreenEvent.Init.Post>> INITS = new ArrayList<>();

	public static KeyMapping key(KeyMapping k) {
		KEYS.add(k);
		return k;
	}

	public static void onTick(Consumer<Minecraft> c) {
		TICKS.add(c);
	}

	public static void onScreenInit(Consumer<ScreenEvent.Init.Post> c) {
		INITS.add(c);
	}

	public static void addWidget(ScreenEvent.Init.Post e, AbstractWidget w) {
		e.addListener(w);
		Screen s = e.getScreen();
		try {
			var f = Screen.class.getDeclaredField("renderables");
			f.setAccessible(true);
			@SuppressWarnings("unchecked")
			List<net.minecraft.client.gui.components.Renderable> r = (List<net.minecraft.client.gui.components.Renderable>) f.get(s);
			r.add(w);
		} catch (ReflectiveOperationException ignored) {
		}
	}

	public static final class Mod {
		@SubscribeEvent
		@SuppressWarnings({"unchecked", "rawtypes"})
		public void layersAdd(net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers e) {
			for (net.minecraft.client.resources.PlayerSkin.Model skin : net.minecraft.client.resources.PlayerSkin.Model.values()) {
				var r = e.getSkin(skin);
				if (r instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer lr) lr.addLayer(new net.aurora.boost.feature.CosmeticLayer((net.minecraft.client.renderer.entity.RenderLayerParent) r));
			}
		}

		@SubscribeEvent
		public void keys(RegisterKeyMappingsEvent e) {
			for (KeyMapping k : KEYS) e.register(k);
		}

		@SubscribeEvent
		public void layers(RegisterGuiLayersEvent e) {
			for (Events.Layer l : Events.LAYERS) {
				e.registerAboveAll(l.id(), (g, dt) -> l.fn().accept(new GuiGraphicsExtractor(g), dt));
			}
		}
	}

	public static final class Game {
		@SubscribeEvent
		public void tick(ClientTickEvent.Post e) {
			Minecraft mc = Minecraft.getInstance();
			for (Consumer<Minecraft> c : TICKS) c.accept(mc);
		}

		@SubscribeEvent
		public void level(net.neoforged.neoforge.client.event.RenderLevelStageEvent e) {
			if (e.getStage() == net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_LEVEL) {
				viewProj.set(e.getProjectionMatrix()).mul(e.getModelViewMatrix());
			}
		}

		@SubscribeEvent
		public void guiDone(net.neoforged.neoforge.client.event.RenderGuiEvent.Post e) {
			net.aurora.boost.util.LiquidGlass.endFrame();
		}

		@SubscribeEvent
		public void nameTag(net.neoforged.neoforge.client.event.RenderNameTagEvent e) {
			if (e.getEntity() instanceof net.minecraft.world.entity.player.Player p) {
				String name = p.getGameProfile().getName();
				net.minecraft.network.chat.Component c = net.aurora.boost.social.Social.decorate(e.getContent(), name);
				if (net.aurora.boost.config.AuroraConfig.get().showAuroraBadge && net.aurora.boost.social.Social.isAurora(name)) {
					String status = net.aurora.boost.feature.Cosmetics.of(name, net.aurora.boost.social.Social.selfName()).extra().status();
					if (!status.isEmpty()) c = c.copy().append(net.minecraft.network.chat.Component.literal("  " + status).withStyle(s -> s.withColor(0xC4B5FD)));
				}
				e.setContent(c);
			}
			if (e.getEntity() instanceof net.minecraft.world.entity.LivingEntity le) {
				net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
				if (le == mc.player || le == mc.getCameraEntity()) return;
				var cam = net.aurora.boost.compat.Compat.camera(mc).getPosition();
				net.minecraft.network.chat.Component hp = net.aurora.boost.feature.Visuals.healthTag(le, le.distanceToSqr(cam));
				if (hp == null) return;
				boolean named = le instanceof net.minecraft.world.entity.player.Player || le.hasCustomName();
				e.setContent(named ? e.getContent().copy().append(net.minecraft.network.chat.Component.literal("  ")).append(hp) : hp);
				e.setCanRender(net.neoforged.neoforge.common.util.TriState.TRUE);
			}
		}

		@SubscribeEvent
		public void init(ScreenEvent.Init.Post e) {
			for (Consumer<ScreenEvent.Init.Post> c : INITS) c.accept(e);
		}

		@SubscribeEvent
		public void render(ScreenEvent.Render.Post e) {
			Events.runExtract(e.getScreen(), new GuiGraphicsExtractor(e.getGuiGraphics()), e.getMouseX(), e.getMouseY(), e.getPartialTick());
		}

		@SubscribeEvent
		public void click(ScreenEvent.MouseButtonPressed.Pre e) {
			if (!Events.mouseAllowed(e.getScreen(), new MouseButtonEvent(e.getMouseX(), e.getMouseY(), e.getButton()))) e.setCanceled(true);
		}

		@SubscribeEvent
		public void key(ScreenEvent.KeyPressed.Pre e) {
			if (!Events.keyAllowed(e.getScreen(), new KeyEvent(e.getKeyCode(), e.getScanCode(), e.getModifiers()))) e.setCanceled(true);
		}

		@SubscribeEvent
		public void keyAfter(ScreenEvent.KeyPressed.Post e) {
			Events.keyAfter(e.getScreen(), new KeyEvent(e.getKeyCode(), e.getScanCode(), e.getModifiers()));
		}

		@SubscribeEvent
		public void scroll(ScreenEvent.MouseScrolled.Pre e) {
			if (!Events.scrollAllowed(e.getScreen(), e.getMouseX(), e.getMouseY(), e.getScrollDeltaX(), e.getScrollDeltaY())) e.setCanceled(true);
		}

		@SubscribeEvent
		public void closing(ScreenEvent.Closing e) {
			Events.removed(e.getScreen());
		}

		@SubscribeEvent
		public void layerPre(RenderGuiLayerEvent.Pre e) {
			Compat.HudWrap w = Events.WRAPS.get(e.getName());
			if (w == null) return;
			e.setCanceled(true);
			w.run(new GuiGraphicsExtractor(e.getGuiGraphics()), () -> e.getLayer().render(e.getGuiGraphics(), e.getPartialTick()));
		}
	}
}
