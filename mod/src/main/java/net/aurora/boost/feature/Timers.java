package net.aurora.boost.feature;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public final class Timers {
	private static long watchStart = -1;
	private static long watchSum;
	private static long countdownEnd = -1;
	private static int rings;
	private static long nextRing;

	private Timers() {
	}

	public static boolean watchRunning() {
		return watchStart >= 0;
	}

	public static long watchMillis() {
		return watchSum + (watchStart >= 0 ? System.currentTimeMillis() - watchStart : 0);
	}

	public static void toggleWatch() {
		if (watchStart >= 0) {
			watchSum += System.currentTimeMillis() - watchStart;
			watchStart = -1;
		} else {
			watchStart = System.currentTimeMillis();
		}
	}

	public static void resetWatch() {
		watchStart = -1;
		watchSum = 0;
	}

	public static long countdownLeft() {
		return countdownEnd < 0 ? -1 : Math.max(0, countdownEnd - System.currentTimeMillis());
	}

	public static void startCountdown(int minutes) {
		countdownEnd = System.currentTimeMillis() + minutes * 60_000L;
		rings = 0;
	}

	public static void stopCountdown() {
		countdownEnd = -1;
		rings = 0;
	}

	public static String format(long ms, boolean tenths) {
		long s = ms / 1000;
		String base = s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%02d:%02d", s / 60, s % 60);
		return tenths ? base + "." + ms / 100 % 10 : base;
	}

	public static void tick(Minecraft mc) {
		long now = System.currentTimeMillis();
		if (countdownEnd >= 0 && now >= countdownEnd) {
			countdownEnd = -1;
			rings = 4;
			nextRing = now;
			if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§b[Aurora] §e" + Tr.get("timer.done")));
		}
		if (rings > 0 && now >= nextRing) {
			rings--;
			nextRing = now + 450;
			if (AuroraConfig.get().timerSound) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), 1.0F, 1.0F));
		}
	}
}
