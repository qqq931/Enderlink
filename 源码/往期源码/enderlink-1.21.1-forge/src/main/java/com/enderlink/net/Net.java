package com.enderlink.net;

import com.enderlink.EnderLink;
import com.enderlink.ServerHandler;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkProtocol;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

/** 单通道网络层：C2S 动作请求 + S2C 状态推送。 */
public final class Net {

    private static final int VERSION = 1;
    public static SimpleChannel CHANNEL;

    private Net() {
    }

    public static void init() {
        CHANNEL = ChannelBuilder.named(ResourceLocation.fromNamespaceAndPath(EnderLink.MODID, "main"))
                .networkProtocolVersion(VERSION)
                .acceptedVersions(Channel.VersionTest.exact(VERSION))
                .simpleChannel();
        CHANNEL.messageBuilder(C2S.class, 0, NetworkProtocol.PLAY)
                .encoder(C2S::encode)
                .decoder(C2S::decode)
                .consumerMainThread(C2S::handle)
                .add();
        CHANNEL.messageBuilder(S2C.class, 1, NetworkProtocol.PLAY)
                .encoder(S2C::encode)
                .decoder(S2C::decode)
                .consumerMainThread(S2C::handle)
                .add();
        CHANNEL.build();
    }

    public static void send(ServerPlayer player, int type, CompoundTag data) {
        CHANNEL.send(new S2C(type, data), PacketDistributor.PLAYER.with(player));
    }

    public static void action(String action, CompoundTag data) {
        CHANNEL.send(new C2S(action, data), PacketDistributor.SERVER.noArg());
    }

    /** 客户端 -> 服务端。 */
    public static class C2S {

        public String action = "";
        public CompoundTag data = new CompoundTag();

        public C2S() {
        }

        public C2S(String action, CompoundTag data) {
            this.action = action == null ? "" : action;
            this.data = data == null ? new CompoundTag() : data;
        }

        public static void encode(C2S msg, FriendlyByteBuf buf) {
            buf.writeUtf(msg.action, 64);
            buf.writeNbt(msg.data);
        }

        public static C2S decode(FriendlyByteBuf buf) {
            C2S msg = new C2S();
            msg.action = buf.readUtf(64);
            CompoundTag tag = buf.readNbt();
            msg.data = tag == null ? new CompoundTag() : tag;
            return msg;
        }

        public static void handle(C2S msg, CustomPayloadEvent.Context ctx) {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                ctx.enqueueWork(() -> ServerHandler.handle(player, msg.action, msg.data));
            }
            ctx.setPacketHandled(true);
        }
    }

    /** 服务端 -> 客户端。 */
    public static class S2C {

        public static final int SYNC = 0;
        public static final int OPEN = 1;
        public static final int BLOCKED = 2;
        public static final int UI = 5;

        public int type;
        public CompoundTag data = new CompoundTag();

        public S2C() {
        }

        public S2C(int type, CompoundTag data) {
            this.type = type;
            this.data = data == null ? new CompoundTag() : data;
        }

        public static void encode(S2C msg, FriendlyByteBuf buf) {
            buf.writeInt(msg.type);
            buf.writeNbt(msg.data);
        }

        public static S2C decode(FriendlyByteBuf buf) {
            S2C msg = new S2C();
            msg.type = buf.readInt();
            CompoundTag tag = buf.readNbt();
            msg.data = tag == null ? new CompoundTag() : tag;
            return msg;
        }

        public static void handle(S2C msg, CustomPayloadEvent.Context ctx) {
            ctx.setPacketHandled(true);
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Minecraft.getInstance().execute(
                    () -> com.enderlink.client.ClientState.handle(msg.type, msg.data)));
        }
    }
}
