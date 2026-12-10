package net.aurora.boost.compat;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

public final class AuroraTexture {
	private final DynamicTexture tex;

	public AuroraTexture(String label, int w, int h) {
		tex = new DynamicTexture(label, w, h, true);
	}

	public AuroraTexture(String label, NativeImage img) {
		tex = new DynamicTexture(() -> label, img);
	}

	private AuroraTexture(DynamicTexture t) {
		tex = t;
	}

	public static AuroraTexture smooth(String label, NativeImage img) {
		return new AuroraTexture(new Smooth(label, img));
	}

	private static final class Smooth extends DynamicTexture {
		Smooth(String label, NativeImage img) {
			super(() -> label, img);
			sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
		}
	}

	public NativeImage getPixels() {
		return tex.getPixels();
	}

	public void upload() {
		tex.upload();
	}

	public void register(Identifier id) {
		register(Minecraft.getInstance().getTextureManager(), id);
	}

	public void register(TextureManager tm, Identifier id) {
		tm.register(id, tex);
	}

	public boolean live(Identifier id) {
		return Minecraft.getInstance().getTextureManager().getTexture(id) == tex;
	}

	public static void release(Identifier id) {
		Minecraft.getInstance().getTextureManager().release(id);
	}

	public void close() {
		tex.close();
	}
}
