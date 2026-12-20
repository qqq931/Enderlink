package com.enderlink;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.enderlink.net.Net;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** EnderLink：小圈子共享末影箱。 */
@Mod(EnderLink.MODID)
public class EnderLink {

    public static final String MODID = "enderlink";
    public static final String VERSION = "1.0.0";

    public static EnderLink INSTANCE;
    public static final Logger LOG = LogManager.getLogger("EnderLink");

    @SuppressWarnings({"removal", "deprecation"})
    public EnderLink() {
        INSTANCE = this;
        // 26.1 起：mod 生命周期事件走 BusGroup，游戏事件走各事件自带的静态 BUS
        BusGroup bus = FMLJavaModLoadingContext.get().getModBusGroup();
        FMLCommonSetupEvent.getBus(bus).addListener(this::commonSetup);
        ModContainers.CONTAINERS.register(bus);
        CommonEvents.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            com.enderlink.client.ClientSetup.init(bus);
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        Config.load();
        Net.init();
    }
}
