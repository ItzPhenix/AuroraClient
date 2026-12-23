package net.aurora.boost.map;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

final class BlockTones {
	private static final int NONE = 0;
	private static final float GAIN = 1.18F;
	private static final String[] SHAPES = {"_slab", "_stairs", "_wall", "_fence_gate", "_fence", "_pressure_plate", "_button", "_carpet", "_wood", "_hyphae"};
	private static final Map<Block, Integer> CACHE = new IdentityHashMap<>();

	private BlockTones() {
	}

	static void clear() {
		CACHE.clear();
	}

	static int of(Block block, int fallback) {
		Integer c = CACHE.get(block);
		if (c == null) {
			c = load(block);
			CACHE.put(block, c);
		}
		return c == NONE ? fallback : c & 0xFFFFFF;
	}

	static boolean gray(int rgb) {
		int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
		return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) <= 12;
	}

	static int tint(int rgb, int tint) {
		int r = ((rgb >> 16) & 255) * ((tint >> 16) & 255) / 255;
		int g = ((rgb >> 8) & 255) * ((tint >> 8) & 255) / 255;
		int b = (rgb & 255) * (tint & 255) / 255;
		return (r << 16) | (g << 8) | b;
	}

	private static Set<String> names(String id) {
		Set<String> out = new LinkedHashSet<>();
		String n = id.startsWith("waxed_") ? id.substring(6) : id.startsWith("infested_") ? id.substring(9) : id;
		if (n.equals("snow_block")) n = "snow";
		if (n.equals("magma_block")) n = "magma";
		if (n.equals("lava")) n = "lava_still";
		out.add(n + "_top");
		out.add(n);
		for (String s : SHAPES) {
			if (!n.endsWith(s)) continue;
			String base = n.substring(0, n.length() - s.length());
			if (s.equals("_carpet")) out.add(base + "_wool");
			if (s.equals("_wood")) out.add(base + "_log");
			if (s.equals("_hyphae")) out.add(base + "_stem");
			out.add(base + "_top");
			out.add(base);
			out.add(base + "s");
			out.add(base + "_planks");
			out.add(base + "_block");
			out.add(base + "_block_top");
			break;
		}
		out.add(n + "_side");
		out.add(n + "_front");
		return out;
	}

	private static int load(Block block) {
		ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
		for (String n : names(id.getPath())) {
			var res = Minecraft.getInstance().getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "textures/block/" + n + ".png"));
			if (res.isEmpty()) continue;
			try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
				int c = average(img);
				if (c != NONE) return c;
			} catch (Exception e) {
				return NONE;
			}
		}
		return NONE;
	}

	private static int average(NativeImage img) {
		int w = img.getWidth(), h = Math.min(img.getHeight(), w);
		int step = Math.max(1, w / 16);
		long a = 0, r = 0, g = 0, b = 0;
		for (int y = 0; y < h; y += step) {
			for (int x = 0; x < w; x += step) {
				int c = net.aurora.boost.compat.Img.get(img, x, y);
				int al = c >>> 24;
				if (al < 32) continue;
				a += al;
				r += (long) ((c >> 16) & 255) * al;
				g += (long) ((c >> 8) & 255) * al;
				b += (long) (c & 255) * al;
			}
		}
		if (a == 0) return NONE;
		float f = Math.min(GAIN, 232F / Math.max(1, Math.max(r / a, Math.max(g / a, b / a))));
		return 0xFF000000 | (gain(r / a, f) << 16) | (gain(g / a, f) << 8) | gain(b / a, f);
	}

	private static int gain(long v, float f) {
		return Math.min(255, Math.round(v * f));
	}
}
