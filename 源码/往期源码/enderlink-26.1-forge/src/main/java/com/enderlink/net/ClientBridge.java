package com.enderlink.net;

import net.minecraft.nbt.CompoundTag;

/** 客户端/服务端解耦入口：服务端加载时不会碰到任何客户端类。 */
public final class ClientBridge {

    private static boolean client;

    private ClientBridge() {
    }

    /** 只在客户端（ClientSetup.init）里调用一次。 */
    public static void enable() {
        client = true;
    }

    public static void dispatch(int type, CompoundTag data) {
        if (!client) {
            return;
        }
        ClientDispatch.run(type, data);
    }

    /** 由客户端包实现，避免 Net 直接引用客户端类。 */
    public interface ClientDispatch {
        static void run(int type, CompoundTag data) {
            net.minecraft.client.Minecraft.getInstance().execute(
                    () -> com.enderlink.client.ClientState.handle(type, data));
        }
    }
}
