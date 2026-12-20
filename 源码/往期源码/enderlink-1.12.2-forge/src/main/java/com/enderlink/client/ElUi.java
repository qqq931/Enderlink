package com.enderlink.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;

/** 一套极简扁平绘制工具，避免依赖任何贴图资源。 */
public final class ElUi {

    public static final int PANEL = 0xF014161B;
    public static final int PANEL_EDGE = 0xFF2C313C;
    public static final int CARD = 0xFF1B1F27;
    public static final int CARD_HOVER = 0xFF232936;
    public static final int ACCENT = 0xFF5AD1A0;
    public static final int ACCENT_DIM = 0x555AD1A0;
    public static final int TEXT = 0xFFEDEFF2;
    public static final int TEXT_DIM = 0xFF98A0AE;
    public static final int DANGER = 0xFFFF6B6B;
    public static final int OK = 0xFF6BCB77;
    public static final int WARN = 0xFFFFC857;

    private ElUi() {
    }

    public static void rect(int x, int y, int w, int h, int color) {
        Gui.drawRect(x, y, x + w, y + h, color);
    }

    public static void outline(int x, int y, int w, int h, int color) {
        Gui.drawRect(x, y, x + w, y, color);
        Gui.drawRect(x, y + h - 1, x + w, y + h, color);
        Gui.drawRect(x, y, x + 1, y + h, color);
        Gui.drawRect(x + w - 1, y, x + w, y + h, color);
    }

    /** 带 1px 边框的面板，顶部一条强调线。 */
    public static void panel(int x, int y, int w, int h, float accentProgress) {
        rect(x, y, w, h, PANEL);
        outline(x, y, w, h, PANEL_EDGE);
        int lineW = (int) (w * Math.max(0f, Math.min(1f, accentProgress)));
        if (lineW > 0) {
            rect(x, y, lineW, 2, ACCENT);
        }
    }

    public static void text(String s, int x, int y, int color) {
        Minecraft.getMinecraft().fontRenderer.drawString(s, x, y, color, false);
    }

    public static void textShadow(String s, int x, int y, int color) {
        Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(s, x, y, color);
    }

    public static int textWidth(String s) {
        return Minecraft.getMinecraft().fontRenderer.getStringWidth(s);
    }

    public static void textCenter(String s, int cx, int y, int color) {
        text(s, cx - textWidth(s) / 2, y, color);
    }

    public static void textRight(String s, int right, int y, int color) {
        text(s, right - textWidth(s), y, color);
    }

    public static String ellipsis(String s, int maxWidth) {
        if (textWidth(s) <= maxWidth) {
            return s;
        }
        String out = s;
        while (out.length() > 1 && textWidth(out + "…") > maxWidth) {
            out = out.substring(0, out.length() - 1);
        }
        return out + "…";
    }

    public static float ease(float t) {
        t = Math.max(0f, Math.min(1f, t));
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }
}
