package com.enderlink.client;

import org.lwjgl.glfw.GLFW;

import com.enderlink.ModContainers;
import com.enderlink.net.Net;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;

/** 客户端装配：网络、界面工厂、R 键、进服同步、右下角提示。 */
public final class EnderLinkClient implements ClientModInitializer {

    public static KeyBinding keyList;

    @Override
    public void onInitializeClient() {
        Net.registerClient();
        ScreenRegistry.register(ModContainers.CHEST, ScreenChest::new);

        keyList = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.enderlink.list",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.enderlink"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (keyList.wasPressed()) {
                if (client.currentScreen == null && client.player != null) {
                    client.openScreen(new ScreenList(null));
                }
            }
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> ClientState.requestSync());
        HudRenderCallback.EVENT.register((ms, tickDelta) -> HudNotice.render(ms));
    }

    public static void openList() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.currentScreen == null) {
            mc.openScreen(new ScreenList(null));
        }
    }
}
