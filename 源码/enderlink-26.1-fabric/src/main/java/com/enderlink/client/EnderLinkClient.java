package com.enderlink.client;

import org.lwjgl.glfw.GLFW;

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
        keyList = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.enderlink.list",
                com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("enderlink", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (keyList.consumeClick()) {
                if (client.screen == null && client.player != null) {
                    client.setScreen(new ScreenList(null));
                }
            }
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> ClientState.requestSync());
        HudNotice.register();
    }

    public static void openList() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) {
            mc.setScreen(new ScreenList(null));
        }
    }

    public static void openUi(String screen) {
        Minecraft mc = Minecraft.getInstance();
        if ("manage".equals(screen)) {
            mc.setScreen(new ScreenManage(null));
        } else if ("config".equals(screen)) {
            mc.setScreen(new ScreenConfig(null));
        } else if ("help".equals(screen)) {
            mc.setScreen(new ScreenHelp(null));
        } else {
            mc.setScreen(new ScreenList(null));
        }
    }
}
