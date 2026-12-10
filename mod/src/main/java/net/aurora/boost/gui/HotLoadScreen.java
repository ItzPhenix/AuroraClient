package net.aurora.boost.gui;

import java.nio.file.Path;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.feature.HotLoad;
import net.aurora.boost.feature.HotLoadFlow;
import net.aurora.boost.feature.ModrinthClient;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

public final class HotLoadScreen extends AuroraBaseScreen {
	private enum State {
		LIST, BUSY, REVIEW, DONE
	}

	private static final int ROW = 27;
	private final @Nullable Screen parent;
	private State state = State.LIST;
	private int px, py, pw, ph;
	private String query = "";
	private List<ModrinthClient.Hit> hits = List.of();
	private boolean searched;
	private int page;
	private String busy = "";
	private @Nullable String error;
	private HotLoadFlow.@Nullable Plan plan;
	private HotLoad.@Nullable Result result;
	private long token;

	public HotLoadScreen(@Nullable Screen parent) {
		super(Component.literal(Tr.get("hot.title")));
		this.parent = parent;
	}


	@Override
	protected void init() {
		clearWidgets();
		pw = Math.min(440, width - 28);
		ph = Math.min(300, height - 44);
		px = (width - pw) / 2;
		py = (height - ph) / 2 + 8;
		int by = py + ph - 20;
		switch (state) {
			case LIST -> initList(by);
			case BUSY -> button(px + pw - 90, by, 90, Tr.get("hot.cancel"), this::cancelBusy);
			case REVIEW -> initReview(by);
			case DONE -> initDone(by);
		}
	}

	private int rows() {
		return Math.max(1, (ph - 30 - 30) / ROW);
	}

	private void initList(int by) {
		EditBox box = Ui.editBox(font, px, py, pw - 76, 20);
		box.setMaxLength(60);
		box.setValue(query);
		box.setResponder(v -> query = v);
		box.setHint(Component.literal(Tr.get("hot.search_hint")));
		addRenderableWidget(box);
		setInitialFocus(box);
		button(px + pw - 70, py, 70, Tr.get("hot.search"), this::runSearch);
		int rows = rows();
		int pages = Math.max(1, (hits.size() + rows - 1) / rows);
		page = Math.max(0, Math.min(page, pages - 1));
		for (int i = 0; i < rows && page * rows + i < hits.size(); i++) {
			ModrinthClient.Hit h = hits.get(page * rows + i);
			button(px + pw - 62, py + 30 + i * ROW + 4, 62, Tr.get("hot.load"), () -> startModrinth(h));
		}
		if (pages > 1) {
			button(px, by, 20, "<", () -> {
				page--;
				rebuild();
			});
			button(px + 56, by, 20, ">", () -> {
				page++;
				rebuild();
			});
		}
		button(px + pw - 90, by, 90, Tr.get("panel.done"), this::onClose);
	}

	private void initReview(int by) {
		HotLoad.Verdict v = plan.verdict();
		int x = px + pw - 90;
		button(x, by, 90, Tr.get("hot.cancel"), () -> {
			plan.discard();
			plan = null;
			state = State.LIST;
			rebuild();
		});
		if (v.ordinal() <= HotLoad.Verdict.RESTART.ordinal()) {
			x -= 126;
			button(x, by, 122, Tr.get("hot.later"), () -> finish(false));
		}
		if (v.ordinal() <= HotLoad.Verdict.RISKY.ordinal()) {
			x -= 116;
			button(x, by, 112, Tr.get("hot.now"), () -> finish(true));
		}
	}

	private void initDone(int by) {
		button(px + pw - 90, by, 90, Tr.get("panel.done"), this::onClose);
		button(px + pw - 196, by, 102, Tr.get("hot.more"), () -> {
			result = null;
			state = State.LIST;
			rebuild();
		});
		boolean needRestart = result != null && (!result.later().isEmpty() || result.loaded().stream().anyMatch(l -> !l.ok()));
		if (needRestart && net.aurora.boost.feature.QuickRestart.available()) button(px + pw - 196 - 176, by, 172, Tr.get("hot.restart_now"), () -> {
			net.aurora.boost.feature.QuickRestart.request(minecraft);
		});
		boolean anyOk = result != null && result.loaded().stream().anyMatch(HotLoad.Loaded::ok);
		if (result != null && result.assets() && anyOk) button(px, by, 150, Tr.get("hot.assets"), () -> HotLoad.reloadAssets(minecraft));
	}

