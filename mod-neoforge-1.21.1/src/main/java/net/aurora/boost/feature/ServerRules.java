package net.aurora.boost.feature;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import net.aurora.boost.AuroraBoost;
import net.minecraft.client.Minecraft;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class ServerRules {
	public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("aurora", "features");
	private static volatile Set<String> disabled = Collections.emptySet();

	public record Payload(String list) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(ID);
		public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Payload> CODEC =
			StreamCodec.of((buf, p) -> buf.writeUtf(p.list(), 32767), buf -> new Payload(buf.readUtf(32767)));

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private ServerRules() {
	}

	public static void init() {
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut.class, e -> disabled = Collections.emptySet());
	}

	public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e) {
		e.registrar("1").optional().playToClient(Payload.TYPE, Payload.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> apply(payload.list(), Minecraft.getInstance())));
	}

	private static void apply(String list, Minecraft mc) {
		Set<String> s = new HashSet<>();
		for (String k : list.split(",")) if (!k.isBlank()) s.add(k.trim().toLowerCase());
		disabled = s;
		AuroraBoost.LOGGER.info("Serverregeln: gesperrt = {}", s);
		if (s.contains("freecam") && Freecam.isActive()) Freecam.toggle(mc);
		if (!s.isEmpty() && mc.player != null) {
			mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("\u00a7b[Aurora] \u00a77" + net.aurora.boost.util.Tr.get("rules.locked") + " \u00a7f" + String.join(", ", s)));
		}
	}

	public static boolean allowed(String feature) {
		return !disabled.contains(feature);
	}

	public static boolean deny(Minecraft mc, String feature) {
		if (allowed(feature)) return false;
		if (mc.player != null) mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("\u00a7b[Aurora] \u00a7c" + net.aurora.boost.util.Tr.get("rules.denied")));
		return true;
	}
}
