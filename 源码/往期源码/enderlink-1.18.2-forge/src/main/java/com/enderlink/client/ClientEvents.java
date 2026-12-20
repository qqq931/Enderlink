package com.enderlink.client;

import org.lwjgl.glfw.GLFW;

import com.enderlink.net.Net;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** 客户端事件：R 键开列表、进服拉一次状态。 */
@Mod.EventBusSubscriber(modid = "enderlink", value = net.minecraftforge.api.distmarker.Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void onKey(InputEvent.KeyInputEvent event) {
        if (ClientSetup.keyList == null) {
            return;
        }
        if (event.getAction() != GLFW.GLFW_PRESS) {
            return;
        }
        if (event.getKey() != ClientSetup.keyList.getKey().getValue()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null && mc.player != null) {
            ClientSetup.openList();
        }
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggedInEvent event) {
        ClientState.requestSync();
    }
}
