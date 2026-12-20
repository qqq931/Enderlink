package com.enderlink.net;

import com.enderlink.EnderLink;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** 服务端要求客户端打开某个自定义界面（config / manage）。 */
public record UiPayload(String screen) implements CustomPayload {
	public static final CustomPayload.Id<UiPayload> ID = new CustomPayload.Id<>(EnderLink.id("ui"));
	public static final PacketCodec<RegistryByteBuf, UiPayload> CODEC =
			PacketCodec.tuple(PacketCodecs.STRING, UiPayload::screen, UiPayload::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
