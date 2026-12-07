package net.aurora.boost.feature;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.ParticleStatus;

public enum Presets {
	MAX_FPS(6, 5, ParticleStatus.MINIMAL, false, 0, 0, CloudStatus.OFF, false, 260),
	BALANCED(10, 8, ParticleStatus.DECREASED, true, 1, 2, CloudStatus.FAST, false, 144),
	QUALITY(16, 12, ParticleStatus.ALL, true, 2, 4, CloudStatus.FANCY, true, 260);

	private final int renderDistance;
	private final int simulationDistance;
	private final ParticleStatus particles;
	private final boolean entityShadows;
	private final int biomeBlend;
	private final int mipmaps;
	private final CloudStatus clouds;
	private final boolean vsync;
	private final int fpsLimit;

	Presets(int renderDistance, int simulationDistance, ParticleStatus particles, boolean entityShadows,
			int biomeBlend, int mipmaps, CloudStatus clouds, boolean vsync, int fpsLimit) {
		this.renderDistance = renderDistance;
		this.simulationDistance = simulationDistance;
		this.particles = particles;
		this.entityShadows = entityShadows;
		this.biomeBlend = biomeBlend;
		this.mipmaps = mipmaps;
		this.clouds = clouds;
		this.vsync = vsync;
		this.fpsLimit = fpsLimit;
	}

	public String key() {
		return "preset." + name().toLowerCase(java.util.Locale.ROOT);
	}

	public void apply(Minecraft mc) {
		Options o = mc.options;
		AutoBoost.setClamped(o.renderDistance(), renderDistance);
		AutoBoost.setClamped(o.simulationDistance(), simulationDistance);
		o.particles().set(particles);
		o.entityShadows().set(entityShadows);
		AutoBoost.setClamped(o.biomeBlendRadius(), biomeBlend);
		AutoBoost.setClamped(o.mipmapLevels(), mipmaps);
		o.cloudStatus().set(clouds);
		o.enableVsync().set(vsync);
		o.framerateLimit().set(fpsLimit);
		o.save();
	}
}
