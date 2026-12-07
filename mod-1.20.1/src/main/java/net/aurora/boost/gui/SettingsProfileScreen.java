package net.aurora.boost.gui;

import java.util.List;
import net.aurora.boost.feature.SettingsProfiles;
import net.aurora.boost.util.Tr;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.gfx.KeyEvent;
import net.aurora.boost.gfx.MouseButtonEvent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SettingsProfileScreen extends Screen {
	private static final int ROWS = 5;
	private final Screen parent;
	private EditBox name;
	private List<SettingsProfiles.Entry> entries = List.of();
	private int offset;
	private String status = "";
	private String keepName;

	public SettingsProfileScreen(Screen parent) {
		super(Component.literal(net.aurora.boost.util.Tr.get("sp.title")));
		this.parent = parent;
	}

	@Override
	protected void init() {
		entries = SettingsProfiles.library(minecraft);
		offset = Math.max(0, Math.min(offset, Math.max(0, entries.size() - ROWS)));
		int pw = Math.min(320, width - 20);
		int x = (width - pw) / 2;
		int y = height / 2 - 100;
		name = new EditBox(font, x, y + 28, pw - 94, 20, Component.literal(""));
		name.setMaxLength(40);
		name.setHint(Component.literal(Tr.get("sp.name_hint")));
		name.setValue(keepName != null ? keepName : minecraft.gameDirectory.toPath().getFileName().toString());
		addRenderableWidget(name);
		addRenderableWidget(Button.builder(Component.literal(Tr.get("sp.save")), b -> save()).bounds(x + pw - 90, y + 28, 90, 20).build());
		for (int i = 0; i < ROWS && offset + i < entries.size(); i++) {
			SettingsProfiles.Entry e = entries.get(offset + i);
			int ry = y + 76 + i * 24;
			addRenderableWidget(Button.builder(Component.literal(Tr.get("sp.import")), b -> {
				SettingsProfiles.schedule(minecraft, e);
				status = Tr.get("sp.scheduled");
				rebuildWidgets();
			}).bounds(x + pw - 100, ry, 78, 20).build());
			addRenderableWidget(Button.builder(Component.literal("✕"), b -> {
				SettingsProfiles.delete(e);
				rebuildWidgets();
			}).bounds(x + pw - 20, ry, 20, 20).build());
		}
		int by = y + 76 + ROWS * 24 + 6;
		if (SettingsProfiles.pending()) {
			addRenderableWidget(Button.builder(Component.literal(Tr.get("sp.quit")), b -> minecraft.stop()).bounds(x, by, pw / 2 - 2, 20).build());
			addRenderableWidget(Button.builder(Component.literal(Tr.get("sp.back")), b -> onClose()).bounds(x + pw / 2 + 2, by, pw / 2 - 2, 20).build());
		} else {
			addRenderableWidget(Button.builder(Component.literal(Tr.get("sp.back")), b -> onClose()).bounds(x, by, pw, 20).build());
		}
	}

	private void save() {
		String n = name.getValue().trim();
		if (n.isEmpty()) {
			status = "§c" + Tr.get("sp.need_name");
			return;
		}
		keepName = n;
		try {
			int c = SettingsProfiles.save(minecraft, n);
			status = "§a" + Tr.get("sp.saved", n, String.valueOf(c));
		} catch (Exception ex) {
			status = "§c" + ex.getMessage();
		}
		rebuildWidgets();
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sy) {
		if (sy != 0 && entries.size() > ROWS) {
			offset = Math.max(0, Math.min(entries.size() - ROWS, offset - (int) Math.signum(sy)));
			rebuildWidgets();
			return true;
		}
		return super.mouseScrolled(mx, my, sy);
	}

	@Override
	public void onClose() {
		net.aurora.boost.compat.Compat.setScreen(minecraft, parent);
	}

	@Override
	public void render(net.minecraft.client.gui.GuiGraphics gg, int mx, int my, float a) {
		GuiGraphicsExtractor g = new GuiGraphicsExtractor(gg);
		g.fill(0, 0, width, height, 0xB0070914);
		int pw = Math.min(320, width - 20);
		int x = (width - pw) / 2;
		int y = height / 2 - 100;
		g.fill(x - 10, y - 12, x + pw + 10, y + 76 + ROWS * 24 + 40, 0xF0101326);
		g.fill(x - 10, y - 12, x + pw + 10, y - 10, 0xFF22D3EE);
		g.text(font, Tr.get("sp.title"), x, y - 2, 0xFFFFFFFF, true);
		g.text(font, Tr.get("sp.export"), x, y + 16, 0xFF9A9AB0, false);
		g.text(font, Tr.get("sp.library") + (entries.size() > ROWS ? "  (" + Tr.get("sp.scroll") + ")" : ""), x, y + 62, 0xFF9A9AB0, false);
		if (entries.isEmpty()) g.text(font, Tr.get("sp.empty"), x, y + 82, 0xFF7A7A90, false);
		for (int i = 0; i < ROWS && offset + i < entries.size(); i++) {
			SettingsProfiles.Entry e = entries.get(offset + i);
			String t = font.plainSubstrByWidth(e.title(), pw - 112);
			g.text(font, t, x, y + 76 + i * 24 + 2, 0xFFFFFFFF, false);
			g.text(font, "MC " + e.mc() + " · " + e.files(), x, y + 76 + i * 24 + 12, 0xFF7A7A90, false);
		}
		if (!status.isEmpty()) g.text(font, font.plainSubstrByWidth(status, pw), x, y + 76 + ROWS * 24 + 30, 0xFFFFFFFF, false);
		super.render(gg, mx, my, a);
	}
}
