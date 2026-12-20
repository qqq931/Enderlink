package com.enderlink.client;

import com.enderlink.net.Net;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** 登录后把本机凭证报给服务端，断线后重置。 */
@SideOnly(Side.CLIENT)
public class ClientEvents {

    private boolean handshook = false;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) {
            handshook = false;
            return;
        }
        if (!handshook) {
            handshook = true;
            NBTTagCompound data = new NBTTagCompound();
            data.setString("token", ClientIdentity.token());
            data.setString("account", ClientIdentity.account());
            Net.action("hello", data);
        }
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        handshook = false;
    }
}
