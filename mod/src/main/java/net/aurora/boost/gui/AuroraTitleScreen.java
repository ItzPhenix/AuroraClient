package net.aurora.boost.gui;

import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.LiquidGlass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class AuroraTitleScreen extends net.aurora.boost.compat.CompatTitleScreen implements FriendsPanel.Slot {
	private final MediaCard media = new MediaCard();
	private MenuAvatar avatar;
	private MenuChrome.Layout layout;
	private boolean dirty = true;
	private long opened;
	private int[] friends;
	private int mediaX;
	private int mediaY;
	private int mediaW;
	private boolean mediaOn;
	private int skinX0;
	private int skinX1;
	private int skinTop;
	private int skinLow;
	private int essential;

	public AuroraTitleScreen() {
		super();
	}

	@Override
	protected void init() {
		super.init();
		Minecraft mc = Minecraft.getInstance();
		addRenderableWidget(Button.builder(Component.literal("✦ " + Tr.get("pause.aurora")), b -> Compat.setScreen(mc, new AuroraScreen(this))).bounds(0, 0, 150, 20).build());
		avatar = AuroraConfig.get().auroraMenuSkin ? new MenuAvatar() : null;
		dirty = true;
		if (opened == 0) opened = System.currentTimeMillis();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		if (AuroraConfig.get().titleImage && TitleBackdrop.draw(g)) {
			g.fillGradient(0, height * 2 / 3, width, height, 0x00000000, 0x50000000);
			LiquidGlass.capture(g);
			return;
		}
		extractPanorama(g, a);
		if (!Theme.mono && !LiquidGlass.capture(g)) Glass.blur(g);
		MenuChrome.backdrop(g, width, height, false);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		if (dirty || media.active() != mediaOn) {
			layout = MenuChrome.layout(this);
			plan();
			dirty = false;
		}
		int column = EssentialMenu.arrange(this, layout);
		if (column != essential) {
			essential = column;
			plan();
		}
		Minecraft mc = Minecraft.getInstance();
		boolean glass = AuroraConfig.get().titleImage && TitleBackdrop.available();
		media.glass = glass;
		MenuChrome.panel(g, layout, "Aurora Client", Tr.get("menu.welcome", mc.getUser().getName()), glass);
		if (avatar != null) drawAvatar(g, mc, mouseX, mouseY);
		renderWidgets(g, mouseX, mouseY, a);
		if (mediaW > 0) media.draw(g, mediaX, mediaY, mediaW, mouseX, mouseY);
		else media.hide();
		if (layout.y() + layout.h() <= height - 16) {
			String ver = "Minecraft " + SharedConstants.getCurrentVersion().name() + "  ·  Aurora Boost " + AuroraBoost.VERSION;
			g.text(Fonts.small(), ver, 8, height - 12, glass ? 0xC8FFFFFF : Theme.withAlpha(Theme.TEXT_DIM, 0.8F), glass);
		}
	}

	private void drawAvatar(GuiGraphicsExtractor g, Minecraft mc, int mouseX, int mouseY) {
		avatarBlock(g, mc, avatar, skinX0, skinTop, skinX1, skinLow, mouseX, mouseY);
	}

	static void avatarBlock(GuiGraphicsExtractor g, Minecraft mc, MenuAvatar avatar, int x0, int top, int x1, int low, int mouseX, int mouseY) {
		int availH = low - top - 14;
		int availW = x1 - x0;
		float fh = Math.min(Math.min(g.guiHeight() * 0.27F, 96F), Math.min(availH / 1.75F, availW / 2.7F));
		if (fh < 36) return;
		int cx = (x0 + x1) / 2;
		float content = fh * 1.7F + 14;
		int feet = Math.round(top + (low - top - content) / 2F + fh * 1.7F);
		float cy = feet - fh / 2F;
		int bw = Math.round(fh * 3.2F), bh = Math.round(fh * 3.4F);
		int by0 = Math.round(cy - bh / 2F);
		avatar.draw(g, cx - bw / 2, by0, cx + bw / 2, by0 + bh, fh, mouseX, mouseY);
		String n = mc.getUser().getName();
		var f = Fonts.small();
		g.text(f, n, cx - f.width(n) / 2, feet + 6, 0xE6FFFFFF, true);
	}

	private void plan() {
		boolean compact = height < 330 || width < 600;
		int rx0 = essential > 0 ? essential + 6 : width / 2 + 4;
		int rx1 = width - 8;
		int bottom = compact ? 10 : 16;
		mediaOn = media.active();
		int mw = Math.min(MediaCard.W - 32, rx1 - rx0);
		mediaW = mediaOn && mw >= (essential > 0 ? 128 : 160) ? mw : 0;
		mediaX = rx1 - mediaW;
		mediaY = height - MediaCard.H - bottom;
		int top = 8;
		int low = mediaW > 0 ? mediaY - 6 : height - bottom;
		int fw = FriendsPanel.W;
		skinX0 = rx0;
		skinX1 = rx1;
		if (rx1 - rx0 >= fw + 110) {
			friends = new int[] {rx1 - fw, compact ? top : 24, low};
			skinX1 = rx1 - fw - 6;
		} else friends = null;
		skinTop = top + 4;
		skinLow = low - 4;
	}

	@Override
	public int[] friendsSlot() {
		if (dirty || layout == null) return null;
		return friends;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (media.click(event.x(), event.y())) return true;
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void removed() {
		super.removed();
	}
}
