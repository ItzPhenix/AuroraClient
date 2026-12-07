package net.aurora.boost.gui;

import java.util.List;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.Notes;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.HudManager;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import org.jspecify.annotations.Nullable;

public final class NotesScreen extends PanelScreen {
	private static final int ROWS = 7;
	private int page;
	private String draft = "";
	private EditBox input;

	public NotesScreen(@Nullable Screen parent) {
		super(parent, "notes.title");
	}

	@Override
	protected int panelHeight() {
		return ROWS * 20 + 54;
	}

	@Override
	protected void content() {
		List<Notes.Note> list = Notes.here(minecraft);
		input = box(px, py, pw - 64, 120, draft, v -> draft = v);
		button(px + pw - 60, py, 60, Tr.get("notes.add"), this::add);
		setInitialFocus(input);
		int rows = Math.max(1, Math.min(ROWS, (ph - 54) / 20));
		int pages = Math.max(1, (list.size() + rows - 1) / rows);
		page = Math.max(0, Math.min(page, pages - 1));
		if (list.isEmpty()) label(Tr.get("notes.empty"), px, py + 30, Theme.TEXT_DIM);
		for (int i = 0; i < rows && page * rows + i < list.size(); i++) {
			Notes.Note n = list.get(page * rows + i);
			int y = py + 24 + i * 20;
			button(px, y, 20, n.done ? "✔" : "", () -> {
				Notes.toggle(n);
				rebuild();
			});
			label(Tr.ellipsize(font, n.text, pw - 52), px + 26, y + 5, n.done ? Theme.TEXT_DIM : Theme.TEXT);
			button(px + pw - 20, y, 20, "x", () -> {
				Notes.remove(minecraft, n);
				rebuild();
			});
		}
		int by = py + ph - 20;
		HudElement todo = HudManager.ELEMENTS.stream().filter(e -> "todo".equals(e.id)).findFirst().orElseThrow();
		button(px, by, 110, Tr.get(todo.config().enabled ? "notes.unpin" : "notes.pin"), () -> {
			todo.config().enabled = !todo.config().enabled;
			AuroraConfig.markDirty();
			rebuild();
		});
		if (pages > 1) {
			button(px + 116, by, 20, "<", () -> {
				page--;
				rebuild();
			});
			label((page + 1) + "/" + pages, px + 142, by + 5, Theme.TEXT_DIM);
			button(px + 168, by, 20, ">", () -> {
				page++;
				rebuild();
			});
		}
	}

	private void add() {
		if (draft.isBlank()) return;
		Notes.add(minecraft, draft);
		draft = "";
		page = Integer.MAX_VALUE;
		rebuild();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (getFocused() == input && (event.key() == 257 || event.key() == 335)) {
			add();
			return true;
		}
		return super.keyPressed(event);
	}
}
