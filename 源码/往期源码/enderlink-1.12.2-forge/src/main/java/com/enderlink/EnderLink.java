package com.enderlink;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;

@Mod(modid = EnderLink.MODID, name = EnderLink.NAME, version = EnderLink.VERSION,
        acceptedMinecraftVersions = "[1.12,1.13)", acceptableRemoteVersions = "*")
public class EnderLink {

    public static final String MODID = "enderlink";
    public static final String NAME = "EnderLink";
    public static final String VERSION = "1.0.0";

    @Mod.Instance(MODID)
    public static EnderLink instance;

    @SidedProxy(clientSide = "com.enderlink.client.ClientProxy", serverSide = "com.enderlink.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        proxy.serverStarting(event);
    }
}
