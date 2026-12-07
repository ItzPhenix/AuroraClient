package net.aurora.boost.feature;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import net.aurora.boost.AuroraBoost;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class SkinPixels {
	private SkinPixels() {
	}

	private static BufferedImage image;
	private static Identifier from;
	private static long nextTry;

	public static BufferedImage get() {
		Minecraft mc = Minecraft.getInstance();
		Identifier id = mc.player != null ? mc.player.getSkin().body().texturePath() : null;
		if (image != null && (id == null || id.equals(from))) return image;
		long now = System.currentTimeMillis();
		if (now < nextTry) return image;
		nextTry = now + 2000;
		try {
			BufferedImage img = read(mc, id);
			if (img != null) {
				image = img;
				from = id;
			}
		} catch (Exception | LinkageError e) {
			AuroraBoost.LOGGER.debug("Skin fuer die Vorschau nicht lesbar: {}", e.toString());
		}
		return image;
	}

	public static boolean slim() {
		Minecraft mc = Minecraft.getInstance();
		if (!System.getProperty("aurora.skin", "").isBlank()) return "slim".equalsIgnoreCase(System.getProperty("aurora.skinModel", "classic"));
		return mc.player != null && mc.player.getSkin().model() == net.minecraft.world.entity.player.PlayerModelType.SLIM;
	}

	public static int version() {
		BufferedImage i = get();
		return i == null ? 0 : System.identityHashCode(i);
	}

	private static BufferedImage read(Minecraft mc, Identifier id) throws Exception {
		String own = System.getProperty("aurora.skin", "");
		if (!own.isBlank() && Files.exists(Path.of(own))) return load(Path.of(own));
		if (id == null) id = net.minecraft.client.resources.DefaultPlayerSkin.get(mc.getUser().getProfileId()).body().texturePath();
		if (id.getPath().startsWith("skins/")) {
			String hash = id.getPath().substring(6);
			for (Field f : mc.getSkinManager().getClass().getDeclaredFields()) {
				if (!f.getType().getSimpleName().equals("TextureCache")) continue;
				f.setAccessible(true);
				Object cache = f.get(mc.getSkinManager());
				Field root = cache.getClass().getDeclaredField("root");
				root.setAccessible(true);
				Path p = ((Path) root.get(cache)).resolve(hash.length() > 2 ? hash.substring(0, 2) : "xx").resolve(hash);
				if (Files.exists(p)) return load(p);
			}
			return null;
		}
		var res = mc.getResourceManager().getResource(id);
		if (res.isEmpty()) return null;
		try (InputStream in = res.get().open()) {
			return normalize(javax.imageio.ImageIO.read(in));
		}
	}

	private static BufferedImage load(Path p) throws Exception {
		try (InputStream in = Files.newInputStream(p)) {
			return normalize(javax.imageio.ImageIO.read(in));
		}
	}

	private static BufferedImage normalize(BufferedImage src) {
		if (src == null || src.getWidth() < 64) return null;
		int k = src.getWidth() / 64;
		BufferedImage out = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 64 && y * k < src.getHeight(); y++) for (int x = 0; x < 64; x++) out.setRGB(x, y, src.getRGB(x * k, y * k));
		if (src.getHeight() / k < 64) {
			out.getGraphics().drawImage(out.getSubimage(40, 16, 16, 16), 32, 48, null);
		}
		return out;
	}
}
