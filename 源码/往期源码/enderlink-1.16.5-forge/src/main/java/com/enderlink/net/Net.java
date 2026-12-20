package com.enderlink.net;

import java.util.function.Supplier;

import com.enderlink.EnderLink;
import com.enderlink.ServerHandler;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

/** 单通道网络层：C2S 动作请求 + S2C 状态推送。 */
public final class Net {

    private static final String VERSION = "1";
    public static SimpleChannel CHANNEL;

    private Net() {
    }

    public static void init() {
        CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(EnderLink.MODID, "main"),
                () -> VERSION, VERSION::equals, VERSION::equals);
        CHANNEL.registerMessage(0, C2S.class, C2S::encode, C2S::decode, C2S::handle);
        CHANNEL.registerMessage(1, S2C.class, S2C::encode, S2C::decode, S2C::handle);
    }

    public static void send(ServerPlayerEntity player, int type, CompoundNBT data) {
        CHANNEL.send(net.minecraftforge.fml.network.PacketDistributor.PLAYER.with(() -> player),
                new S2C(type, data));
    }

    public static void action(String action, CompoundNBT data) {
        CHANNEL.sendToServer(new C2S(action, data));
    }

    /** 客户端 -> 服务端。 */
    public static class C2S {

        public String action = "";
        public CompoundNBT data = new CompoundNBT();

        public C2S() {
        }

        public C2S(String action, CompoundNBT data) {
            this.action = action == null ? "" : action;
            this.data = data == null ? new CompoundNBT() : data;
        }

        public static void encode(C2S msg, PacketBuffer buf) {
            buf.writeUtf(msg.action, 64);
            buf.writeNbt(msg.data);
        }

        public static C2S decode(PacketBuffer buf) {
            C2S msg = new C2S();
            msg.action = buf.readUtf(64);
            CompoundNBT tag = buf.readNbt();
            msg.data = tag == null ? new CompoundNBT() : tag;
            return msg;
        }

        public static void handle(C2S msg, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            ServerPlayerEntity player = c.getSender();
            if (player != null && player.server != null) {
                player.server.execute(() -> ServerHandler.handle(player, msg.action, msg.data));
            }
            c.setPacketHandled(true);
        }
    }

    /** 服务端 -> 客户端。 */
    public static class S2C {

        public static final int SYNC = 0;
        public static final int OPEN = 1;
        public static final int BLOCKED = 2;
        public static final int UI = 5;

        public int type;
        public CompoundNBT data = new CompoundNBT();

        public S2C() {
        }

        public S2C(int type, CompoundNBT data) {
            this.type = type;
            this.data = data == null ? new CompoundNBT() : data;
        }

        public static void encode(S2C msg, PacketBuffer buf) {
            buf.writeInt(msg.type);
            buf.writeNbt(msg.data);
        }

        public static S2C decode(PacketBuffer buf) {
            S2C msg = new S2C();
            msg.type = buf.readInt();
            CompoundNBT tag = buf.readNbt();
            msg.data = tag == null ? new CompoundNBT() : tag;
            return msg;
        }

        public static void handle(S2C msg, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.setPacketHandled(true);
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Minecraft.getInstance().execute(
                    () -> com.enderlink.client.ClientState.handle(msg.type, msg.data)));
        }
    }
}
