package com.enderlink.net;

import com.enderlink.EnderLink;
import com.enderlink.ServerHandler;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;

/** 单通道网络层：C2S 动作请求 + S2C 状态推送（Fabric 自定义载荷）。 */
public final class Net {

    public static final int SYNC = 0;
    public static final int OPEN = 1;
    public static final int BLOCKED = 2;
    public static final int UI = 5;
    public static final int IDENTITY = 4;

    private Net() {
    }

    /** 服务端注册接收器：一个包，动作名 + NBT。 */
    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(EnderLink.CHANNEL, (server, player, handler, buf, sender) -> {
            String action = buf.readString(64);
            NbtCompound data = buf.readNbt();
            final NbtCompound d = data == null ? new NbtCompound() : data;
            server.execute(() -> ServerHandler.handle(player, action, d));
        });
    }

    /** 客户端注册接收器：类型 + NBT。 */
    @Environment(EnvType.CLIENT)
    public static void registerClient() {
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(EnderLink.CHANNEL,
                (client, handler, buf, sender) -> {
                    int type = buf.readInt();
                    NbtCompound data = buf.readNbt();
                    final NbtCompound d = data == null ? new NbtCompound() : data;
                    client.execute(() -> com.enderlink.client.ClientState.handle(type, d));
                });
    }

    public static void send(ServerPlayerEntity player, int type, NbtCompound data) {
        PacketByteBuf buf = new PacketByteBuf(io.netty.buffer.Unpooled.buffer());
        buf.writeInt(type);
        buf.writeNbt(data == null ? new NbtCompound() : data);
        ServerPlayNetworking.send(player, EnderLink.CHANNEL, buf);
    }

    @Environment(EnvType.CLIENT)
    public static void action(String action, NbtCompound data) {
        PacketByteBuf buf = new PacketByteBuf(io.netty.buffer.Unpooled.buffer());
        buf.writeString(action == null ? "" : action, 64);
        buf.writeNbt(data == null ? new NbtCompound() : data);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(EnderLink.CHANNEL, buf);
    }
}
