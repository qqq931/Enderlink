package com.enderlink.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/** 右下角轻提示：某件东西被箱主禁取时，点一下也不给拿，就在这儿说一声。 */
public final class HudNotice {

    private HudNotice() {
    }

    public static void render(DrawContext ms) {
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

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getWindow() == null) {
            return;
        }
        String head = Tr.s("el.hud.blocked.title");
        String body = Tr.s("el.hud.blocked.body", itemName(ClientState.blockedItem));
        int w = Math.max(ElUi.font().getWidth(head), ElUi.font().getWidth(body)) + 24;
        int h = 34;
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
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
            Identifier key = Identifier.tryParse(id);
            if (key == null) {
                return id;
            }
            Item item = Registries.ITEM.get(key);
            if (item != null) {
                return Text.translatable(item.getTranslationKey()).getString();
            }
        } catch (Throwable ignored) {
        }
        return id;
    }
}
