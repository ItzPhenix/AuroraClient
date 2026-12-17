package net.aurora.boost.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;

public final class SceneTexture {
	public static final Identifier ID = Identifier.fromNamespaceAndPath("aurora_boost", "liquid_scene");
	private static boolean PIPELINE_OK = true;
	public static final com.mojang.renderpearl.api.pipeline.RenderPipeline PIPELINE = build();
	private static com.mojang.renderpearl.api.textures.GpuTexture tex;
	private static com.mojang.renderpearl.api.textures.GpuTextureView view;
	private static Holder holder;
	private static int width;
	private static int height;
	private static boolean failed;

	private SceneTexture() {
	}

	private static com.mojang.renderpearl.api.pipeline.RenderPipeline build() {
		try {
			java.lang.reflect.Field f = RenderPipelines.class.getDeclaredField("GUI_TEXTURED_SNIPPET");
			f.setAccessible(true);
			return com.mojang.renderpearl.api.pipeline.RenderPipeline.builder((com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet) f.get(null))
				.withLocation(Identifier.fromNamespaceAndPath("aurora_boost", "pipeline/liquid_glass"))
				.withFragmentShader(Identifier.fromNamespaceAndPath("aurora_boost", "core/liquid_glass"))
				.build();
		} catch (ReflectiveOperationException | RuntimeException e) {
			PIPELINE_OK = false;
			return null;
		}
	}

	private static final class Holder extends AbstractTexture {
		void set(com.mojang.renderpearl.api.textures.GpuTexture t, com.mojang.renderpearl.api.textures.GpuTextureView v) {
			texture = t;
			textureView = v;
			sampler = RenderSystem.getSamplerCache().getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode.LINEAR);
		}

		@Override
		public void close() {
		}
	}

	private static void install(com.mojang.renderpearl.api.textures.GpuTexture t, com.mojang.renderpearl.api.textures.GpuTextureView v) {
		com.mojang.renderpearl.api.textures.GpuTexture oldT = tex;
		com.mojang.renderpearl.api.textures.GpuTextureView oldV = view;
		if (holder == null) {
			holder = new Holder();
			holder.set(t, v);
			Minecraft.getInstance().getTextureManager().register(ID, holder);
		} else holder.set(t, v);
		tex = t;
		view = v;
		if (oldV != null) oldV.close();
		if (oldT != null) oldT.close();
	}

	public static boolean ensure() {
		if (PIPELINE == null) return false;
		var target = Compat.mainTarget(Minecraft.getInstance());
		var src = target.getColorTexture();
		if (src == null) return false;
		int w = target.width, h = target.height;
		if (w <= 0 || h <= 0) return false;
		if (tex != null && w == width && h == height && !tex.isClosed()) return true;
		try {
			var device = RenderSystem.getDevice();
			var t = device.createTexture("aurora_liquid_scene", 5, src.getFormat(), w, h, 1, 1);
			var v = device.createTextureView(t);
			install(t, v);
			width = w;
			height = h;
			return true;
		} catch (RuntimeException e) {
			failed = true;
			PIPELINE_OK = false;
			return false;
		}
	}

	public static void grab() {
		if (tex == null || tex.isClosed()) return;
		var target = Compat.mainTarget(Minecraft.getInstance());
		var src = target.getColorTexture();
		if (src == null || target.width != width || target.height != height) return;
		RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(src, tex, 0, 0, 0, 0, 0, width, height);
	}

	public static boolean usable() {
		return PIPELINE_OK && !failed;
	}
}
