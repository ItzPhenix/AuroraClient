package net.aurora.boost.compat;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;

public final class AuroraTexture {
	private final DynamicTexture tex;
	private boolean linear;

	public AuroraTexture(String label, int w, int h) {
		tex = new DynamicTexture(w, h, true);
	}

	public AuroraTexture(String label, NativeImage img) {
		tex = new DynamicTexture(img);
	}

	private AuroraTexture(DynamicTexture t, boolean linear) {
		tex = t;
		this.linear = linear;
	}

	public static AuroraTexture smooth(String label, NativeImage img) {
		return new AuroraTexture(new DynamicTexture(img), true);
	}

	public NativeImage getPixels() {
		return tex.getPixels();
	}

	public void upload() {
		tex.upload();
		if (linear) {
			tex.bind();
			tex.setFilter(true, false);
		}
	}

	public void register(ResourceLocation id) {
		register(Minecraft.getInstance().getTextureManager(), id);
	}

	public void register(TextureManager tm, ResourceLocation id) {
		tm.register(id, tex);
		if (linear) {
			tex.setFilter(true, false);
		}
	}

	public boolean live(ResourceLocation id) {
		return Minecraft.getInstance().getTextureManager().getTexture(id, null) == tex;
	}

	public static void release(ResourceLocation id) {
		Minecraft.getInstance().getTextureManager().release(id);
	}

	public void close() {
		tex.close();
	}
}
