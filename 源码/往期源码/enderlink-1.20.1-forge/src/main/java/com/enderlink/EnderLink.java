package com.enderlink;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.enderlink.net.Net;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** EnderLink：小圈子共享末影箱。 */
@Mod(EnderLink.MODID)
public class EnderLink {

    public static final String MODID = "enderlink";
    public static final String VERSION = "1.0.0";

    public static EnderLink INSTANCE;
    public static final Logger LOG = LogManager.getLogger("EnderLink");

    public EnderLink() {
        INSTANCE = this;
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::commonSetup);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::clientSetup);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::registerKeys);
        ModContainers.CONTAINERS.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.register(new CommonEvents());
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        Config.load();
        Net.init();
    }

    private void clientSetup(FMLClientSetupEvent event) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.enderlink.client.ClientSetup.init());
    }

    private void registerKeys(net.minecraftforge.client.event.RegisterKeyMappingsEvent event) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.enderlink.client.ClientSetup.registerKeys(event));
    }
}
