package net.aurora.boost.gui;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import net.aurora.boost.social.Social;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

public final class ChatScreen extends AuroraBaseScreen {
	private final @Nullable Screen parent;
	private final String with;
	private EditBox input;
	private int version = -1;
	private String draft = "";

	public ChatScreen(@Nullable Screen parent, String with) {
		super(Component.literal("Chat " + with));
		this.parent = parent;
		this.with = with;
	}

	public String with() {
		return with;
	}

	@Override
	protected void init() {
		Social.requestHistory(with);
		Social.markRead(with);
		int pw = Math.min(380, width - 20);
		int x = (width - pw) / 2;
		input = Ui.editBox(font, x, height - 52, pw - 56, 20);
		input.setMaxLength(500);
		input.setHint(Component.literal(Tr.get("chat.hint")));
		input.setValue(draft);
		addRenderableWidget(input);
		setInitialFocus(input);
		addRenderableWidget(Ui.button(Component.literal(Tr.get("chat.send")), b -> send()).bounds(x + pw - 52, height - 52, 52, 20).build());
		addRenderableWidget(Ui.button(Component.literal(Tr.get("friends.close")), b -> onClose()).bounds((width - 100) / 2, height - 26, 100, 20).build());
	}

	private void send() {
		String t = input.getValue().trim();
		if (t.isEmpty()) return;
		Social.sendDm(with, t);
		input.setValue("");
		draft = "";
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if ((event.key() == 257 || event.key() == 335) && input.isFocused()) {
			send();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		draft = "";
		Social.markRead(with);
		net.aurora.boost.compat.Compat.setScreen(minecraft, parent);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		if (version != Social.version()) {
			version = Social.version();
			Social.markRead(with);
		}
		net.aurora.boost.util.Draw.backdrop(g, width, height, 0xE60B0D18);
		int pw = Math.min(380, width - 20);
		int x = (width - pw) / 2;
		net.aurora.boost.util.Draw.panel(g, x - 8, 8, x + pw + 8, height - 58, 0xAA14172B, net.aurora.boost.util.Theme.VIOLET);
		g.text(font, "Chat · " + with, x, 16, net.aurora.boost.util.Theme.TEXT, true);

		SimpleDateFormat fmt = new SimpleDateFormat("HH:mm");
		List<Social.Message> msgs = Social.chat(with);
		List<Object[]> lines = new ArrayList<>();
		for (Social.Message m : msgs) {
			boolean mine = m.from().equalsIgnoreCase(Social.selfName());
			String head = fmt.format(new Date(m.ts())) + " " + (mine ? Tr.get("chat.you") : m.from()) + ": ";
			List<FormattedCharSequence> parts = font.split(Component.literal(head + m.text()), pw - 4);
			for (int i = 0; i < parts.size(); i++) lines.add(new Object[] {parts.get(i), mine ? 0xFFC4B5FD : 0xFFFFFFFF});
		}
		int y = height - 66;
		int top = 24;
		for (int i = lines.size() - 1; i >= 0 && y >= top; i--, y -= 10) {
			g.text(font, (FormattedCharSequence) lines.get(i)[0], x, y, (Integer) lines.get(i)[1], false);
		}
		if (msgs.isEmpty()) g.text(font, "§7" + Tr.get("chat.empty"), x, 30, net.aurora.boost.util.Theme.TEXT, false);
		super.extractRenderState(g, mx, my, a);
	}
}
