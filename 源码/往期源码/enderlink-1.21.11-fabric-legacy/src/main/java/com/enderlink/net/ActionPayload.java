package com.enderlink.net;

import com.enderlink.EnderLink;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record ActionPayload(String action, String arg, String extra, int value) implements CustomPayload {
	public static final CustomPayload.Id<ActionPayload> ID = new CustomPayload.Id<>(EnderLink.id("action"));
	public static final PacketCodec<RegistryByteBuf, ActionPayload> CODEC = PacketCodec.tuple(
			PacketCodecs.STRING, ActionPayload::action,
			PacketCodecs.STRING, ActionPayload::arg,
			PacketCodecs.STRING, ActionPayload::extra,
			PacketCodecs.INTEGER, ActionPayload::value,
			ActionPayload::new);

	public static ActionPayload of(String action, String arg) {
		return new ActionPayload(action, arg, "", 0);
	}

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}