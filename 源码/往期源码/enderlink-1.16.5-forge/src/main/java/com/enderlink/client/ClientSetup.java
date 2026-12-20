package com.enderlink.client;

import org.lwjgl.glfw.GLFW;

import com.enderlink.ModContainers;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** 客户端装配：界面工厂、按键、事件。 */
public final class ClientSetup {

    public static KeyBinding keyList;

    private ClientSetup() {
    }

    public static void init() {
        net.minecraft.client.gui.ScreenManager.register(ModContainers.CHEST.get(), ScreenChest::new);
        keyList = new KeyBinding("key.enderlink.list", GLFW.GLFW_KEY_R, "key.categories.enderlink");
        ClientRegistry.registerKeyBinding(keyList);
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
