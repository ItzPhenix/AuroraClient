package net.aurora.boost.gui;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.Timers;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class ToolsScreen extends PanelScreen {
	private String x = "";
	private String z = "";
	private boolean filled;

	public ToolsScreen(@Nullable Screen parent) {
		super(parent, "tools.title");
	}

	@Override
	protected int panelHeight() {
		return 176;
	}

	@Override
	protected void content() {
		AuroraConfig c = AuroraConfig.get();
		int third = (pw - 8) / 3;
		label(() -> Component.literal(Tr.get("timer.watch") + "  " + Timers.format(Timers.watchMillis(), true)), px, py + 2, Theme.TEXT);
		button(px, py + 14, third, Tr.get(Timers.watchRunning() ? "timer.pause" : "timer.start"), () -> {
			Timers.toggleWatch();
			rebuild();
		});
		button(px + third + 4, py + 14, third, Tr.get("timer.reset"), () -> {
			Timers.resetWatch();
			rebuild();
		});

		label(() -> Component.literal(Tr.get("timer.countdown") + "  " + (Timers.countdownLeft() < 0 ? "–" : Timers.format(Timers.countdownLeft() + 999, false))), px, py + 44, Theme.TEXT);
		box(px, py + 56, third, 3, String.valueOf(c.timerMinutes), v -> {
			try {
				c.timerMinutes = Math.max(1, Math.min(600, Integer.parseInt(v.trim())));
				AuroraConfig.markDirty();
			} catch (NumberFormatException ignored) {
			}
		});
		button(px + third + 4, py + 56, third, Tr.get("timer.start_min"), () -> Timers.startCountdown(c.timerMinutes));
		button(px + 2 * (third + 4), py + 56, third, Tr.get("timer.stop"), Timers::stopCountdown);

		label(Tr.get("nether.title"), px, py + 90, Theme.TEXT);
		if (!filled && minecraft.player != null) {
			x = String.valueOf(minecraft.player.getBlockX());
			z = String.valueOf(minecraft.player.getBlockZ());
			filled = true;
		}
		label("X", px, py + 107, Theme.TEXT_DIM);
		box(px + 10, py + 102, third, 9, x, v -> x = v);
		label("Z", px + third + 18, py + 107, Theme.TEXT_DIM);
		box(px + third + 28, py + 102, third, 9, z, v -> z = v);
		boolean nether = minecraft.level != null && minecraft.level.dimension().equals(Level.NETHER);
		label(() -> result("nether.to_nether", 1 / 8.0), px, py + 126, nether ? Theme.TEXT_DIM : Theme.CYAN);
		label(() -> result("nether.to_over", 8), px, py + 139, nether ? Theme.CYAN : Theme.TEXT_DIM);
	}

	private Component result(String key, double factor) {
		try {
			long rx = (long) Math.floor(Integer.parseInt(x.trim()) * factor);
			long rz = (long) Math.floor(Integer.parseInt(z.trim()) * factor);
			return Component.literal(Tr.get(key) + ":  X " + rx + "  Z " + rz);
		} catch (NumberFormatException e) {
			return Component.literal(Tr.get(key) + ":  –");
		}
	}
}
