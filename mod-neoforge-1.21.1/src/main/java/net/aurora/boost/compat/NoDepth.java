package net.aurora.boost.compat;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public final class NoDepth extends RenderStateShard {
	private static final Map<ResourceLocation, RenderType> CACHE = new HashMap<>();

	private NoDepth() {
		super("aurora_nodepth", () -> {
		}, () -> {
		});
	}

	public static RenderType translucent(ResourceLocation tex) {
		return CACHE.computeIfAbsent(tex, t -> RenderType.create("aurora_translucent_nodepth", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, true, true,
			RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
				.setTextureState(new TextureStateShard(t, false, false))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setCullState(NO_CULL)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.setWriteMaskState(COLOR_WRITE)
				.createCompositeState(true)));
	}
}