	private void button(int x, int y, int w, String text, Runnable action) {
		addRenderableWidget(Ui.button(Component.literal(text), b -> action.run()).bounds(x, y, w, 20).build());
	}

	private void rebuild() {
		init();
	}


	private void runSearch() {
		String q = query.trim();
		if (q.isEmpty()) return;
		long t = ++token;
		busy = Tr.get("hot.busy.search");
		state = State.BUSY;
		rebuild();
		CompletableFuture.supplyAsync(() -> {
			try {
				return ModrinthClient.search(q);
			} catch (Exception e) {
				throw new CompletionException(e);
			}
		}).whenComplete((res, ex) -> minecraft.execute(() -> {
			if (t != token) return;
			if (ex != null) error = Tr.get("hot.err.net", message(ex));
			else {
				hits = res;
				error = null;
			}
			searched = true;
			page = 0;
			state = State.LIST;
			rebuild();
		}));
	}

	private void startModrinth(ModrinthClient.Hit h) {
		prepare(p -> HotLoadFlow.fromModrinth(h.id(), h.title(), p), Tr.get("hot.busy.fetch", h.title()));
	}

	private void startFile(Path jar) {
		prepare(p -> HotLoadFlow.fromFile(jar, p), Tr.get("hot.busy.check", jar.getFileName().toString()));
	}

	private interface Job {
		HotLoadFlow.Plan run(HotLoadFlow.Progress p) throws Exception;
	}

	private void prepare(Job job, String first) {
		long t = ++token;
		busy = first;
		error = null;
		state = State.BUSY;
		rebuild();
		HotLoadFlow.Progress progress = text -> minecraft.execute(() -> {
			if (t == token) busy = text;
		});
		CompletableFuture.supplyAsync(() -> {
			try {
				return job.run(progress);
			} catch (Exception e) {
				throw new CompletionException(e);
			}
		}).whenComplete((res, ex) -> minecraft.execute(() -> {
			if (t != token) {
				if (res != null) res.discard();
				return;
			}
			if (ex != null) {
				error = message(ex);
				state = State.LIST;
			} else {
				plan = res;
				state = State.REVIEW;
			}
			rebuild();
		}));
	}

	private void finish(boolean now) {
		HotLoadFlow.Plan p = plan;
		if (p == null) return;
		var srv = minecraft.getSingleplayerServer();
		if (now && srv != null) {
			long t = ++token;
			busy = Tr.get("hot.busy.save");
			state = State.BUSY;
			rebuild();
			CompletableFuture.runAsync(() -> srv.saveEverything(true, false, false), srv).whenComplete((v, ex) -> minecraft.execute(() -> {
				if (t != token) return;
				if (ex != null) AuroraBoost.LOGGER.warn("Hot-Load: Welt sichern fehlgeschlagen", ex);
				doInstall(p, true);
			}));
			return;
		}
		doInstall(p, now);
	}

	private void doInstall(HotLoadFlow.Plan p, boolean now) {
		result = HotLoad.install(p.batch(), now);
		p.discard();
		plan = null;
		state = State.DONE;
		rebuild();
	}

	private void cancelBusy() {
		token++;
		state = plan != null ? State.REVIEW : State.LIST;
		rebuild();
	}

	private static String message(Throwable ex) {
		Throwable t = ex instanceof CompletionException && ex.getCause() != null ? ex.getCause() : ex;
		if (t instanceof HotLoadFlow.UserError) return t.getMessage();
		return Tr.get("hot.err.net", t.getClass().getSimpleName() + (t.getMessage() == null ? "" : ": " + t.getMessage()));
	}

