package com.enderlink.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** 屏幕顶部的红框提示：左侧红底叉号 + 高对比红字。 */
@SideOnly(Side.CLIENT)
public class HudNotice {

    private static final long DURATION = 2400L;

    private static String item = "";
    private static long until = 0L;

    public static void show(String itemName) {
        item = itemName == null ? "" : itemName;
        until = System.currentTimeMillis() + DURATION;
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Text event) {
        long now = System.currentTimeMillis();
        if (now > until || item.isEmpty()) {
            return;
        }
        long left = until - now;
        float fade = left > 400 ? 1f : left / 400f;

        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution res = event.getResolution();
        int sw = res.getScaledWidth();

        String head = Tr.s("el.hud.blocked");
        String name = item;
        int w = 34 + mc.fontRenderer.getStringWidth(head) + 4 + mc.fontRenderer.getStringWidth(name);
        w = Math.min(w, sw - 20);
        int x = (sw - w) / 2;
        int y = Math.max(24, res.getScaledHeight() / 5);
        int h = 18;

        int bg = withAlpha(0xF0120505, fade);
        int edge = withAlpha(0xFFFF4D4D, fade);
        // 外发光感：两层描边
        ElUi.rect(x - 1, y - 1, w + 2, h + 2, withAlpha(0x33FF4D4D, fade));
        ElUi.rect(x, y, w, h, bg);
        ElUi.outline(x, y, w, h, edge);

        // 左侧叉号块
        ElUi.rect(x + 3, y + 3, 12, 12, withAlpha(0xFFFF3B3B, fade));
        int cross = withAlpha(0xFFFFFFFF, fade);
        mc.fontRenderer.drawString("x", x + 6, y + 4, cross);

        int tx = x + 20;
        mc.fontRenderer.drawString(head, tx, y + 5, withAlpha(0xFFFF6B6B, fade));
        mc.fontRenderer.drawString(name, tx + mc.fontRenderer.getStringWidth(head) + 4, y + 5, withAlpha(0xFFFFFFFF, fade));
    }

    private static int withAlpha(int color, float alpha) {
        int a = (int) (((color >> 24) & 0xFF) * Math.max(0f, Math.min(1f, alpha)));
        return (a << 24) | (color & 0x00FFFFFF);
    }
}
