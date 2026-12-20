package com.enderlink.net;

import com.enderlink.EnderLink;
import com.enderlink.ServerHandler;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** 单通道网络层：C2S 动作请求 + S2C 状态推送（26.x 自定义载荷）。 */
public final class Net {

    private Net() {
    }

    /** 一个载荷走双向：kind 给客户端分流，action 给服务端分流。 */
    public record Payload(int kind, String action, CompoundTag data) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<Payload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(EnderLink.MODID, "main"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Payload::kind,
                ByteBufCodecs.STRING_UTF8, Payload::action,
                ByteBufCodecs.COMPOUND_TAG, Payload::data,
                Payload::new);

        public Payload(int kind, CompoundTag data) {
            this(kind, "", data == null ? new CompoundTag() : data);
        }

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** 服务端注册：一个包，动作名 + NBT。 */
    public static void registerServer() {
        PayloadTypeRegistry.serverboundPlay().register(Payload.TYPE, Payload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Payload.TYPE, (payload, ctx) ->
                ctx.server().execute(() -> ServerHandler.handle(ctx.player(), payload.action(), payload.data())));
    }

    /** 客户端注册：只在客户端入口调用一次。 */
    @Environment(EnvType.CLIENT)
    public static void registerClient() {
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(Payload.TYPE,
                (payload, ctx) -> ctx.client().execute(
                        () -> com.enderlink.client.ClientState.handle(payload.kind(), payload.data())));
    }

    public static void send(ServerPlayer player, int type, CompoundTag data) {
        ServerPlayNetworking.send(player, new Payload(type, data));
    }

    @Environment(EnvType.CLIENT)
    public static void action(String action, CompoundTag data) {
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
                new Payload(0, action == null ? "" : action, data == null ? new CompoundTag() : data));
    }

    /** S2C 类型常量（客户端按它分流）。 */
    public static final class S2C {

        public static final int SYNC = 0;
        public static final int OPEN = 1;
        public static final int BLOCKED = 2;
        public static final int IDENTITY = 6;
        public static final int UI = 5;

        private S2C() {
        }
    }
}
