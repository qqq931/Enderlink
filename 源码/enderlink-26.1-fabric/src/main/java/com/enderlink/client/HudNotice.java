package com.enderlink.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** 右下角轻提示：某件东西被箱主禁取时，点一下也不给拿，就在这儿说一声。 */
public final class HudNotice implements HudElement {

    private HudNotice() {
    }

    /** 客户端入口里调一次。 */
    public static void register() {
        try {
            HudElementRegistry.addLast(
                    Identifier.fromNamespaceAndPath("enderlink", "hud_notice"), new HudNotice());
        } catch (Throwable t) {
            System.err.println("[enderlink] HUD 提示层未注册: " + t);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ms, DeltaTracker dt) {
        try {
            render(ms);
        } catch (Throwable ignored) {
        }
    }

    private static void render(GuiGraphicsExtractor ms) {
        if (ClientState.blockedItem == null || ClientState.blockedItem.isEmpty()) {
            return;
        }
        int keep = 24;
        try {
            String v = ClientState.config.get("hudDuration");
            if (v != null && !v.isEmpty()) {
                keep = Math.max(1, Integer.parseInt(v.trim()));
            }
        } catch (RuntimeException ignored) {
        }
        long dt = System.currentTimeMillis() - ClientState.blockedAt;
        long total = keep * 1000L;
        if (dt > total) {
            ClientState.blockedItem = "";
            return;
        }
        float t = 1f;
        if (dt < 200) {
            t = dt / 200f;
        } else if (dt > total - 350) {
            t = Math.max(0f, (total - dt) / 350f);
        }
        if (!ClientState.config.isEmpty() && "false".equalsIgnoreCase(ClientState.config.get("hudEnabled"))) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.getWindow() == null) {
            return;
        }
        String head = Tr.s("el.hud.blocked.title");
        String body = Tr.s("el.hud.blocked.body", itemName(ClientState.blockedItem));
        int w = Math.max(ElUi.font().width(head), ElUi.font().width(body)) + 24;
        int h = 34;
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        int x = sw - w - 8 + (int) ((1f - t) * 16f);
        int y = sh - h - 10;

        ElUi.shadow(ms, x, y, w, h);
        ElUi.panel(ms, x, y, w, h, 0xF010141A);
        ElUi.rect(ms, x, y, 3, h, ElUi.DANGER);
        ElUi.text(ms, head, x + 10, y + 7, ElUi.DANGER);
        ElUi.text(ms, ElUi.trim(body, w - 18), x + 10, y + 19, ElUi.TEXT_DIM);
    }

    private static String itemName(String id) {
        try {
            net.minecraft.core.Holder<net.minecraft.world.item.Item> holder = BuiltInRegistries.ITEM
                    .get(Identifier.parse(id)).orElse(null);
            if (holder != null) {
                return Component.translatable(holder.value().getDescriptionId()).getString();
            }
        } catch (Throwable ignored) {
        }
        return id;
    }
}
