package com.enderlink.net;

import com.enderlink.EnderLink;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record InvitePayload(String ownerId, String ownerName) implements CustomPayload {
	public static final CustomPayload.Id<InvitePayload> ID = new CustomPayload.Id<>(EnderLink.id("invite"));
	public static final PacketCodec<RegistryByteBuf, InvitePayload> CODEC = PacketCodec.tuple(
			PacketCodecs.STRING, InvitePayload::ownerId,
			PacketCodecs.STRING, InvitePayload::ownerName,
			InvitePayload::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}