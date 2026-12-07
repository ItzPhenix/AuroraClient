package net.aurora.boost.skin;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import net.aurora.boost.AuroraBoost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

public final class LocalSkin {
	private static final Identifier ID = Identifier.fromNamespaceAndPath(AuroraBoost.MOD_ID, "local_skin");
	private static DynamicTexture texture;
	private static boolean failed;

	private LocalSkin() {
	}

	public static PlayerSkin apply(PlayerSkin original, String playerName) {
		String file = System.getProperty("aurora.skin");
		if (file == null || file.isBlank() || failed) return original;
		Minecraft mc = Minecraft.getInstance();
		if (mc.getUser() == null || !mc.getUser().getName().equalsIgnoreCase(playerName)) return original;
		try {
			if (texture == null || mc.getTextureManager().getTexture(ID) != texture) {
				Path p = Path.of(file);
				if (!Files.exists(p)) return original;
				try (InputStream in = Files.newInputStream(p)) {
					NativeImage img = NativeImage.read(in);
					if (img.getWidth() != 64 || (img.getHeight() != 64)) {
						failed = true;
						AuroraBoost.LOGGER.warn("Skin hat nicht 64x64: {}x{}", img.getWidth(), img.getHeight());
						return original;
					}
					texture = new DynamicTexture(() -> "aurora_local_skin", img);
					mc.getTextureManager().register(ID, texture);
				}
			}
			boolean slim = "slim".equalsIgnoreCase(System.getProperty("aurora.skinModel", "classic"));
			return new PlayerSkin(new ClientAsset.ResourceTexture(ID, ID), original.cape(), original.elytra(), slim ? PlayerModelType.SLIM : PlayerModelType.WIDE, false);
		} catch (Exception e) {
			failed = true;
			AuroraBoost.LOGGER.warn("Eigener Skin nicht ladbar: {}", e.toString());
			return original;
		}
	}
}
