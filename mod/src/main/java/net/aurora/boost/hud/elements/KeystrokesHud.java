package net.aurora.boost.hud.elements;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.feature.CpsCounter;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class KeystrokesHud extends HudElement {
	private static final int KEY = 20;
	private static final int GAP = 2;
	private static final int W = KEY * 3 + GAP * 2;
	private static final int H = KEY * 3 + GAP * 3 + 10;

	public KeystrokesHud() {
		super("keystrokes", true, HudAnchor.BOTTOM_RIGHT, 4, 4);
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		return true;
	}

	@Override
	public int width() {
		return W;
	}

	@Override
	public int height() {
		return H;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		var o = mc.options;
		key(g, mc, o.keyUp, KEY + GAP, 0, KEY, KEY, null);
		key(g, mc, o.keyLeft, 0, KEY + GAP, KEY, KEY, null);
		key(g, mc, o.keyDown, KEY + GAP, KEY + GAP, KEY, KEY, null);
		key(g, mc, o.keyRight, (KEY + GAP) * 2, KEY + GAP, KEY, KEY, null);
		int half = (W - GAP) / 2;
		int y = (KEY + GAP) * 2;
		key(g, mc, o.keyAttack, 0, y, half, KEY, "LMB");
		key(g, mc, o.keyUse, half + GAP, y, W - half - GAP, KEY, "RMB");
		key(g, mc, o.keyJump, 0, y + KEY + GAP, W, 10, "▬▬▬");
	}

	private void key(GuiGraphicsExtractor g, Minecraft mc, KeyMapping mapping, int x, int y, int w, int h, String fixedLabel) {
		boolean down = mapping.isDown();
		float alpha = Math.max(0.25F, AuroraConfig.get().hudBackgroundOpacity / 100F);
		if (down) {
			Draw.tile(g, x, y, x + w, y + h, Theme.withAlpha(Theme.lerp(Theme.VIOLET, Theme.CYAN, (x + w / 2F) / W), 0.85F));
		} else {
			Draw.tile(g, x, y, x + w, y + h, Theme.clean ? Theme.withAlpha(Theme.frost ? 0xFFF4F7FB : Theme.mono ? 0xFF070707 : 0xFF0B1424, Math.min(0.95F, alpha * 0.8F + (Theme.frost ? 0.45F : 0.22F))) : Theme.withAlpha(0xFF0E0E16, alpha));
		}
		String label = fixedLabel != null ? fixedLabel : mapping.getTranslatedKeyMessage().getString();
		if (label.length() > 3) label = label.substring(0, 3);
		int color = down ? Theme.onAccent() : Theme.TEXT;
		boolean shadow = AuroraConfig.get().hudTextShadow;
		if ("LMB".equals(fixedLabel) || "RMB".equals(fixedLabel)) {
			int cps = "LMB".equals(fixedLabel) ? CpsCounter.left() : CpsCounter.right();
			g.centeredText(net.aurora.boost.gui.Fonts.hud(), label, x + w / 2, y + 2, color);
			g.text(net.aurora.boost.gui.Fonts.hud(), "§7" + cps + " CPS", x + w / 2 - net.aurora.boost.gui.Fonts.hud().width(cps + " CPS") / 2, y + 11, color, false);
		} else if (h < 12) {
			if (Theme.clean) net.aurora.boost.util.Glass.fill(g, x + w / 2F - 10, y + h / 2F - 0.6F, x + w / 2F + 10, y + h / 2F + 0.6F, 0.6F, color);
			else g.fill(x + w / 2 - 10, y + h / 2, x + w / 2 + 10, y + h / 2 + 1, color);
		} else {
			g.text(net.aurora.boost.gui.Fonts.hud(), label, x + (w - net.aurora.boost.gui.Fonts.hud().width(label)) / 2, y + (h - 8) / 2, color, shadow);
		}
	}
}
