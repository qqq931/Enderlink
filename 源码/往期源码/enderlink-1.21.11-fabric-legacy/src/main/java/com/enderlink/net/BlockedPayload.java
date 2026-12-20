package com.enderlink.net;

import com.enderlink.EnderLink;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** 客户端拒绝一次被禁物品的操作时，服务端回一条屏幕提示。 */
public record BlockedPayload(String itemName) implements CustomPayload {
	public static final CustomPayload.Id<BlockedPayload> ID = new CustomPayload.Id<>(EnderLink.id("blocked"));
	public static final PacketCodec<RegistryByteBuf, BlockedPayload> CODEC =
			PacketCodec.tuple(PacketCodecs.STRING, BlockedPayload::itemName, BlockedPayload::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
