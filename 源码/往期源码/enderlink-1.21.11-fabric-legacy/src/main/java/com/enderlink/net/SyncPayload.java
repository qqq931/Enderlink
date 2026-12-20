package com.enderlink.net;

import com.enderlink.EnderLink;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record SyncPayload(String json) implements CustomPayload {
	public static final CustomPayload.Id<SyncPayload> ID = new CustomPayload.Id<>(EnderLink.id("sync"));
	public static final PacketCodec<RegistryByteBuf, SyncPayload> CODEC =
			PacketCodec.tuple(PacketCodecs.STRING, SyncPayload::json, SyncPayload::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}