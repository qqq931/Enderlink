package com.enderlink.client;

import com.enderlink.ModContainers;
import com.enderlink.net.Net;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** 客户端装配：网络、界面工厂、R 键、进服同步、右下角提示。 */
public final class EnderLinkClient implements ClientModInitializer {

    public static KeyMapping keyList;

    @Override
    public void onInitializeClient() {
        Net.registerClient();
        EnderLinkScreenHook.register(ModContainers.CHEST);

        // 26.x 的按键分类是注册表对象，不再传字符串
        // 26.3 的 Type.KEYBOARD 吃的是 USB HID 键码（原版 key.forward=26 即 W），
        // 不是 GLFW 键值；R 对应 InputConstants.KEY_R
        keyList = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.enderlink.list",
                com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD,
                com.mojang.blaze3d.platform.InputConstants.KEY_R,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("enderlink", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (keyList.consumeClick()) {
                if (client.gui.screen() == null && client.player != null) {
                    client.setScreenAndShow(new ScreenList(null));
                }
            }
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> ClientState.requestSync());
        HudNotice.register();
    }

    public static void openList() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() == null) {
            mc.setScreenAndShow(new ScreenList(null));
        }
    }

    public static void openUi(String screen) {
        Minecraft mc = Minecraft.getInstance();
        if ("manage".equals(screen)) {
            mc.setScreenAndShow(new ScreenManage(null));
        } else if ("config".equals(screen)) {
            mc.setScreenAndShow(new ScreenConfig(null));
        } else if ("help".equals(screen)) {
            mc.setScreenAndShow(new ScreenHelp(null));
        } else {
            mc.setScreenAndShow(new ScreenList(null));
        }
    }
}
