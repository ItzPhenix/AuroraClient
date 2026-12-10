package net.aurora.boost.gui;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public final class ConfigEditScreen extends AuroraBaseScreen {
	private record Row(ConfigEdit.Field field, int y, int h, boolean header, UiToggle toggle, EditBox box) {
	}

	private final @Nullable Screen parent;
	private final String title;
	private final Path file;
	private ConfigEdit.Doc doc;
	private final List<Row> rows = new ArrayList<>();
	private final UiButton save;
	private final UiButton cancel;
	private final UiButton raw;
	private String status = "";
	private int px, py, pw, ph, top, bottom, contentH;
	private double scroll;
	private @Nullable UiWidget active;

	public ConfigEditScreen(@Nullable Screen parent, String title, Path file) {
		super(Component.literal(title));
		this.parent = parent;
		this.title = title;
		this.file = file;
		save = new UiButton(Tr.get("cfg.save"), true, this::saveAll);
		cancel = new UiButton(Tr.get("cfg.cancel"), false, this::onClose);
		raw = new UiButton(Tr.get("cfg.file"), false, () -> net.aurora.boost.compat.Compat.openPath(file));
		try {
			doc = ConfigEdit.open(file);
		} catch (IOException | RuntimeException e) {
			AuroraBoost.LOGGER.warn("Konfig {} nicht lesbar: {}", file, e.toString());
			doc = null;
			status = Tr.get("cfg.unreadable");
		}
	}

	private void saveAll() {
		if (doc == null) return;
		for (ConfigEdit.Field f : doc.fields()) {
			if (f.changed() && !f.valid()) {
				status = Tr.get("cfg.invalid", f.key);
				return;
			}
		}
		try {
			doc.write();
			status = Tr.get("cfg.saved");
			onClose();
		} catch (IOException | RuntimeException e) {
			status = Tr.get("cfg.failed");
			AuroraBoost.LOGGER.warn("Konfig {} nicht speicherbar: {}", file, e.toString());
		}
	}

	@Override
	protected void init() {
		fitUi(560, 340);
		pw = Math.min(560, vw - 24);
		ph = Math.min(340, vh - 24);
		px = (vw - pw) / 2;
		py = (vh - ph) / 2;
		top = py + 44;
		bottom = py + ph - 44;
		save.w = cancel.w = 120;
		raw.w = 120;
		save.h = cancel.h = raw.h = 22;
		save.y = cancel.y = raw.y = py + ph - 34;
		save.x = px + pw - 16 - save.w;
		cancel.x = save.x - 8 - cancel.w;
		raw.x = px + 16;
		clearWidgets();
		rows.clear();
		int y = top + 4;
		String section = null;
		if (doc != null) {
			for (ConfigEdit.Field f : doc.fields()) {
				if (!f.section.equals(section == null ? "" : section) || section == null) {
					if (!f.section.isEmpty() || section == null) {
						if (!f.section.isEmpty()) {
							rows.add(new Row(f, y + 6, 22, true, null, null));
							y += 30;
						}
					}
					section = f.section;
				}
				if (f.kind == ConfigEdit.Kind.BOOL) {
					UiToggle t = new UiToggle(f.key, () -> Boolean.parseBoolean(f.value), v -> f.value = String.valueOf(v));
					if (!f.comment.isEmpty()) t.tooltip(f.comment);
					rows.add(new Row(f, y, 26, false, t, null));
				} else {
					EditBox eb = Ui.editBox(Fonts.ui(), 0, 0, 160, 20);
					eb.setMaxLength(200);
					eb.setValue(f.value);
					boolean num = f.kind != ConfigEdit.Kind.STRING;
					eb.setResponder(v -> {
						if (num) {
							String c = v.replaceAll("[^0-9eE.+-]", "");
							if (!c.equals(v)) {
								eb.setValue(c);
								return;
							}
						}
						f.value = v;
					});
					addWidget(eb);
					rows.add(new Row(f, y, 26, false, null, eb));
				}
				y += 28;
			}
		}
		contentH = y - top + 6;
		clamp();
	}

	private void clamp() {
		scroll = Math.max(0, Math.min(Math.max(0, contentH - (bottom - top)), scroll));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx0, int my0, float a) {
		withUi(g, () -> renderUi(g, (int) (mx0 / ui), (int) (my0 / ui), a));
	}

	private void renderUi(GuiGraphicsExtractor g, int mx, int my, float a) {
		if (Theme.clean) Glass.panel(g, px, py, px + pw, py + ph, 14);
		else {
			Draw.rounded(g, px - 1, py - 1, px + pw + 1, py + ph + 1, Theme.withAlpha(Theme.VIOLET, 0.35F));
			Draw.rounded(g, px, py, px + pw, py + ph, Theme.BG);
		}
		g.text(Fonts.title(), Tr.ellipsize(Fonts.title(), title, pw - 36), px + 18, py + 16, Theme.TEXT, false);
		boolean inside = my >= top && my < bottom;
		g.enableScissor(px + 4, top, px + pw - 4, bottom);
		if (doc == null || doc.fields().isEmpty()) g.text(font, doc == null ? status : Tr.get("cfg.empty"), px + 18, top + 10, Theme.TEXT_DIM, false);
		for (Row r : rows) {
			int ry = r.y() - (int) scroll;
			if (ry + r.h() < top || ry > bottom) {
				if (r.box() != null) net.aurora.boost.compat.Compat.setVisible(r.box(), false);
				continue;
			}
			if (r.header()) {
				g.text(Fonts.bold(), r.field().section, px + 18, ry + 6, Theme.CYAN, false);
				continue;
			}
			if (r.toggle() != null) {
				r.toggle().x = px + 16;
				r.toggle().w = pw - 32;
				r.toggle().h = r.h();
				r.toggle().y = r.y();
				g.pose().pushMatrix();
				g.pose().translate(0, (float) -scroll);
				r.toggle().render(g, font, inside ? mx : -1, inside ? my + (int) scroll : -1, a);
				g.pose().popMatrix();
			} else {
				EditBox eb = r.box();
				int bw = Math.min(200, (pw - 32) / 2);
				if (Theme.clean && eb instanceof Ui.GlassEditBox ge) ge.place(px + pw - 16 - bw, ry + 3, bw);
				else {
					eb.setX(px + pw - 16 - bw);
					eb.setY(ry + 3);
					eb.setWidth(bw);
				}
				net.aurora.boost.compat.Compat.setVisible(eb, inside || (ry >= top && ry + r.h() <= bottom));
				g.text(font, Tr.ellipsize(font, r.field().key, pw - 32 - bw - 12), px + 18, ry + 9, Theme.TEXT, false);
				net.aurora.boost.compat.Compat.render(eb, g, mx, my, a);
				if (!r.field().changed() && !r.field().valid()) eb.setTextColor(Theme.BAD);
				else eb.setTextColor(r.field().valid() ? Theme.TEXT : Theme.BAD);
			}
		}
		g.disableScissor();
		if (contentH > bottom - top) {
			int viewH = bottom - top;
			int barH = Math.max(18, viewH * viewH / contentH);
			int barY = top + (int) ((viewH - barH) * (scroll / (contentH - viewH)));
			g.fill(px + pw - 10, barY, px + pw - 8, barY + barH, Theme.ink(0x60));
		}
		if (!status.isEmpty() && doc != null) g.text(font, status, px + 150, py + ph - 28, Theme.WARN, false);
		raw.render(g, font, mx, my, a);
		cancel.render(g, font, mx, my, a);
		save.render(g, font, mx, my, a);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e0, boolean doubleClick) {
		MouseButtonEvent event = unscale(e0);
		double mx = event.x(), my = event.y();
		if (event.button() == UiWidget.LEFT) {
			if (save.mouseClicked(mx, my, UiWidget.LEFT) || cancel.mouseClicked(mx, my, UiWidget.LEFT) || raw.mouseClicked(mx, my, UiWidget.LEFT)) return true;
			if (my >= top && my < bottom) {
				for (Row r : rows) {
					if (r.toggle() != null && r.toggle().mouseClicked(mx, my + scroll, UiWidget.LEFT)) {
						active = r.toggle();
						return true;
					}
				}
			}
		}
		if (my >= top && my < bottom) return super.mouseClicked(event, doubleClick);
		return false;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e0) {
		MouseButtonEvent event = unscale(e0);
		active = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e0, double dx, double dy) {
		return super.mouseDragged(unscale(e0), dx / ui, dy / ui);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		scroll -= sy * 24;
		clamp();
		return true;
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
