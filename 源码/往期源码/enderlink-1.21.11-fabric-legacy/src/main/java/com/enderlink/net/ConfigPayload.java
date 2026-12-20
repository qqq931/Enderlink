package com.enderlink.net;

import com.enderlink.EnderLink;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** 服务端把当前配置推给客户端。 */
public record ConfigPayload(String json) implements CustomPayload {
	public static final CustomPayload.Id<ConfigPayload> ID = new CustomPayload.Id<>(EnderLink.id("config"));
	public static final PacketCodec<RegistryByteBuf, ConfigPayload> CODEC =
			PacketCodec.tuple(PacketCodecs.STRING, ConfigPayload::json, ConfigPayload::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
