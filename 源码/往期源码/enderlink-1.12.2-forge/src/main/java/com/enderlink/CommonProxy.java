package com.enderlink;

import java.io.File;

import com.enderlink.net.Net;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;

public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {
        Config.load(new File(event.getModConfigurationDirectory(), "enderlink.cfg"));
        Net.init();
        NetworkRegistry.INSTANCE.registerGuiHandler(EnderLink.instance, new GuiHandler());
        MinecraftForge.EVENT_BUS.register(new CommonEvents());
    }

    public void init(FMLInitializationEvent event) {
    }

    public void postInit(FMLPostInitializationEvent event) {
    }

    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandEnderLink());
    }

    /** 客户端实现；服务端空实现。 */
    public void handleS2C(int type, NBTTagCompound data) {
    }

    public Object createClientContainer(EntityPlayer player, IInventory dummy) {
        return null;
    }

    public Object createChestGui(EntityPlayer player) {
        return null;
    }
}
