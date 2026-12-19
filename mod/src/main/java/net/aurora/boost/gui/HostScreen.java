package net.aurora.boost.gui;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.aurora.boost.social.Social;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

public class HostScreen extends PanelScreen {
	private final Set<String> picked = new LinkedHashSet<>();
	private final boolean editing = Social.hosting();
	private String shown = "";
	private String error;
	private int page;
	private Button confirm;

	public HostScreen(@Nullable Screen parent) {
		super(parent, "host.pick.title");
		if (editing) for (Social.Friend f : Social.friends()) if (Social.allowed(f.name())) picked.add(key(f.name()));
	}

	private static String key(String name) {
		return name.toLowerCase(Locale.ROOT);
	}

	private static String signature() {
		StringBuilder b = new StringBuilder();
		for (Social.Friend f : Social.friends()) b.append(f.name()).append(f.online() ? '+' : '-');
		return b.toString();
	}

	private int perPage() {
		return Math.max(2, Math.min(8, (height - 36 - 72) / 20));
	}

	@Override
	protected int panelHeight() {
		int n = Social.friends().size();
		return (n > perPage() ? 72 : 48) + Math.max(1, Math.min(perPage(), n)) * 20;
	}

	@Override
	protected String closeLabel() {
		return Tr.get("panel.cancel");
	}

	@Override
	protected void content() {
		shown = signature();
		List<Social.Friend> friends = Social.friends();
		label(() -> Component.literal(error != null ? error : Tr.get("host.pick.hint")), px, py, Theme.TEXT_DIM);
		int per = perPage();
		int pages = Math.max(1, (friends.size() + per - 1) / per);
		page = Math.max(0, Math.min(page, pages - 1));
		int y = py + 16;
		if (friends.isEmpty()) label(Tr.get("host.pick.none"), px, y + 4, Theme.TEXT);
		for (int i = page * per; i < Math.min(friends.size(), (page + 1) * per); i++) {
			Social.Friend f = friends.get(i);
			button(px, y, pw, f.online() ? f.name() : Tr.get("host.pick.offline", f.name()), () -> {
				if (!picked.remove(key(f.name()))) picked.add(key(f.name()));
				error = null;
				update();
			});
			y += 20;
		}
		if (pages > 1) {
			button(px, py + ph - 42, 24, "<", () -> turn(-1));
			button(px + 28, py + ph - 42, 24, ">", () -> turn(1));
			label(Tr.get("host.pick.page", page + 1, pages), px + 60, py + ph - 37, Theme.TEXT_DIM);
		}
		confirm = Ui.button(Component.literal(""), b -> confirm()).bounds(px, py + ph - 20, pw - 98, 20).build();
		addRenderableWidget(confirm);
		update();
	}

	private void turn(int step) {
		page += step;
		rebuild();
	}

	private List<String> selection() {
		return Social.friends().stream().map(Social.Friend::name).filter(n -> picked.contains(key(n))).toList();
	}

	private void update() {
		int n = selection().size();
		confirm.setMessage(Component.literal(Tr.get(editing ? "host.pick.apply" : "host.pick.open", n)));
		confirm.active = editing || n > 0;
	}

	private void confirm() {
		if (editing) {
			Social.setAllowed(selection());
		} else {
			error = Social.startHosting(minecraft, selection());
			if (error != null) return;
		}
		onClose();
	}

	@Override
	public void tick() {
		super.tick();
		if (editing && !Social.hosting()) onClose();
		else if (!shown.equals(signature())) rebuild();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		super.extractRenderState(g, mx, my, a);
		List<Social.Friend> friends = Social.friends();
		if (!shown.equals(signature())) return;
		int per = perPage();
		int y = py + 16;
		for (int i = page * per; i < Math.min(friends.size(), (page + 1) * per); i++) {
			boolean on = picked.contains(key(friends.get(i).name()));
			Draw.border(g, px + 5, y + 4, px + 15, y + 14, on ? Theme.VIOLET | 0xFF000000 : Theme.ink(0x90));
			if (on) Draw.rounded(g, px + 7, y + 6, px + 13, y + 12, Theme.VIOLET | 0xFF000000);
			y += 20;
		}
	}
}
