package net.aurora.boost.compat;

import net.aurora.boost.gfx.Pipe;
import net.minecraft.resources.ResourceLocation;

public final class SceneTexture {
	public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("aurora_boost", "liquid_scene");
	public static final Pipe PIPELINE = Pipe.SCENE;

	private SceneTexture() {
	}

	public static boolean ensure() {
		return false;
	}

	public static void grab() {
	}

	public static boolean usable() {
		return false;
	}
}
