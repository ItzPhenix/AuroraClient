package net.aurora.boost.gui;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;

public final class AuroraMenus {
	public static final Identifier PACK = Identifier.fromNamespaceAndPath(AuroraBoost.MOD_ID, "aurora_ui");

	private AuroraMenus() {
	}

	public static void register() {
		FabricLoader.getInstance().getModContainer(AuroraBoost.MOD_ID).ifPresent(c -> ResourceLoader.registerBuiltinPack(PACK, c, Component.literal("Aurora UI"), PackActivationType.DEFAULT_ENABLED));
	}

	public static Screen replace(Screen screen) {
		if (screen == null || !AuroraConfig.get().auroraMenus) return screen;
		if (screen.getClass() == TitleScreen.class) return new AuroraTitleScreen();
		if (screen.getClass() == PauseScreen.class && ((PauseScreen) screen).showsPauseMenu()) return new AuroraPauseScreen();
		return screen;
	}

	private static String packId(PackRepository repo) {
		for (String id : repo.getAvailableIds()) if (id.contains("aurora_ui")) return id;
		return null;
	}

	public static void syncPack(PackRepository repo) {
		try {
			String id = packId(repo);
			if (id == null) return;
			List<String> sel = new ArrayList<>(repo.getSelectedIds());
			boolean on = AuroraConfig.get().auroraMenus;
			if (on == sel.contains(id)) return;
			if (on) sel.add(id);
			else sel.remove(id);
			repo.setSelected(sel);
		} catch (RuntimeException e) {
			AuroraBoost.LOGGER.warn("Aurora-UI-Paket nicht abgeglichen: {}", e.toString());
		}
	}

	public static void setEnabled(boolean on) {
		AuroraConfig.get().auroraMenus = on;
		AuroraConfig.markDirty();
		Minecraft mc = Minecraft.getInstance();
		PackRepository repo = mc.getResourcePackRepository();
		String id = packId(repo);
		if (id == null) return;
		List<String> sel = new ArrayList<>(repo.getSelectedIds());
		boolean has = sel.contains(id);
		if (on == has) return;
		if (on) sel.add(id);
		else sel.remove(id);
		repo.setSelected(sel);
		mc.options.updateResourcePacks(repo);
	}
}
