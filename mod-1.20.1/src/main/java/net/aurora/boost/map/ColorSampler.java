package net.aurora.boost.map;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

public final class ColorSampler {
	public static final int UNKNOWN = 0;

	private ColorSampler() {
	}

	public static int sample(ClientLevel level, ChunkAccess chunk, int wx, int wz, int py, boolean ceiling, BlockPos.MutableBlockPos pos) {
		int c = sampleFrom(level, chunk, wx, wz, py, ceiling, pos, false);
		if (c == UNKNOWN && !ceiling) c = sampleFrom(level, chunk, wx, wz, py, false, pos, true);
		return c;
	}

	private static int sampleFrom(ClientLevel level, ChunkAccess chunk, int wx, int wz, int py, boolean ceiling, BlockPos.MutableBlockPos pos, boolean fromTop) {
		int minY = level.getMinBuildHeight();
		int y;
		if (ceiling) y = Math.min(level.getMaxBuildHeight() - 1, py + 3);
		else if (fromTop) {
			int idx = chunk.getHighestFilledSectionIndex();
			if (idx < 0) return UNKNOWN;
			y = Math.min(level.getMaxBuildHeight() - 1, minY + (idx + 1) * 16 - 1);
		} else {
			y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz);
			pos.set(wx, Math.max(minY, y - 1), wz);
			boolean plausible = y > minY && !chunk.getBlockState(pos).isAir();
			if (!plausible) {
				int idx = chunk.getHighestFilledSectionIndex();
				if (idx < 0) return UNKNOWN;
				y = Math.min(level.getMaxBuildHeight() - 1, minY + (idx + 1) * 16 - 1);
			}
		}
		BlockState state = null;
		MapColor color = MapColor.NONE;
		for (; y >= minY; y--) {
			pos.set(wx, y, wz);
			state = chunk.getBlockState(pos);
			if (state.isAir()) continue;
			color = state.getMapColor(level, pos);
			if (color != MapColor.NONE) break;
		}
		if (state == null || y < minY || color == MapColor.NONE) return UNKNOWN;
		int rgb = color.col;
		float shade = 1.0F;
		boolean water = !state.getFluidState().isEmpty() && state.getFluidState().is(net.minecraft.tags.FluidTags.WATER);
		if (water) {
			rgb = tint(BiomeColors.WATER_COLOR_RESOLVER, level, pos.set(wx, y, wz), 0xFF3F76E4);
			int depth = 0;
			for (int yy = y - 1; yy >= minY && depth < 24; yy--) {
				pos.set(wx, yy, wz);
				if (chunk.getBlockState(pos).getFluidState().isEmpty()) break;
				depth++;
			}
			shade = Math.max(0.42F, 1.0F - depth * 0.032F);
			rgb = mix(rgb, 0x1B2A5C, Math.min(0.55F, depth * 0.03F));
		} else {
			if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN)) {
				rgb = tint(BiomeColors.GRASS_COLOR_RESOLVER, level, pos.set(wx, y, wz), 0xFF79C05A);
			} else if (state.is(BlockTags.LEAVES)) {
				rgb = mix(tint(BiomeColors.FOLIAGE_COLOR_RESOLVER, level, pos.set(wx, y, wz), 0xFF59AE30), 0x000000, 0.12F);
			}
			if (!ceiling) {
				int nx = wx - 1;
				int nz = wz - 1;
				ChunkAccess nc = chunk;
				if (((nx >> 4) != (wx >> 4)) || ((nz >> 4) != (wz >> 4))) nc = level.getChunk(nx >> 4, nz >> 4, net.minecraft.world.level.chunk.ChunkStatus.FULL, false);
				if (nc != null) {
					int ny = nc.getHeight(Heightmap.Types.WORLD_SURFACE, nx, nz);
					int diff = Math.max(-4, Math.min(4, y - ny + 1));
					shade = 1.0F + diff * 0.07F;
				}
			} else {
				shade = 0.78F + 0.22F * Math.max(0, 1 - Math.abs(y - py) / 16.0F);
			}
		}
		int r = clamp(Math.round(((rgb >> 16) & 255) * shade));
		int g = clamp(Math.round(((rgb >> 8) & 255) * shade));
		int b = clamp(Math.round((rgb & 255) * shade));
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	private static int tint(net.minecraft.world.level.ColorResolver resolver, ClientLevel level, BlockPos pos, int fallback) {
		try {
			return level.getBlockTint(pos, resolver) & 0xFFFFFF;
		} catch (RuntimeException e) {
			return fallback & 0xFFFFFF;
		}
	}

	private static int mix(int a, int b, float t) {
		int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
		return (r << 16) | (g << 8) | bl;
	}

	private static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}

	public static int abgr(int argb) {
		return (argb & 0xFF00FF00) | (argb >> 16 & 0xFF) | (argb & 0xFF) << 16;
	}
}
