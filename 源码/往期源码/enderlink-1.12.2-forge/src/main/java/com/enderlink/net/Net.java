package com.enderlink.net;

import com.enderlink.EnderLink;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class Net {

    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(EnderLink.MODID);

    private Net() {
    }

    public static void init() {
        CHANNEL.registerMessage(MsgC2S.Handler.class, MsgC2S.class, 0, Side.SERVER);
        CHANNEL.registerMessage(MsgS2C.Handler.class, MsgS2C.class, 1, Side.CLIENT);
    }

    public static void send(EntityPlayerMP player, int type, NBTTagCompound data) {
        CHANNEL.sendTo(new MsgS2C(type, data), player);
    }

    public static void action(String action, NBTTagCompound data) {
        CHANNEL.sendToServer(new MsgC2S(action, data));
    }
}
