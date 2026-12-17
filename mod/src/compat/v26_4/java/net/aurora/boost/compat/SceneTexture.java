package net.aurora.boost.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

public final class SceneTexture {
	public static final Identifier ID = Identifier.fromNamespaceAndPath("aurora_boost", "liquid_scene");
	private static boolean PIPELINE_OK = true;
	private static final com.mojang.blaze3d.pipeline.RenderPipeline RAW = build();
	public static final GuiPipeline PIPELINE = RAW == null ? null : GuiPipeline.of(() -> RAW);
	private static GpuTexture tex;
	private static TextureResources res;
	private static int width;
	private static int height;
	private static boolean failed;

	private SceneTexture() {
	}

	private static com.mojang.blaze3d.pipeline.RenderPipeline build() {
		try {
			return com.mojang.blaze3d.pipeline.RenderPipeline.builder(net.minecraft.client.renderer.pipeline.RenderPipelines.GLOBALS_SNIPPET)
				.withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.PROJECTION)
				.withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.DYNAMIC_TRANSFORMS)
				.withColorTargetState(new com.mojang.renderpearl.api.pipeline.ColorTargetState(com.mojang.renderpearl.api.pipeline.BlendFunction.TRANSLUCENT))
				.withPrimitiveTopology(com.mojang.renderpearl.api.pipeline.PrimitiveTopology.QUADS)
				.withVertexShader("core/position_tex_color")
				.withFragmentShader(Identifier.fromNamespaceAndPath("aurora_boost", "core/liquid_glass"))
				.withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.SAMPLER0)
				.withVertexBinding(0, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR)
				.withLocation(Identifier.fromNamespaceAndPath("aurora_boost", "pipeline/liquid_glass"))
				.build();
		} catch (RuntimeException e) {
			PIPELINE_OK = false;
			return null;
		}
	}

	private static void install(GpuTexture t, GpuTextureView v) {
		TextureResources old = res;
		res = new TextureResources(t, v, RenderSystem.getSamplerCache().getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode.LINEAR));
		Minecraft.getInstance().getTextureManager().registerProvider(ID, new ExternalTextureProvider(res));
		tex = t;
		if (old != null) old.close();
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
