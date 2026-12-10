package net.aurora.boost.compat;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

public final class AuroraTexture {
	private static final Map<Identifier, AuroraTexture> REGISTERED = new HashMap<>();
	private final NativeImage pixels;
	private final GpuTexture texture;
	private final TextureResources resources;
	private boolean closed;

	public AuroraTexture(String label, int w, int h) {
		this(label, new NativeImage(w, h, true), false, false);
	}

	public AuroraTexture(String label, NativeImage img) {
		this(label, img, true, false);
	}

	public static AuroraTexture smooth(String label, NativeImage img) {
		return new AuroraTexture(label, img, true, true);
	}

	private AuroraTexture(String label, NativeImage img, boolean upload, boolean linear) {
		pixels = img;
		GpuDevice device = RenderSystem.getDevice();
		texture = device.createTexture(() -> label, 5, GpuFormat.RGBA8_UNORM, img.getWidth(), img.getHeight(), 1, 1);
		resources = new TextureResources(texture, device.createTextureView(texture), linear ? RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR) : RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST));
		if (upload) upload();
	}

	public NativeImage getPixels() {
		return pixels;
	}

	public void upload() {
		if (!closed) pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture);
	}

	public void register(Identifier id) {
		register(Minecraft.getInstance().getTextureManager(), id);
	}

	public void register(TextureManager tm, Identifier id) {
		AuroraTexture old = REGISTERED.put(id, this);
		tm.registerProvider(id, new ExternalTextureProvider(resources));
		if (old != null && old != this) old.close();
	}

	public boolean live(Identifier id) {
		return !closed && REGISTERED.get(id) == this;
	}

	public static void release(Identifier id) {
		Minecraft.getInstance().getTextureManager().release(id);
		AuroraTexture t = REGISTERED.remove(id);
		if (t != null) t.close();
	}

	public void close() {
		if (closed) return;
		closed = true;
		resources.close();
		pixels.close();
	}
}
