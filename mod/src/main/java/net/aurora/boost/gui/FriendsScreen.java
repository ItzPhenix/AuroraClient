package net.aurora.boost.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.aurora.boost.social.Social;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public final class FriendsScreen extends AuroraBaseScreen {
	private final @Nullable Screen parent;
	private int version = -1;
	private EditBox addBox;
	private String addText = "";
	private int top;
	private final List<int[]> dots = new ArrayList<>();
	private final List<String[]> lines = new ArrayList<>();

	public FriendsScreen(@Nullable Screen parent) {
		super(Component.literal(net.aurora.boost.util.Tr.get("title.friends")));
		this.parent = parent;
	}

	@Override
	protected void init() {
		rebuild();
	}

	private void rebuild() {
		version = Social.version();
		if (addBox != null) addText = addBox.getValue();
		clearWidgets();
		dots.clear();
		lines.clear();
		int pw = Math.min(360, width - 20);
		int x = (width - pw) / 2;
		int y = 28;
		top = y;
		addBox = Ui.editBox(font, x, y + 14, pw - 96, 20);
		addBox.setMaxLength(16);
		addBox.setHint(Component.literal(Tr.get("friends.name_hint")));
		addBox.setValue(addText);
		addRenderableWidget(addBox);
		addRenderableWidget(Ui.button(Component.literal(Tr.get("friends.send")), b -> {
			String n = addBox.getValue().trim();
			if (!n.isEmpty()) {
				Social.friendOp("add", n);
				addBox.setValue("");
				addText = "";
			}
		}).bounds(x + pw - 92, y + 14, 92, 20).build());
		y += 44;

		int rowH = 24;
		int maxRows = Math.max(2, (height - y - 34) / rowH);
		int rows = 0;
		for (String n : Social.incoming()) {
			if (rows >= maxRows) break;
			lines.add(new String[] {String.valueOf(x), String.valueOf(y + 6), "§e+ " + n + " §7" + Tr.get("friends.wants")});
			addRenderableWidget(Ui.button(Component.literal("✔"), b -> Social.friendOp("accept", n)).bounds(x + pw - 52, y, 24, 20).build());
			addRenderableWidget(Ui.button(Component.literal("✖"), b -> Social.friendOp("decline", n)).bounds(x + pw - 24, y, 24, 20).build());
			y += rowH;
			rows++;
		}
		List<Social.Friend> list = new ArrayList<>(Social.friends());
		list.sort(Comparator.comparing((Social.Friend f) -> !f.hosting()).thenComparing(f -> !f.online()).thenComparing(Social.Friend::name, String.CASE_INSENSITIVE_ORDER));
		if (list.isEmpty() && rows == 0) lines.add(new String[] {String.valueOf(x), String.valueOf(y + 6), "§7" + Tr.get("friends.none_short")});
		int shown = 0;
		for (Social.Friend f : list) {
			if (rows >= maxRows) break;
			int color = f.hosting() ? 0x22D3EE : f.online() ? 0x7EE787 : 0x6B7090;
			dots.add(new int[] {x + 2, y + 8, color});
			String activity = f.hosting() ? Tr.get("friends.hosting", f.world(), f.players(), f.max())
				: f.ingame() ? (f.server() != null ? Tr.get("friends.on", f.server()) : Tr.get("friends.ingame"))
				: f.online() ? Tr.get("friends.launcher") : Tr.get("friends.offline");
			lines.add(new String[] {String.valueOf(x + 12), String.valueOf(y + 2), "§f" + Tr.ellipsize(font, f.name(), pw - 200)});
			lines.add(new String[] {String.valueOf(x + 12), String.valueOf(y + 12), "§7" + Tr.ellipsize(font, activity, pw - 200)});
			int bx = x + pw - 24;
			addRenderableWidget(Ui.button(Component.literal("✖"), b -> Social.friendOp("remove", f.name())).bounds(bx, y, 24, 20).build());
			addRenderableWidget(Ui.button(Component.literal(Tr.get("friends.chat") + (f.unread() > 0 ? " §e" + f.unread() : "")), b -> net.aurora.boost.compat.Compat.setScreen(minecraft, new ChatScreen(this, f.name()))).bounds(bx - 132, y, 62, 20).build());
			if (f.hosting()) {
				addRenderableWidget(Ui.button(Component.literal(Tr.get("friends.join")), b -> Social.join(minecraft, f.name(), this)).bounds(bx - 66, y, 62, 20).build());
			} else if (f.ingame() && f.server() != null) {
				addRenderableWidget(Ui.button(Component.literal(Tr.get("friends.join")), b -> Social.joinServer(minecraft, f.server(), this)).bounds(bx - 66, y, 62, 20).build());
			}
			y += rowH;
			rows++;
			shown++;
		}
		if (list.size() > shown) lines.add(new String[] {String.valueOf(x), String.valueOf(y + 4), "§7+ " + (list.size() - shown)});
		addRenderableWidget(Ui.button(Component.literal(Tr.get("friends.close")), b -> onClose()).bounds((width - 120) / 2, height - 26, 120, 20).build());
	}

	@Override
	public void onClose() {
		net.aurora.boost.compat.Compat.setScreen(minecraft, parent);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		if (version != Social.version()) rebuild();
		net.aurora.boost.util.Draw.backdrop(g, width, height, 0xE60B0D18);
		int pw = Math.min(360, width - 20);
		int x = (width - pw) / 2;
		net.aurora.boost.util.Draw.panel(g, x - 8, 8, x + pw + 8, height - 34, 0xAA14172B, net.aurora.boost.util.Theme.VIOLET);
		g.text(font, net.aurora.boost.util.Tr.get("title.friends"), x, 16, net.aurora.boost.util.Theme.TEXT, true);
		String st = "● " + (Social.online() ? Tr.get("social.status.online") : Tr.get("social.status.offline"));
		g.text(font, st, x + pw - font.width(st), 16, Social.online() ? 0xFF7EE787 : 0xFF8A8FB0, false);
		for (int[] d : dots) net.aurora.boost.util.Draw.dot(g, d[0], d[1], d[0] + 5, d[1] + 5, 0xFF000000 | d[2]);
		for (String[] l : lines) g.text(font, l[2], Integer.parseInt(l[0]), Integer.parseInt(l[1]), net.aurora.boost.util.Theme.TEXT, false);
		super.extractRenderState(g, mx, my, a);
	}
}
