package net.aurora.boost.hud.elements;

import java.util.Collections;
import java.util.Locale;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class BlockInfoHud extends HudElement {
	private static final int TEXT = 27;
	private String name = "", tool = "", time = "", extra = "";
	private boolean fits, growing;
	private float progress = -1F;
	private ItemStack icon = ItemStack.EMPTY;
	private int width = 120;

	public BlockInfoHud() {
		super("blockinfo", false, HudAnchor.TOP_LEFT, 4, 170);
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		if (mc.player != null && mc.level != null && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) read(mc, hit);
		else {
			if (!preview) return false;
			sample(mc);
		}
		int second = Fonts.hud().width(tool) + 12 + (time.isEmpty() ? 0 : Fonts.hud().width(time) + 8);
		int w = Math.max(Fonts.bold().width(name), Math.max(second, extra.isEmpty() ? 0 : Fonts.hud().width(extra)));
		width = Math.max(112, Math.min(220, TEXT + w + 8));
		return true;
	}

	private void sample(Minecraft mc) {
		name = Blocks.DIAMOND_ORE.getName().getString();
		icon = mc.player == null ? ItemStack.EMPTY : new ItemStack(Blocks.DIAMOND_ORE);
		tool = Tr.get("blockinfo.pickaxe") + " (" + Tr.get("blockinfo.iron") + ")";
		fits = true;
		time = seconds(0.6F);
		extra = "";
		progress = -1F;
	}

	private void read(Minecraft mc, BlockHitResult hit) {
		BlockState st = mc.level.getBlockState(hit.getBlockPos());
		name = st.getBlock().getName().getString();
		icon = new ItemStack(st.getBlock());
		tool = Tr.get("blockinfo." + kind(st));
		String level = level(st);
		if (level != null) tool += " (" + Tr.get("blockinfo." + level) + ")";
		fits = mc.player.hasCorrectToolForDrops(st);
		float p = st.getDestroyProgress(mc.player, mc.level, hit.getBlockPos());
		time = mc.player.getAbilities().instabuild ? "" : p <= 0F ? Tr.get("blockinfo.never") : p >= 1F ? Tr.get("blockinfo.instant") : seconds((float) Math.ceil(1F / p) / 20F);
		extra = "";
		progress = -1F;
		growing = false;
		for (Property<?> prop : st.getProperties()) {
			if (!(prop instanceof IntegerProperty ip)) continue;
			int v = st.getValue(ip), max = Collections.max(ip.getPossibleValues());
			switch (ip.getName()) {
				case "age" -> {
					if (max > 7 || st.is(Blocks.FROSTED_ICE)) continue;
					growing = true;
					progress = (float) v / max;
					extra = v == max ? Tr.get("blockinfo.ripe") : Tr.get("blockinfo.growth", Math.round(progress * 100));
				}
				case "power" -> extra = Tr.get("blockinfo.power", v);
				case "honey_level" -> {
					progress = (float) v / max;
					extra = Tr.get("blockinfo.honey", v, max);
				}
				case "level" -> {
					if (st.is(Blocks.WATER) || st.is(Blocks.LAVA) || st.is(Blocks.LIGHT)) continue;
					progress = (float) v / max;
					extra = Tr.get("blockinfo.level", v, max);
				}
				case "delay" -> extra = Tr.get("blockinfo.delay", v);
				default -> {
				}
			}
		}
	}

	private static String seconds(float s) {
		return String.format(Locale.ROOT, s < 10 ? "%.2f s" : "%.0f s", s);
	}

	private static String kind(BlockState st) {
		if (st.is(BlockTags.MINEABLE_WITH_PICKAXE)) return "pickaxe";
		if (st.is(BlockTags.MINEABLE_WITH_AXE)) return "axe";
		if (st.is(BlockTags.MINEABLE_WITH_SHOVEL)) return "shovel";
		if (st.is(BlockTags.MINEABLE_WITH_HOE)) return "hoe";
		return "hand";
	}

	private static String level(BlockState st) {
		if (st.is(BlockTags.NEEDS_DIAMOND_TOOL)) return "diamond";
		if (st.is(BlockTags.NEEDS_IRON_TOOL)) return "iron";
		if (st.is(BlockTags.NEEDS_STONE_TOOL)) return "stone";
		return null;
	}

	@Override
	public int width() {
		return width;
	}

	@Override
	public int height() {
		return 29 + (extra.isEmpty() ? 0 : 11) + (progress >= 0F ? 6 : 0);
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		TextHudElement.background(g, width(), height());
		boolean shadow = AuroraConfig.get().hudTextShadow;
		if (icon.isEmpty()) Glass.fill(g, 6, 7, 22, 23, 4, Theme.withAlpha(Theme.VIOLET, 0.5F));
		else g.item(icon, 6, 6);
		g.text(Fonts.bold(), Fonts.bold().plainSubstrByWidth(name, width - TEXT - 6), TEXT, 5, Theme.TEXT, shadow);
		Glass.fill(g, TEXT, 18, TEXT + 6, 24, 3, fits ? Theme.GOOD : Theme.BAD);
		g.text(Fonts.hud(), tool, TEXT + 10, 17, Theme.TEXT_DIM, shadow);
		if (!time.isEmpty()) g.text(Fonts.hud(), time, width - 7 - Fonts.hud().width(time), 17, Theme.TEXT, shadow);
		if (!extra.isEmpty()) g.text(Fonts.hud(), extra, TEXT, 28, growing && progress >= 1F ? Theme.GOOD : Theme.TEXT_DIM, shadow);
		if (progress >= 0F) {
			int y = height() - 7;
			Glass.fill(g, TEXT, y, width - 7, y + 3, 1.5F, Theme.ink(0x30));
			if (progress > 0F) Glass.fill(g, TEXT, y, TEXT + Math.max(3F, (width - 7 - TEXT) * progress), y + 3, 1.5F, progress >= 1F ? Theme.GOOD : Theme.VIOLET);
		}
	}
}
