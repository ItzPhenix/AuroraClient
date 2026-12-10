package net.aurora.boost.gui;

import java.util.function.Supplier;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.skin.LocalSkin;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerSkinWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerSkin;

public class AuroraTitleScreen extends net.aurora.boost.compat.CompatTitleScreen implements FriendsPanel.Slot {
	private final MediaCard media = new MediaCard();
	private PlayerSkinWidget skin;
	private MenuChrome.Layout layout;
	private boolean dirty = true;
	private long opened;
	private int[] friends;
	private int mediaX;
	private int mediaY;
	private int mediaW;
	private boolean mediaOn;

	public AuroraTitleScreen() {
		super();
	}

	@Override
	protected void init() {
		super.init();
		Minecraft mc = Minecraft.getInstance();
		addRenderableWidget(Button.builder(Component.literal("✦ " + Tr.get("pause.aurora")), b -> Compat.setScreen(mc, new AuroraScreen(this))).bounds(0, 0, 150, 20).build());
		if (AuroraConfig.get().auroraMenuSkin) {
			int sh = Math.max(90, Math.min(240, (int) (height * 0.56)));
			int sw = Math.round(sh * 0.6F);
			Supplier<PlayerSkin> base = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
			String name = mc.getUser().getName();
			skin = addRenderableWidget(new PlayerSkinWidget(sw, sh, mc.getEntityModels(), () -> LocalSkin.apply(base.get(), name)));
		} else skin = null;
		dirty = true;
		if (opened == 0) opened = System.currentTimeMillis();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		if (AuroraConfig.get().titleImage && TitleBackdrop.draw(g)) {
			g.fillGradient(0, height * 2 / 3, width, height, 0x00000000, 0x50000000);
			return;
		}
		extractPanorama(g, a);
		if (!Theme.mono) Glass.blur(g);
		MenuChrome.backdrop(g, width, height, false);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		if (dirty || media.active() != mediaOn) {
			layout = MenuChrome.layout(this, 34, true);
			plan();
			dirty = false;
		}
		Minecraft mc = Minecraft.getInstance();
		boolean glass = AuroraConfig.get().titleImage && TitleBackdrop.available();
		media.glass = glass;
		MenuChrome.panel(g, layout, "Aurora Client", Tr.get("menu.welcome", mc.getUser().getName()), glass);
		if (skin != null && Compat.visible(skin)) {
			int cx = skin.getX() + skin.getWidth() / 2;
			int fy = skin.getY() + skin.getHeight();
			for (int i = 0; i < 5; i++) {
				int rw = skin.getWidth() / 2 - i * skin.getWidth() / 14;
				g.fill(cx - rw, fy - 2 - i / 2, cx + rw, fy + 1 + i / 2, 0x16000000);
			}
			String n = mc.getUser().getName();
			var f = Fonts.bold();
			int nw = f.width(n) + 16;
			int ny = skin.getY() - 22;
			if (glass) {
				Glass.shadow(g, cx - nw / 2F, ny, cx + nw / 2F, ny + 16, 8, 6, 0x50000814);
				TitleBackdrop.glass(g, cx - nw / 2F, ny, cx + nw / 2F, ny + 16, 8);
				Glass.fill(g, cx - nw / 2F, ny, cx + nw / 2F, ny + 16, 8, 0x600B1020);
				Glass.sheen(g, cx - nw / 2F, ny, cx + nw / 2F, ny + 16, 8, 0.9F);
				Glass.ring(g, cx - nw / 2F, ny, cx + nw / 2F, ny + 16, 8, 0x40FFFFFF);
			} else Glass.tile(g, cx - nw / 2F, ny, cx + nw / 2F, ny + 16, 8, 0x700B1020, 0.6F);
			g.text(f, n, cx - f.width(n) / 2, ny + 4, Theme.TEXT, false);
		}
		for (Renderable r : ((net.aurora.boost.mixin.ScreenAccessor) this).aurora$renderables()) net.aurora.boost.compat.Compat.render(r, g, mouseX, mouseY, a);
		if (mediaW > 0) media.draw(g, mediaX, mediaY, mediaW, mouseX, mouseY);
		else media.hide();
		if (layout.y() + layout.h() <= height - 16) {
			String ver = "Minecraft " + SharedConstants.getCurrentVersion().name() + "  ·  Aurora Boost " + AuroraBoost.VERSION;
			g.text(Fonts.small(), ver, layout.x() + 2, height - 12, glass ? 0xE0FFFFFF : Theme.withAlpha(Theme.TEXT_DIM, 0.8F), glass);
		}
	}

	private void plan() {
		boolean compact = height < 330 || width < 600;
		int rx0 = layout.x() + layout.w() + 10;
		int rx1 = width - 8;
		int bottom = compact ? 14 : 24;
		mediaOn = media.active();
		mediaW = mediaOn && rx1 - rx0 >= 170 ? Math.min(MediaCard.W, rx1 - rx0) : 0;
		mediaX = rx1 - mediaW - (compact ? 0 : 6);
		mediaY = height - MediaCard.H - bottom;
		int top = 8;
		int low = mediaW > 0 ? mediaY - 8 : height - bottom;
		int fw = FriendsPanel.W;
		int skinX0 = rx0;
		int skinX1 = rx1;
		if (compact) {
			if (rx1 - rx0 >= fw + 80) {
				friends = new int[] {rx1 - fw, top, low};
				skinX1 = rx1 - fw - 8;
			} else friends = null;
		} else {
			friends = new int[] {width - fw - 6, 92, height - 44};
			if (width - fw - 6 - rx0 < 220) skinX1 = width - fw - 14;
		}
		if (skin == null) return;
		int availH = low - top - 26;
		int availW = skinX1 - skinX0;
		int sh = Math.min(Math.max(90, Math.min(240, (int) (height * 0.56))), Math.min(availH, (int) (availW / 0.6F)));
		if (sh < 60) {
			Compat.setVisible(skin, false);
			return;
		}
		Compat.setVisible(skin, true);
		int sw = Math.round(sh * 0.6F);
		skin.setWidth(sw);
		skin.setHeight(sh);
		int cx = skinX0 + availW / 2;
		skin.setX(cx - sw / 2);
		int cy = compact ? top + 26 + (availH - sh) / 2 : Math.max(top + 26, height / 2 - sh / 2 - 6);
		skin.setY(Math.min(cy, low - sh));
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
