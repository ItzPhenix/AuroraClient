package net.aurora.boost.feature;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.social.Social;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.sounds.SoundEvents;

public final class ChatAlerts {
	private static final int SENDER_AREA = 48;
	private static long lastSound;

	private ChatAlerts() {
	}

	public static void init() {
		ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, time) -> !blocked(message.getString()));
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> overlay || !blocked(message.getString()));
	}

	public static List<String> words(String list) {
		List<String> out = new ArrayList<>();
		for (String w : list.split(",")) {
			String s = w.trim().toLowerCase(Locale.ROOT);
			if (!s.isEmpty()) out.add(s);
		}
		return out;
	}

	public static boolean blocked(String text) {
		String t = text.toLowerCase(Locale.ROOT);
		for (String w : words(AuroraConfig.get().chatBlockWords)) if (t.contains(w)) return true;
		return false;
	}

	private static int word(String text, String word, int from) {
		for (int i = text.indexOf(word, from); i >= 0; i = text.indexOf(word, i + 1)) {
			boolean left = i == 0 || !nameChar(text.charAt(i - 1));
			boolean right = i + word.length() >= text.length() || !nameChar(text.charAt(i + word.length()));
			if (left && right) return i;
		}
		return -1;
	}

	private static boolean nameChar(char c) {
		return Character.isLetterOrDigit(c) || c == '_';
	}

	private static boolean sender(String after) {
		return after.startsWith(">") || after.startsWith(":") || after.startsWith(" >") || after.startsWith(" »") || after.startsWith(" :");
	}

	private static boolean announcement(Component message) {
		if (!(message.getContents() instanceof TranslatableContents t)) return false;
		String k = t.getKey();
		return k.startsWith("chat.type.advancement") || k.startsWith("chat.type.admin") || k.startsWith("death.") || k.startsWith("multiplayer.player.") || k.startsWith("commands.");
	}

	public static boolean mentions(String text, String self) {
		String t = text.toLowerCase(Locale.ROOT);
		String me = self.toLowerCase(Locale.ROOT);
		if (t.contains("[aurora]")) return false;
		int first = word(t, me, 0);
		boolean own = false;
		if (first >= 0 && first < SENDER_AREA) {
			int end = first + me.length();
			String after = t.substring(end, Math.min(t.length(), end + 3));
			own = sender(after);
		}
		if (own) return false;
		if (first >= 0) return true;
		for (String w : words(AuroraConfig.get().mentionKeywords)) if (t.contains(w)) return true;
		return false;
	}

	public static Component decorate(Component message) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return message;
		AuroraConfig c = AuroraConfig.get();
		String self = mc.getUser().getName();
		boolean hit = c.mentionAlert && !announcement(message) && mentions(message.getString(), self);
		Component out = plusName(message);
		if (!hit) return out;
		long now = System.currentTimeMillis();
		if (c.mentionSound && now - lastSound > 1500) {
			lastSound = now;
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), 1.2F, 1.0F));
		}
		return Component.literal("▌ ").withStyle(s -> s.withColor(0xFACC15).withBold(true)).append(out);
	}

	private static Component plusName(Component message) {
		if (!AuroraConfig.get().showAuroraBadge) return message;
		String plain = message.getString();
		if (plain.contains("[Aurora]")) return message;
		String found = null;
		int at = SENDER_AREA;
		for (String n : Social.plusNames()) {
			int i = word(plain, n, 0);
			if (i >= 0 && i < at && sender(plain.substring(i + n.length(), Math.min(plain.length(), i + n.length() + 3)))) {
				at = i;
				found = n;
			}
		}
		if (found == null) return message;
		var cos = Cosmetics.of(found, Social.selfName());
		MutableComponent out = Component.empty();
		int[] pos = {0};
		int start = at, end = at + found.length();
		boolean[] done = {false};
		String name = found;
		message.visit((FormattedText.StyledContentConsumer<Boolean>) (style, text) -> {
			int a = pos[0], b = a + text.length();
			pos[0] = b;
			if (b <= start || a >= end) {
				out.append(Component.literal(text).setStyle(style));
				return Optional.empty();
			}
			if (a < start) out.append(Component.literal(text.substring(0, start - a)).setStyle(style));
			if (!done[0]) {
				done[0] = true;
				MutableComponent deco = Component.empty().setStyle(style);
				if (cos.extra().star()) deco.append(Social.star());
				if (!cos.title().isEmpty()) deco.append(Social.badge(cos.title())).append(Component.literal(" "));
				deco.append(Social.styled(Component.literal(name), cos));
				out.append(deco);
			}
			if (b > end) out.append(Component.literal(text.substring(end - a)).setStyle(style));
			return Optional.empty();
		}, Style.EMPTY);
		return out;
	}
}
