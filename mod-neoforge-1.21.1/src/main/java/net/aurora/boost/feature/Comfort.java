package net.aurora.boost.feature;

import java.io.File;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.util.Tr;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class Comfort {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final TextColor ACCENT = TextColor.fromRgb(0x22D3EE);
	private static boolean deathHandled;

	private Comfort() {
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null) {
			deathHandled = false;
			return;
		}
		boolean dead = mc.player.isDeadOrDying();
		if (dead && !deathHandled) {
			deathHandled = true;
			if (AuroraConfig.get().deathCoordinates) announceDeath(mc);
		} else if (!dead) {
			deathHandled = false;
		}
	}

	private static void announceDeath(Minecraft mc) {
		BlockPos p = mc.player.blockPosition();
		if (AuroraConfig.get().deathWaypoint) net.aurora.boost.map.Waypoints.addDeath(mc, Tr.get("wp.death"), p.getX(), p.getY(), p.getZ());
		String coords = p.getX() + " " + p.getY() + " " + p.getZ();
		String dim = mc.level != null ? mc.level.dimension().location().toString() : "?";
		MutableComponent msg = Component.literal("✦ ").withStyle(s -> s.withColor(0x8B5CF6))
			.append(Component.literal(Tr.get("chat.death") + " ").withStyle(ChatFormatting.GRAY))
			.append(Component.literal(coords).withStyle(Style.EMPTY.withColor(ACCENT).withUnderlined(true)
				.withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, coords))
				.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(Tr.get("chat.copy"))))))
			.append(Component.literal(" (" + dim + ")").withStyle(ChatFormatting.DARK_GRAY));
		net.aurora.boost.compat.Compat.chat(mc).addMessage(msg);
	}

	public static Component decorate(Component message) {
		AuroraConfig cfg = AuroraConfig.get();
		Component result = ChatAlerts.decorate(message);
		if (message.getContents() instanceof TranslatableContents shot && "screenshot.success".equals(shot.getKey()) && shot.getArgs().length > 0) {
			Object a0 = shot.getArgs()[0];
			ScreenshotToast.push(a0 instanceof Component c ? c.getString() : String.valueOf(a0));
		}
		if (cfg.screenshotHint && message.getContents() instanceof TranslatableContents tc && "screenshot.success".equals(tc.getKey())) {
			File dir = new File(Minecraft.getInstance().gameDirectory, "screenshots");
			result = result.copy().append(Component.literal("  [" + Tr.get("chat.open_folder") + "]")
				.withStyle(Style.EMPTY.withColor(ACCENT).withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, dir.getAbsolutePath()))));
		}
		if (cfg.chatTimestamps) {
			result = Component.literal("[" + LocalTime.now().format(TIME) + "] ").withStyle(ChatFormatting.DARK_GRAY).append(result);
		}
		return result;
	}
}
