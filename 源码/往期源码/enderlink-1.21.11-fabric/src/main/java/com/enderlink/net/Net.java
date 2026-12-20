package com.enderlink.net;

import com.enderlink.EnderLink;
import com.enderlink.ServerHandler;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** 单通道网络层：C2S 动作请求 + S2C 状态推送（1.21 的自定义载荷方式）。 */
public final class Net {

    public static final int SYNC = 0;
    public static final int OPEN = 1;
    public static final int BLOCKED = 2;
    public static final int UI = 5;
    public static final int IDENTITY = 4;

    private Net() {
    }

    /** 一个载荷走双向：type 给客户端分流，action 给服务端分流。 */
    public record Payload(int type, String action, NbtCompound data) implements CustomPayload {

        public static final CustomPayload.Id<Payload> ID =
                new CustomPayload.Id<Payload>(Identifier.of(EnderLink.MODID, "main"));

        /** 1.21 的 NbtCompound 没有现成包头编解码，直接借用缓冲区读写。 */
        public static final PacketCodec<RegistryByteBuf, NbtCompound> NBT =
                PacketCodec.of((value, buf) -> buf.writeNbt(value), buf -> {
                    NbtCompound n = buf.readNbt();
                    return n == null ? new NbtCompound() : n;
                });

        public static final PacketCodec<RegistryByteBuf, Payload> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, Payload::type,
                PacketCodecs.STRING, Payload::action,
                NBT, Payload::data,
                (type, action, data) -> new Payload(type, action, data));

        public Payload(int type, NbtCompound data) {
            this(type, "", data == null ? new NbtCompound() : data);
        }

        @Override
        public CustomPayload.Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** 服务端注册：一个包，动作名 + NBT。 */
    public static void registerServer() {
        PayloadTypeRegistry.playC2S().register(Payload.ID, Payload.CODEC);
        PayloadTypeRegistry.playS2C().register(Payload.ID, Payload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Payload.ID, (payload, context) ->
                context.server().execute(() -> ServerHandler.handle(context.player(), payload.action(), payload.data())));
    }

    /** 客户端注册：类型 + NBT。 */
    @Environment(EnvType.CLIENT)
    public static void registerClient() {
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(Payload.ID,
                (payload, context) -> context.client().execute(
                        () -> com.enderlink.client.ClientState.handle(payload.type(), payload.data())));
    }

    public static void send(ServerPlayerEntity player, int type, NbtCompound data) {
        ServerPlayNetworking.send(player, new Payload(type, data));
    }

    @Environment(EnvType.CLIENT)
    public static void action(String action, NbtCompound data) {
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
                new Payload(0, action == null ? "" : action, data == null ? new NbtCompound() : data));
    }
}