	@Override
	public void onFilesDrop(List<Path> paths) {
		if (state == State.BUSY) return;
		for (Path p : paths) {
			if (p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar")) {
				if (plan != null) plan.discard();
				plan = null;
				startFile(p);
				return;
			}
		}
		error = Tr.get("hot.err.notjar");
		state = State.LIST;
		rebuild();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (state == State.LIST && (event.key() == 257 || event.key() == 335)) {
			runSearch();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		token++;
		if (plan != null) plan.discard();
		net.aurora.boost.compat.Compat.setScreen(minecraft, parent);
	}


	public void testPlan(HotLoadFlow.Plan p) {
		plan = p;
		state = State.REVIEW;
		rebuild();
	}

	public void testResult(HotLoad.Result r) {
		result = r;
		state = State.DONE;
		rebuild();
	}

	public void testSearch(String q) {
		query = q;
		runSearch();
	}

	public void testPick(int index) {
		if (index < hits.size()) startModrinth(hits.get(index));
	}

	public String testState() {
		return state + (plan != null ? " " + plan.verdict() + " " + plan.main().name + " " + plan.main().allReasons() : "") + (error != null ? " Fehler: " + error : "") + " Treffer: " + hits.size();
	}


	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		Draw.backdrop(g, width, height, 0xB0070914);
		Draw.panel(g, px - 12, py - 24, px + pw + 12, py + ph + 10, 0xF0101326, Theme.VIOLET | 0xFF000000);
		g.text(Fonts.bold(), getTitle().getString(), px, py - 15, Theme.TEXT, !Theme.clean);
		String tag = Tr.get("hot.experimental");
		int tw = font.width(tag) + 10;
		int tx = px + Fonts.bold().width(getTitle().getString()) + 8;
		Draw.rounded(g, tx, py - 17, tx + tw, py - 5, Theme.withAlpha(Theme.WARN, 0.22F));
		g.text(font, tag, tx + 5, py - 15, Theme.WARN, false);
		switch (state) {
			case LIST -> drawList(g);
			case BUSY -> drawBusy(g);
			case REVIEW -> drawReview(g);
			case DONE -> drawDone(g);
		}
		super.extractRenderState(g, mx, my, a);
	}

	private int para(GuiGraphicsExtractor g, String s, int x, int y, int w, int color) {
		for (FormattedCharSequence l : font.split(Component.literal(s), w)) {
			if (y > py + ph - 32) return y;
			g.text(font, l, x, y, color, false);
			y += 10;
		}
		return y;
	}

	private String compact(long n) {
		boolean de = minecraft.getLanguageManager().getSelected().startsWith("de");
		return NumberFormat.getCompactNumberInstance(de ? Locale.GERMAN : Locale.ENGLISH, NumberFormat.Style.SHORT).format(n);
	}

	private void drawList(GuiGraphicsExtractor g) {
		int top = py + 30;
		if (hits.isEmpty()) {
			int y = top + 4;
			if (searched && error == null) y = para(g, Tr.get("hot.none"), px, y, pw, Theme.TEXT_DIM) + 6;
			y = para(g, Tr.get("hot.intro"), px, y, pw, Theme.TEXT) + 6;
			y = para(g, Tr.get("hot.drop"), px, y, pw, Theme.TEXT_DIM) + 10;
			List<HotLoad.Loaded> done = HotLoad.loaded();
			if (!done.isEmpty()) {
				y = para(g, Tr.get("hot.session", done.size()), px, y, pw, Theme.TEXT) + 2;
				for (HotLoad.Loaded l : done) y = para(g, (l.ok() ? "✔ " : "✖ ") + l.name() + " " + l.version(), px + 6, y, pw - 6, l.ok() ? Theme.GOOD : Theme.BAD);
			}
		} else {
			int rows = rows();
			for (int i = 0; i < rows && page * rows + i < hits.size(); i++) {
				ModrinthClient.Hit h = hits.get(page * rows + i);
				int y = top + i * ROW;
				if (i > 0) g.fill(px, y - 2, px + pw, y - 1, Theme.ink(0x14));
				String meta = "  " + Tr.get("hot.downloads", compact(h.downloads()));
				String title = Tr.ellipsize(Fonts.bold(), h.title(), pw - 72 - font.width(meta));
				g.text(Fonts.bold(), title, px, y + 3, Theme.TEXT, false);
				g.text(font, meta, px + Fonts.bold().width(title), y + 3, Theme.TEXT_DIM, false);
				g.text(font, Tr.ellipsize(font, h.description(), pw - 72), px, y + 14, Theme.TEXT_DIM, false);
			}
			int pages = Math.max(1, (hits.size() + rows - 1) / rows);
			if (pages > 1) g.text(font, (page + 1) + "/" + pages, px + 26, py + ph - 14, Theme.TEXT_DIM, false);
		}
		if (error != null) para(g, error, px, py + ph - 44, pw, Theme.BAD);
	}

