package com.enderlink.client;

import org.lwjgl.glfw.GLFW;

import com.enderlink.ModContainers;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** 客户端装配：界面工厂、按键、事件。 */
public final class ClientSetup {

    public static KeyMapping keyList;

    private ClientSetup() {
    }

    public static void init(BusGroup bus) {
        com.enderlink.net.ClientBridge.enable();
        FMLClientSetupEvent.getBus(bus).addListener(e -> {
            MenuScreens.register(ModContainers.CHEST.get(), ScreenChest::new);
            key();
        });
        RegisterKeyMappingsEvent.BUS.addListener(ClientSetup::registerKeys);
        AddGuiOverlayLayersEvent.BUS.addListener(HudNotice::onAddLayers);
        net.minecraftforge.client.event.ContainerScreenEvent.Render.Background.BUS.addListener(e -> {
            if (e.getContainerScreen() instanceof ScreenChest) {
                ((ScreenChest) e.getContainerScreen()).drawBg(e.getGuiGraphics());
            }
        });
        ClientEvents.register();
    }

    /** 按键对象要尽早存在：注册事件可能早于客户端装配。 */
    public static KeyMapping key() {
        if (keyList == null) {
            keyList = new KeyMapping("key.enderlink.list", GLFW.GLFW_KEY_R,
                    KeyMapping.Category.register(Identifier.parse("enderlink:main")));
        }
        return keyList;
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(key());
    }

    public static void openList() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) {
            mc.setScreen(new ScreenList(null));
        }
    }

    public static void openUi(String screen) {
        Minecraft mc = Minecraft.getInstance();
        Screen target;
        if ("manage".equals(screen)) {
            target = new ScreenManage(null);
        } else if ("config".equals(screen)) {
            target = new ScreenConfig(null);
        } else if ("help".equals(screen)) {
            target = new ScreenHelp(null);
        } else {
            target = new ScreenList(null);
        }
        mc.setScreen(target);
    }
}
