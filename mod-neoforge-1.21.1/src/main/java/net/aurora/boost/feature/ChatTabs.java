package net.aurora.boost.feature;

import java.util.Locale;
import java.util.regex.Pattern;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

public final class ChatTabs {
	private ChatTabs() {
	}

	public enum Tab {
		ALL, PLAYERS, PRIVATE, PARTY, SERVER
	}

	private static final Pattern PLAYER = Pattern.compile("^(\\[[^\\]]{1,24}\\]\\s*)*<?([A-Za-z0-9_]{3,16})>?\\s*[:>»]");
	private static final Pattern PRIVATE = Pattern.compile("(?i)(whispers to you|flüstert dir|^\\[?from\\b|^\\[?von\\b|->\\s*(me|mir)\\b|\\(msg\\)|^\\[?msg\\b|^\\[?pm\\b|whispers to)");
	private static final Pattern PARTY = Pattern.compile("(?i)^(\\[?party\\]?\\s*[>:»]|party\\s*>|\\[p\\]|p\\s*>|\\[team\\]|team\\s*>)");
	public static final String HEAD_CHAR = "\uE0A0";
	public static final String HEAD_TAG = "aurora_head:";
	public static final ResourceLocation HEAD_FONT = ResourceLocation.fromNamespaceAndPath("aurora_boost", "chathead");
	public static Tab tab = Tab.ALL;
	public static String query = "";
	public static boolean searching;

	public static boolean active() {
		return tab != Tab.ALL || (searching && !query.isBlank());
	}

	public static boolean accept(GuiMessage m) {
		if (!AuroraConfig.get().chatTabs) return true;
		if (!active()) return true;
		String s = m.content().getString();
		if (searching && !query.isBlank() && !s.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) return false;
		return switch (tab) {
			case ALL -> true;
			case PRIVATE -> PRIVATE.matcher(s).find();
			case PARTY -> PARTY.matcher(s).find();
			case PLAYERS -> PLAYER.matcher(s).find() && !PRIVATE.matcher(s).find();
			case SERVER -> !PLAYER.matcher(s).find() && !PRIVATE.matcher(s).find() && !PARTY.matcher(s).find();
		};
	}

	public static Component withHead(Component message) {
		if (!AuroraConfig.get().chatHeads) return message;
		Minecraft mc = Minecraft.getInstance();
		if (mc.getConnection() == null) return message;
		String s = message.getString();
		var m = PLAYER.matcher(s);
		if (!m.find()) return message;
		String name = m.group(2);
		PlayerInfo info = mc.getConnection().getPlayerInfo(name);
		if (info == null) return message;
		Component head = Component.literal(HEAD_CHAR).withStyle(Style.EMPTY.withFont(HEAD_FONT).withInsertion(HEAD_TAG + info.getProfile().getId()));
		return Component.empty().append(head).append(Component.literal(" ")).append(message);
	}
}
