package net.aurora.boost.feature;

import net.aurora.boost.AuroraBoost;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.level.ParticleStatus;

public enum Presets {
	MAX_FPS(GraphicsPreset.FAST, 6, 5, ParticleStatus.MINIMAL, false, 0, 0, CloudStatus.OFF, false, 260,
		new Turbo(true, 50, 24, true, 48, 24, true, 32, 0.5, 3, 0.0)),
	BALANCED(GraphicsPreset.FANCY, 10, 8, ParticleStatus.DECREASED, true, 1, 2, CloudStatus.FAST, false, 144,
		new Turbo(true, 80, 48, true, 96, 48, true, 64, 0.75, 5, 0.25)),
	QUALITY(GraphicsPreset.FANCY, 16, 12, ParticleStatus.ALL, true, 2, 4, CloudStatus.FANCY, true, 260,
		new Turbo(false, 100, 64, false, 128, 64, false, 96, 1.0, 10, 0.75));

	record Turbo(boolean particles, int particleDensity, int particleDistance, boolean entities, int entityDistance, int decorationDistance,
			boolean blockEntities, int blockEntityDistance, double entityScale, int weatherRadius, double chunkFade) {
	}

	private final GraphicsPreset graphics;
	private final int renderDistance;
	private final int simulationDistance;
	private final ParticleStatus particles;
	private final boolean entityShadows;
	private final int biomeBlend;
	private final int mipmaps;
	private final CloudStatus clouds;
	private final boolean vsync;
	private final int fpsLimit;
	private final Turbo turbo;

	Presets(GraphicsPreset graphics, int renderDistance, int simulationDistance, ParticleStatus particles, boolean entityShadows,
			int biomeBlend, int mipmaps, CloudStatus clouds, boolean vsync, int fpsLimit, Turbo turbo) {
		this.turbo = turbo;
		this.graphics = graphics;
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
		o.graphicsPreset().set(graphics);
		AutoBoost.setClamped(o.renderDistance(), renderDistance);
		AutoBoost.setClamped(o.simulationDistance(), simulationDistance);
		o.particles().set(particles);
		o.entityShadows().set(entityShadows);
		AutoBoost.setClamped(o.biomeBlendRadius(), biomeBlend);
		AutoBoost.setClamped(o.mipmapLevels(), mipmaps);
		o.cloudStatus().set(clouds);
		o.enableVsync().set(vsync);
		o.framerateLimit().set(fpsLimit);
		o.prioritizeChunkUpdates().set(this == QUALITY ? PrioritizeChunkUpdates.PLAYER_AFFECTED : PrioritizeChunkUpdates.NONE);
		o.entityDistanceScaling().set(turbo.entityScale());
		AutoBoost.setClamped(o.weatherRadius(), turbo.weatherRadius());
		o.chunkSectionFadeInTime().set(turbo.chunkFade());
		if (this == MAX_FPS) {
			o.ambientOcclusion().set(false);
			o.improvedTransparency().set(false);
			AutoBoost.setClamped(o.menuBackgroundBlurriness(), 0);
			AutoBoost.setClamped(o.maxAnisotropyBit(), 0);
		}
		o.save();
		AuroraConfig c = AuroraConfig.get();
		c.particleLimiter = turbo.particles();
		c.particleDensity = turbo.particleDensity();
		c.particleDistance = turbo.particleDistance();
		c.entityLimiter = turbo.entities();
		c.entityDistance = turbo.entityDistance();
		c.decorationDistance = turbo.decorationDistance();
		c.blockEntityLimiter = turbo.blockEntities();
		c.blockEntityDistance = turbo.blockEntityDistance();
		AuroraConfig.markDirty();
	}

	public boolean active(Minecraft mc) {
		Options o = mc.options;
		AuroraConfig c = AuroraConfig.get();
		return (c.autoBoost || is(o.renderDistance(), renderDistance))
			&& (c.autoBoost && c.autoBoostSimulation || is(o.simulationDistance(), simulationDistance))
			&& o.particles().get() == particles
			&& o.entityShadows().get() == entityShadows
			&& is(o.biomeBlendRadius(), biomeBlend)
			&& is(o.mipmapLevels(), mipmaps)
			&& o.cloudStatus().get() == clouds
			&& o.enableVsync().get() == vsync
			&& o.framerateLimit().get() / 10 == fpsLimit / 10;
	}

	private static boolean is(OptionInstance<Integer> opt, int wanted) {
		return opt.get() == Math.max(Compat.intMin(opt, wanted), Math.min(Compat.intMax(opt, wanted), wanted));
	}

	private static boolean launcherDone;

	public static void tick(Minecraft mc) {
		if (launcherDone) return;
		if (mc.level == null && !(Compat.screen(mc) instanceof TitleScreen)) return;
		launcherDone = true;
		String arg = System.getProperty("aurora.preset", "");
		AuroraConfig c = AuroraConfig.get();
		if (arg.isEmpty() || arg.equals(c.launcherPreset)) return;
		for (Presets p : values()) {
			if (!arg.startsWith(p.name().toLowerCase(java.util.Locale.ROOT) + ":")) continue;
			p.apply(mc);
			c.launcherPreset = arg;
			AuroraConfig.markDirty();
			AuroraBoost.LOGGER.info("Preset aus dem Launcher uebernommen: {}", p);
		}
	}
}
