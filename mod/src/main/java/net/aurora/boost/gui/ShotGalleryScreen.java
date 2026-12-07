package net.aurora.boost.gui;

import java.io.File;
import java.util.List;
import net.aurora.boost.feature.ShotThumbs;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public final class ShotGalleryScreen extends AuroraBaseScreen {
	private static final int CELL_W = 128, CELL_H = 72, GAP = 12;
	private final @Nullable Screen parent;
	private List<File> files = List.of();
	private double scroll;
	private int cols, gx, gy, gh, gridH;
	private int open = -1;
	private boolean confirmDelete;
	private final UiButton close;
	private final UiButton folder;
	private final UiButton openFile;
	private final UiButton delete;
	private final UiButton prev;
	private final UiButton next;

	public ShotGalleryScreen(@Nullable Screen parent) {
		super(Component.literal("Screenshots"));
		this.parent = parent;
		close = new UiButton(Tr.get("done"), true, this::onClose);
		folder = new UiButton(Tr.get("shot.folder"), false, () -> net.aurora.boost.compat.Compat.openPath(ShotThumbs.dir().toPath()));
		openFile = new UiButton(Tr.get("shot.open"), false, () -> {
			if (open >= 0 && open < files.size()) net.aurora.boost.compat.Compat.openPath(files.get(open).toPath());
		});
		delete = new UiButton(() -> Tr.get(confirmDelete ? "shot.delete_confirm" : "shot.delete"), () -> confirmDelete, () -> {
			if (open < 0 || open >= files.size()) return;
			if (!confirmDelete) {
				confirmDelete = true;
				return;
			}
			files.get(open).delete();
			files = ShotThumbs.list();
			confirmDelete = false;
			if (files.isEmpty()) open = -1;
			else open = Math.min(open, files.size() - 1);
		});
		prev = new UiButton("‹", false, () -> step(-1));
		next = new UiButton("›", false, () -> step(1));
	}

	private void step(int d) {
		if (open < 0 || files.isEmpty()) return;
		open = Math.floorMod(open + d, files.size());
		confirmDelete = false;
	}

	@Override
	protected void init() {
		files = ShotThumbs.list();
		int pw = Math.min(width - 24, 640);
		gx = (width - pw) / 2;
		gy = 50;
		gh = height - gy - 40;
		cols = Math.max(1, (pw + GAP) / (CELL_W + GAP));
		gx = (width - (cols * (CELL_W + GAP) - GAP)) / 2;
		close.w = 90;
		close.h = 20;
		close.x = width / 2 + 4;
		close.y = height - 28;
		folder.w = 110;
		folder.h = 20;
		folder.x = width / 2 - 114;
		folder.y = height - 28;
		layoutLightbox();
	}

	private void layoutLightbox() {
		int by = height - 54;
		openFile.w = 100;
		delete.w = 110;
		prev.w = next.w = 28;
		openFile.h = delete.h = prev.h = next.h = 20;
		int total = prev.w + 6 + openFile.w + 6 + delete.w + 6 + next.w;
		int x = (width - total) / 2;
		prev.x = x;
		openFile.x = prev.x + prev.w + 6;
		delete.x = openFile.x + openFile.w + 6;
		next.x = delete.x + delete.w + 6;
		prev.y = openFile.y = delete.y = next.y = by;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		g.text(Fonts.title(), Tr.get("shot.title") + "  " + files.size(), gx, 14, Theme.TEXT, false);
		if (files.isEmpty()) {
			g.centeredText(font, Tr.get("shot.none"), width / 2, height / 2, Theme.TEXT_DIM);
			close.render(g, font, mx, my, a);
			folder.render(g, font, mx, my, a);
			return;
		}
		int rows = (files.size() + cols - 1) / cols;
		gridH = rows * (CELL_H + GAP);
		scroll = Math.max(0, Math.min(Math.max(0, gridH - gh), scroll));
		g.enableScissor(0, gy, width, gy + gh);
		for (int i = 0; i < files.size(); i++) {
			int cx = gx + i % cols * (CELL_W + GAP);
			int cy = gy + i / cols * (CELL_H + GAP) - (int) scroll;
			if (cy + CELL_H < gy || cy > gy + gh) continue;
			boolean hover = open < 0 && mx >= cx && mx < cx + CELL_W && my >= cy && my < cy + CELL_H && my >= gy && my < gy + gh;
			if (Theme.clean) Glass.tile(g, cx - 4, cy - 4, cx + CELL_W + 4, cy + CELL_H + 4, 8, hover ? Theme.VIOLET : Theme.ink(0x14), 0.6F);
			else Draw.rounded(g, cx - 4, cy - 4, cx + CELL_W + 4, cy + CELL_H + 4, hover ? Theme.VIOLET : 0xFF222234);
			double gs = minecraft.getWindow().getGuiScale();
			ShotThumbs.Thumb t = ShotThumbs.get(files.get(i), (int) Math.round(CELL_W * gs), (int) Math.round(CELL_H * gs), true);
			if (t != null) {
				g.pose().pushMatrix();
				g.pose().scale((float) (1 / gs), (float) (1 / gs));
				g.blit(RenderPipelines.GUI_TEXTURED, t.id(), (int) Math.round(cx * gs), (int) Math.round(cy * gs), 0, 0, t.w(), t.h(), t.w(), t.h(), t.w(), t.h());
				g.pose().popMatrix();
			} else g.fill(cx, cy, cx + CELL_W, cy + CELL_H, Theme.ink(0x14));
		}
		g.disableScissor();
		if (gridH > gh) {
			int barH = Math.max(16, gh * gh / gridH);
			int barY = gy + (int) ((gh - barH) * (scroll / (gridH - gh)));
			g.fill(width - 8, barY, width - 6, barY + barH, Theme.ink(0x60));
		}
		close.render(g, font, open < 0 ? mx : -1, my, a);
		folder.render(g, font, open < 0 ? mx : -1, my, a);
		if (open >= 0 && open < files.size()) drawLightbox(g, mx, my, a);
	}

	private void drawLightbox(GuiGraphicsExtractor g, int mx, int my, float a) {
		g.nextStratum();
		g.fill(0, 0, width, height, 0xE0050810);
		File f = files.get(open);
		double gs = minecraft.getWindow().getGuiScale();
		int boxW = width - 40, boxH = height - 100;
		ShotThumbs.Thumb t = ShotThumbs.get(f, (int) Math.round(boxW * gs), (int) Math.round(boxH * gs), false);
		if (t != null) {
			int x = (int) Math.round((width * gs - t.w()) / 2), y = (int) Math.round(24 * gs + (boxH * gs - t.h()) / 2);
			g.pose().pushMatrix();
			g.pose().scale((float) (1 / gs), (float) (1 / gs));
			g.blit(RenderPipelines.GUI_TEXTURED, t.id(), x, y, 0, 0, t.w(), t.h(), t.w(), t.h(), t.w(), t.h());
			g.pose().popMatrix();
		}
		g.centeredText(font, f.getName() + "  (" + (open + 1) + "/" + files.size() + ")", width / 2, 10, Theme.TEXT);
		prev.render(g, font, mx, my, a);
		openFile.render(g, font, mx, my, a);
		delete.render(g, font, mx, my, a);
		next.render(g, font, mx, my, a);
		close.y = height - 28;
		close.x = (width - close.w) / 2;
		close.render(g, font, mx, my, a);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		if (event.button() != UiWidget.LEFT) return super.mouseClicked(event, doubleClick);
		if (open >= 0) {
			close.x = (width - close.w) / 2;
			if (close.mouseClicked(mx, my, UiWidget.LEFT)) return true;
			if (prev.mouseClicked(mx, my, UiWidget.LEFT) || next.mouseClicked(mx, my, UiWidget.LEFT) || openFile.mouseClicked(mx, my, UiWidget.LEFT) || delete.mouseClicked(mx, my, UiWidget.LEFT)) return true;
			open = -1;
			confirmDelete = false;
			init();
			return true;
		}
		if (close.mouseClicked(mx, my, UiWidget.LEFT) || folder.mouseClicked(mx, my, UiWidget.LEFT)) return true;
		if (my >= gy && my < gy + gh) {
			for (int i = 0; i < files.size(); i++) {
				int cx = gx + i % cols * (CELL_W + GAP);
				int cy = gy + i / cols * (CELL_H + GAP) - (int) scroll;
				if (mx >= cx && mx < cx + CELL_W && my >= cy && my < cy + CELL_H) {
					open = i;
					confirmDelete = false;
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		if (open >= 0) {
			step(sy > 0 ? -1 : 1);
			return true;
		}
		scroll -= sy * 36;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (open >= 0) {
			if (event.key() == 263) {
				step(-1);
				return true;
			}
			if (event.key() == 262) {
				step(1);
				return true;
			}
			if (event.isEscape()) {
				open = -1;
				confirmDelete = false;
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		net.aurora.boost.compat.Compat.setScreen(minecraft, parent);
	}
}