	private void drawBusy(GuiGraphicsExtractor g) {
		long t = System.currentTimeMillis() / 350 % 4;
		String dots = ".".repeat((int) t);
		int y = py + ph / 2 - 20;
		String line = busy.endsWith("…") ? busy.substring(0, busy.length() - 1) + dots : busy;
		g.text(Fonts.bold(), line, px + (pw - Fonts.bold().width(busy)) / 2, y, Theme.TEXT, false);
		String hint = Tr.get("hot.busy.hint");
		g.text(font, hint, px + (pw - font.width(hint)) / 2, y + 16, Theme.TEXT_DIM, false);
	}

	private void drawReview(GuiGraphicsExtractor g) {
		HotLoad.Report main = plan.main();
		HotLoad.Verdict v = plan.verdict();
		int y = py + 2;
		g.text(Fonts.bold(), main.name + (main.version.isEmpty() ? "" : "  " + main.version), px, y, Theme.TEXT, false);
		y += 13;
		y = para(g, plan.source(), px, y, pw, Theme.TEXT_DIM) + 6;
		int color = switch (v) {
			case OK -> Theme.GOOD;
			case RISKY, RESTART -> Theme.WARN;
			case BLOCKED -> Theme.BAD;
		};
		Draw.dot(g, px, y + 1, px + 6, y + 7, color | 0xFF000000);
		g.text(Fonts.bold(), Tr.get("hot.v." + v.name().toLowerCase(Locale.ROOT)), px + 11, y, color, false);
		y += 14;
		List<String> extra = new ArrayList<>();
		if (plan.batch().size() > 1) extra.add(Tr.get("hot.with", String.join(", ", plan.batch().subList(0, plan.batch().size() - 1).stream().map(r -> r.name).toList())));
		for (HotLoad.Report r : plan.batch()) {
			for (String s : r.allReasons()) y = para(g, "• " + (r == main ? "" : r.name + ": ") + s, px + 4, y, pw - 4, v == HotLoad.Verdict.BLOCKED ? Theme.BAD : Theme.WARN);
		}
		if (v.ordinal() <= HotLoad.Verdict.RISKY.ordinal()) for (HotLoad.Report r : plan.batch()) for (String s : r.notes) y = para(g, "• " + s, px + 4, y, pw - 4, Theme.TEXT_DIM);
		for (String s : extra) y = para(g, "• " + s, px + 4, y, pw - 4, Theme.TEXT_DIM);
		if (v.ordinal() <= HotLoad.Verdict.RISKY.ordinal()) {
			y += 6;
			List<FormattedCharSequence> lines = font.split(Component.literal(Tr.get("hot.warn")), pw - 16);
			int h = lines.size() * 10 + 10;
			if (y + h < py + ph - 26) {
				Draw.rounded(g, px, y, px + pw, y + h, Theme.withAlpha(Theme.WARN, 0.12F));
				g.fill(px, y + 3, px + 2, y + h - 3, Theme.WARN | 0xFF000000);
				int ly = y + 5;
				for (FormattedCharSequence l : lines) {
					g.text(font, l, px + 9, ly, Theme.TEXT, false);
					ly += 10;
				}
			}
		} else if (v == HotLoad.Verdict.RESTART) {
			para(g, Tr.get("hot.restart_hint"), px, Math.max(y + 6, py + ph - 56), pw, Theme.TEXT_DIM);
		}
	}

	private void drawDone(GuiGraphicsExtractor g) {
		int y = py + 2;
		if (result == null) return;
		boolean fail = false;
		for (HotLoad.Loaded l : result.loaded()) {
			if (l.ok()) y = para(g, "✔ " + Tr.get("hot.done.ok", l.name(), l.ms()), px, y, pw, Theme.GOOD);
			else {
				fail = true;
				y = para(g, "✖ " + Tr.get("hot.done.fail", l.name(), String.valueOf(l.error())), px, y, pw, Theme.BAD);
			}
		}
		for (String n : result.later()) y = para(g, "• " + Tr.get("hot.done.later", n), px, y, pw, Theme.TEXT);
		y += 8;
		if (!result.loaded().isEmpty() && !fail) y = para(g, Tr.get("hot.done.next"), px, y, pw, Theme.TEXT_DIM) + 4;
		if (fail || !result.later().isEmpty()) y = para(g, Tr.get("hot.done.restart"), px, y, pw, Theme.TEXT_DIM) + 4;
		if (result.assets() && !fail && !result.loaded().isEmpty()) para(g, Tr.get("hot.assets_hint"), px, y, pw, Theme.TEXT_DIM);
	}
}
