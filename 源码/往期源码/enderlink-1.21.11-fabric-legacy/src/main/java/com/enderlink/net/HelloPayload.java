package com.enderlink.net;

import com.enderlink.EnderLink;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** 客户端登录后把自己的设备凭证报给服务端（离线服用来防顶号）。 */
public record HelloPayload(String token) implements CustomPayload {
	public static final CustomPayload.Id<HelloPayload> ID = new CustomPayload.Id<>(EnderLink.id("hello"));
	public static final PacketCodec<RegistryByteBuf, HelloPayload> CODEC =
			PacketCodec.tuple(PacketCodecs.STRING, HelloPayload::token, HelloPayload::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
