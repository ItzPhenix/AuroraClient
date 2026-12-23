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

	static int lastTone;
	static int lastHeight;

	private ColorSampler() {
	}

	public static int sample(ClientLevel level, ChunkAccess chunk, int wx, int wz, int py, boolean ceiling, BlockPos.MutableBlockPos pos) {
		lastTone = UNKNOWN;
		lastHeight = Short.MIN_VALUE;
		int c = sampleFrom(level, chunk, wx, wz, py, ceiling, pos, false);
		if (c == UNKNOWN && !ceiling) c = sampleFrom(level, chunk, wx, wz, py, false, pos, true);
		return c;
	}

	private static int sampleFrom(ClientLevel level, ChunkAccess chunk, int wx, int wz, int py, boolean ceiling, BlockPos.MutableBlockPos pos, boolean fromTop) {
		int minY = level.getMinBuildHeight();
		int y;
		if (ceiling) y = Math.min((level.getMaxBuildHeight() - 1) - 1, py + 3);
		else if (fromTop) {
			int idx = chunk.getHighestFilledSectionIndex();
			if (idx < 0) return UNKNOWN;
			y = Math.min((level.getMaxBuildHeight() - 1) - 1, minY + (idx + 1) * 16 - 1);
		} else {
			y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz);
			pos.set(wx, Math.max(minY, y - 1), wz);
			boolean plausible = y > minY && !chunk.getBlockState(pos).isAir();
			if (!plausible) {
				int idx = chunk.getHighestFilledSectionIndex();
				if (idx < 0) return UNKNOWN;
				y = Math.min((level.getMaxBuildHeight() - 1) - 1, minY + (idx + 1) * 16 - 1);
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
		int real;
		float shade = 1.0F;
		boolean water = !state.getFluidState().isEmpty() && state.getFluidState().is(net.minecraft.tags.FluidTags.WATER);
		if (water) {
			int tint = tint(BiomeColors.WATER_COLOR_RESOLVER, level, pos.set(wx, y, wz), 0xFF3F76E4);
			int depth = 0;
			int floorRgb = 0x3A3A44;
			int floorTone = floorRgb;
			for (int yy = y - 1; yy >= minY && depth < 48; yy--) {
				pos.set(wx, yy, wz);
				BlockState below = chunk.getBlockState(pos);
				if (below.getFluidState().isEmpty()) {
					MapColor mc = below.isAir() ? MapColor.NONE : below.getMapColor(level, pos);
					if (mc != MapColor.NONE) {
						floorRgb = mc.col;
						floorTone = BlockTones.of(below.getBlock(), mc.col);
					}
					break;
				}
				depth++;
			}
			float cover = Math.min(0.92F, 0.38F + depth * 0.075F);
			rgb = mix(mix(floorRgb, 0x000000, Math.min(0.5F, depth * 0.02F)), tint, cover);
			real = mix(mix(floorTone, 0x000000, Math.min(0.5F, depth * 0.02F)), mix(tint, 0x000000, Math.min(0.34F, depth * 0.016F)), cover);
			shade = 1.04F;
		} else {
			real = tone(level, state, pos.set(wx, y, wz));
			if (grass(state)) {
				rgb = tint(BiomeColors.GRASS_COLOR_RESOLVER, level, pos.set(wx, y, wz), 0xFF79C05A);
			} else if (state.is(BlockTags.LEAVES) || state.is(Blocks.VINE)) {
				rgb = mix(tint(BiomeColors.FOLIAGE_COLOR_RESOLVER, level, pos.set(wx, y, wz), 0xFF59AE30), 0x000000, 0.12F);
			}
			if (!ceiling) {
				int north = heightAt(level, chunk, wx, wz - 1, y);
				int west = heightAt(level, chunk, wx - 1, wz, y);
				int south = heightAt(level, chunk, wx, wz + 1, y);
				float slope = (y - north) * 0.55F + (y - west) * 0.45F - Math.max(0, south - y) * 0.15F;
				shade = 1.0F + Math.max(-5F, Math.min(5F, slope)) * 0.085F;
			} else {
				shade = 0.78F + 0.22F * Math.max(0, 1 - Math.abs(y - py) / 16.0F);
			}
		}
		lastTone = shaded(real, shade);
		lastHeight = y;
		return shaded(saturate(rgb, 1.14F), shade);
	}

	static int shaded(int rgb, float shade) {
		int r = clamp(Math.round(((rgb >> 16) & 255) * shade));
		int g = clamp(Math.round(((rgb >> 8) & 255) * shade));
		int b = clamp(Math.round((rgb & 255) * shade));
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	private static boolean grass(BlockState state) {
		return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN) || state.is(Blocks.SUGAR_CANE);
	}

	static int tone(ClientLevel level, BlockState state, BlockPos pos) {
		if (grass(state)) return BlockTones.tint(BlockTones.of(Blocks.GRASS_BLOCK, 0xAEAEAE), tint(BiomeColors.GRASS_COLOR_RESOLVER, level, pos, 0xFF79C05A));
		int raw = BlockTones.of(state.getBlock(), state.getMapColor(level, pos).col);
		if (state.is(Blocks.SPRUCE_LEAVES)) return BlockTones.tint(raw, 0x619961);
		if (state.is(Blocks.BIRCH_LEAVES)) return BlockTones.tint(raw, 0x80A755);
		if ((state.is(BlockTags.LEAVES) || state.is(Blocks.VINE)) && BlockTones.gray(raw)) return BlockTones.tint(raw, tint(BiomeColors.FOLIAGE_COLOR_RESOLVER, level, pos, 0xFF59AE30));
		if (state.is(Blocks.LILY_PAD)) return 0x208030;
		return raw;
	}

	private static int heightAt(ClientLevel level, ChunkAccess chunk, int wx, int wz, int fallback) {
		ChunkAccess c = chunk;
		if ((wx >> 4) != chunk.getPos().x || (wz >> 4) != chunk.getPos().z) c = level.getChunk(wx >> 4, wz >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false);
		if (c == null) return fallback;
		return c.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz) - 1;
	}

	private static int saturate(int rgb, float f) {
		float r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
		float l = r * 0.299F + g * 0.587F + b * 0.114F;
		int rr = clamp(Math.round(l + (r - l) * f));
		int gg = clamp(Math.round(l + (g - l) * f));
		int bb = clamp(Math.round(l + (b - l) * f));
		return (rr << 16) | (gg << 8) | bb;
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
}
