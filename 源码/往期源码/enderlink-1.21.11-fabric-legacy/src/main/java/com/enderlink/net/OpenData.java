package com.enderlink.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Uuids;

import java.util.UUID;

public record OpenData(UUID owner, String ownerName, boolean own) {
	public static final PacketCodec<RegistryByteBuf, OpenData> PACKET_CODEC = PacketCodec.tuple(
			Uuids.PACKET_CODEC, OpenData::owner,
			PacketCodecs.STRING, OpenData::ownerName,
			PacketCodecs.BOOLEAN, OpenData::own,
			OpenData::new);
}