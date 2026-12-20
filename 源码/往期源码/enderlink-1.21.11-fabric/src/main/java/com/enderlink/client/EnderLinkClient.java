package com.enderlink.client;

import org.lwjgl.glfw.GLFW;

import com.enderlink.ModContainers;
import com.enderlink.net.Net;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;

/** 客户端装配：网络、界面工厂、R 键、进服同步、右下角提示。 */
public final class EnderLinkClient implements ClientModInitializer {

    public static KeyBinding keyList;

    @Override
    public void onInitializeClient() {
        Net.registerClient();
        HandledScreens.register(ModContainers.CHEST, ScreenChest::new);

        // 1.21.11 的按键分类已经改成注册表对象，不能再传字符串键
        keyList = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.enderlink.list",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R,
                KeyBinding.Category.create(net.minecraft.util.Identifier.of("enderlink", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (keyList.wasPressed()) {
                if (client.currentScreen == null && client.player != null) {
                    client.setScreen(new ScreenList(null));
                }
            }
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> ClientState.requestSync());
        HudRenderCallback.EVENT.register((ms, tickDelta) -> HudNotice.render(ms));
    }

    public static void openList() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.currentScreen == null) {
            mc.setScreen(new ScreenList(null));
        }
    }
}
