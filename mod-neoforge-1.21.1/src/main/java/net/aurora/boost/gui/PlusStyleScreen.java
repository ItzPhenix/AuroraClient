package net.aurora.boost.gui;

import java.util.List;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.Cosmetics;
import net.aurora.boost.social.Social;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

public final class PlusStyleScreen extends PanelScreen {
	public PlusStyleScreen(@Nullable Screen parent) {
		super(parent, "plus.title");
	}

	@Override
	protected int panelHeight() {
		return Cosmetics.plus() ? 212 : 70;
	}

	@Override
	protected void content() {
		if (!Cosmetics.plus()) {
			label(Tr.get("plus.locked"), px, py + 6, Theme.TEXT);
			label(Tr.get("plus.locked2"), px, py + 20, Theme.TEXT_DIM);
			return;
		}
		AuroraConfig c = AuroraConfig.get();
		int half = (pw - 4) / 2;
		label(this::preview, px, py + 2, 0xFFFFFFFF);
		label(() -> Component.literal(Cosmetics.status(c.cosStatus)), px, py + 13, Theme.TEXT_DIM);
		cycle(px, py + 28, half, "plus.font", Cosmetics.FONTS, c.cosFont, v -> c.cosFont = v, v -> Tr.get("font." + (v.isEmpty() ? "none" : v)));
		cycle(px + half + 4, py + 28, half, "plus.badge", Cosmetics.TITLES.stream().filter(t -> Cosmetics.allowed("title", t)).toList(), c.cosTitle, v -> c.cosTitle = v, v -> Tr.get("cos.title." + (v.isEmpty() ? "none" : v)));
		cycle(px, py + 50, half, "plus.color", Cosmetics.mine("color", Cosmetics.COLORS), c.cosColor, v -> c.cosColor = v, v -> Tr.get("cos.color." + (v.isEmpty() ? "none" : v)));
		cycle(px + half + 4, py + 50, half, "plus.star", List.of("on", "off"), c.cosStar ? "on" : "off", v -> c.cosStar = "on".equals(v), v -> Tr.get("plus." + v));
		label(Tr.get("plus.gradient"), px, py + 77, Theme.TEXT_DIM);
		hexBox(px + pw - 130, py + 72, c.cosColor1, v -> c.cosColor1 = v);
		hexBox(px + pw - 62, py + 72, c.cosColor2, v -> c.cosColor2 = v);
		label(() -> Component.literal("■").withStyle(s -> s.withColor(Integer.parseInt(Cosmetics.hex(c.cosColor1, "A78BFA"), 16))), px + pw - 142, py + 77, 0xFFFFFFFF);
		label(() -> Component.literal("■").withStyle(s -> s.withColor(Integer.parseInt(Cosmetics.hex(c.cosColor2, "22D3EE"), 16))), px + pw - 74, py + 77, 0xFFFFFFFF);
		label(Tr.get("plus.status"), px, py + 98, Theme.TEXT_DIM);
		box(px, py + 109, pw, Cosmetics.STATUS_MAX, c.cosStatus, v -> {
			c.cosStatus = v;
			AuroraConfig.markDirty();
		});
		cycle(px, py + 134, pw, "plus.killfx", Cosmetics.KILLFX, c.cosKillFx, v -> c.cosKillFx = v, v -> Tr.get("killfx." + (v.isEmpty() ? "none" : v)));
		label(Tr.get("plus.hint"), px, py + 162, Theme.TEXT_DIM);
		label(Tr.get("plus.hint2"), px, py + 173, Theme.TEXT_DIM);
	}

	private Component preview() {
		var cos = Cosmetics.self();
		MutableComponent out = Component.empty();
		if (!cos.title().isEmpty()) out.append(Social.badge(cos.title())).append(Component.literal(" "));
		if (cos.extra().star()) out.append(Social.star());
		return out.append(Social.styled(Component.literal(minecraft.getUser().getName()), cos));
	}

	private void hexBox(int x, int y, String value, java.util.function.Consumer<String> set) {
		box(x, y, 60, 7, value, v -> {
			String hex = Cosmetics.hex(v, null);
			if (hex == null) return;
			set.accept(hex);
			AuroraConfig.get().cosColor = "custom";
			AuroraConfig.markDirty();
		});
	}

	private void cycle(int x, int y, int w, String key, List<String> values, String current, java.util.function.Consumer<String> set, java.util.function.Function<String, String> name) {
		button(x, y, w, Tr.get(key) + ": " + name.apply(current), () -> {
			if (values.isEmpty()) return;
			set.accept(values.get((values.indexOf(current) + 1) % values.size()));
			AuroraConfig.markDirty();
			rebuild();
		});
	}
}
