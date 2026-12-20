package com.enderlink.client;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;

/** 客户端事件：R 键开列表、进服拉一次状态。 */
public final class ClientEvents {

    private ClientEvents() {
    }

    public static void register() {
        InputEvent.Key.BUS.addListener(ClientEvents::onKey);
        ClientPlayerNetworkEvent.LoggingIn.BUS.addListener(e -> ClientState.requestSync());
    }

    public static void onKey(InputEvent.Key event) {
        if (ClientSetup.key() == null) {
            return;
        }
        if (event.getAction() != GLFW.GLFW_PRESS) {
            return;
        }
        if (event.getKey() != ClientSetup.key().getKey().getValue()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null && mc.player != null) {
            ClientSetup.openList();
        }
    }
}
