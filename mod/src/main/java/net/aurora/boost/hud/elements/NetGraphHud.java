package net.aurora.boost.hud.elements;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;

public final class NetGraphHud extends HudElement {
	private static final int N = 120;
	private static final int W = 124, ROW = 21;
	private final int[] fps = new int[N];
	private final int[] ping = new int[N];
	private int head;
	private int count;
	private long last;
	private boolean hasPing;

	public NetGraphHud() {
		super("netgraph", false, HudAnchor.TOP_LEFT, 4, 130);
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		long now = System.currentTimeMillis();
		hasPing = mc.player != null && mc.getConnection() != null && !mc.isLocalServer();
		if (preview && mc.player == null) {
			for (int i = 0; i < N; i++) { fps[i] = 110 + (int) (25 * Math.sin(i * 0.21)); ping[i] = 40 + (int) (12 * Math.sin(i * 0.13)); }
			count = N;
			hasPing = true;
			return true;
		}
		if (now - last >= 500) {
			last = now;
			fps[head] = mc.getFps();
			int p = 0;
			if (hasPing) {
				PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
				p = info != null ? info.getLatency() : 0;
			}
			ping[head] = p;
			head = (head + 1) % N;
			count = Math.min(N, count + 1);
		}
		return true;
	}

	@Override
	public int width() {
		return W;
	}

	@Override
	public int height() {
		return (hasPing ? 2 : 1) * ROW + 4;
	}

	private int at(int[] a, int k) {
		return a[Math.floorMod(head - count + k, N)];
	}

	private void graph(GuiGraphicsExtractor g, int y, int[] a, String label, String unit, int color, boolean lowGood) {
		boolean shadow = AuroraConfig.get().hudTextShadow;
		int cur = count > 0 ? at(a, count - 1) : 0;
		int max = 1;
		for (int k = 0; k < count; k++) max = Math.max(max, at(a, k));
		max = Math.max(max, lowGood ? 100 : 60);
		g.text(Fonts.hud(), label, 6, y, Theme.TEXT_DIM, shadow);
		String v = cur + unit;
		g.text(Fonts.hud(), v, W - 5 - Fonts.hud().width(v), y, color, shadow);
		int gx = 6, gy = y + 9, gw = W - 12, gh = 9;
		g.fill(gx, gy + gh, gx + gw, gy + gh + 1, Theme.ink(0x30));
		int n = Math.min(count, gw);
		for (int i = 0; i < n; i++) {
			int val = at(a, count - n + i);
			int h = Math.max(1, Math.round(val / (float) max * gh));
			int x = gx + gw - n + i;
			g.fill(x, gy + gh - h, x + 1, gy + gh, Theme.withAlpha(color, 0.45F));
			g.fill(x, gy + gh - h, x + 1, gy + gh - h + 1, color);
		}
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		TextHudElement.background(g, width(), height());
		int f = count > 0 ? at(fps, count - 1) : 0;
		graph(g, 3, fps, "FPS", "", FpsHud.color(f), false);
		if (hasPing) {
			int p = count > 0 ? at(ping, count - 1) : 0;
			graph(g, 3 + ROW, ping, "Ping", " ms", p < 80 ? Theme.GOOD : p < 180 ? Theme.WARN : Theme.BAD, true);
		}
	}
}
