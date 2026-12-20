package com.enderlink.client;

import org.lwjgl.glfw.GLFW;

import com.enderlink.ModContainers;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** 客户端装配：界面工厂、按键、事件。 */
public final class ClientSetup {

    public static KeyMapping keyList;

    private ClientSetup() {
    }

    public static void init() {
        net.minecraft.client.gui.screens.MenuScreens.register(ModContainers.CHEST.get(), ScreenChest::new);
        key();
    }

    /** 按键对象要尽早存在：注册事件可能早于客户端装配。 */
    public static KeyMapping key() {
        if (keyList == null) {
            keyList = new KeyMapping("key.enderlink.list", GLFW.GLFW_KEY_R, "key.categories.enderlink");
        }
        return keyList;
    }

    /** 1.19 起按键改在模组总线的这个事件里注册。 */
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
