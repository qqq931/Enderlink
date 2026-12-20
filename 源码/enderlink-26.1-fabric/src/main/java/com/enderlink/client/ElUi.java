package com.enderlink.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.sounds.SoundEvents;

/** 视觉常量与绘制小工具（1.20.1 起统一走 GuiGraphicsExtractor）。 */
public final class ElUi {

    public static final int BG = 0xFF0E1218;
    public static final int PANEL = 0xFF1D2530;
    public static final int PANEL_ALT = 0xFF232D3A;
    public static final int ACCENT = 0xFF4FD1C5;
    public static final int ACCENT_DIM = 0xFF2A6F69;
    public static final int TEXT = 0xFFE6EDF3;
    public static final int TEXT_DIM = 0xFF9AA7B4;
    public static final int DANGER = 0xFFE5484D;
    public static final int GOOD = 0xFF46C07A;
    public static final int WARN = 0xFFE9B949;
    public static final int LINE = 0xFF2F3B4A;

    private ElUi() {
    }

    public static Font font() {
        return Minecraft.getInstance().font;
    }

    /** 起止坐标版填充（内部用）。 */
    public static void area(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
        g.fill(x1, y1, x2, y2, color);
    }

    /** 宽高版填充：x,y 左上角，w,h 尺寸。 */
    public static void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, color);
    }

    public static void shadow(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        rect(g, x + 2, y + 3, w, h, 0x55000000);
        rect(g, x + 4, y + 5, w, h, 0x33000000);
    }

    public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        rect(g, x, y, w, h, color);
        frame(g, x, y, x + w, y + h, LINE);
    }

    public static void frame(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
        area(g, x1, y1, x2, y1 + 1, color);
        area(g, x1, y2 - 1, x2, y2, color);
        area(g, x1, y1, x1 + 1, y2, color);
        area(g, x2 - 1, y1, x2, y2, color);
    }

    /** 顶部强调线，随开屏进度从左往右扫过。 */
    public static void accentLine(GuiGraphicsExtractor g, int x, int y, int w, float t) {
        int len = (int) (w * t);
        if (len <= 0) {
            return;
        }
        area(g, x, y, x + len, y + 2, ACCENT);
        area(g, x, y, x + Math.min(len, 40), y + 2, 0xFFFFFFFF & 0x88FFFFFF);
    }

    public static void text(GuiGraphicsExtractor g, String s, int x, int y, int color) {
        g.text(font(), s, x, y, color, true);
    }

    public static void centered(GuiGraphicsExtractor g, String s, int cx, int y, int color) {
        g.text(font(), s, cx - font().width(s) / 2, y, color, true);
    }

    public static String trim(String s, int width) {
        if (s == null) {
            return "";
        }
        if (font().width(s) <= width) {
            return s;
        }
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (font().width(sb.toString() + c + "...") > width) {
                break;
            }
            sb.append(c);
        }
        return sb + "...";
    }

    public static float progress(long start, int durationMs) {
        float t = (System.currentTimeMillis() - start) / (float) durationMs;
        if (t < 0f) {
            t = 0f;
        }
        if (t > 1f) {
            t = 1f;
        }
        return t * t * (3f - 2f * t);
    }

    public static int mix(int a, int b, float t) {
        int aa = (a >> 24) & 0xFF;
        int ar = (a >> 16) & 0xFF;
        int ag = (a >> 8) & 0xFF;
        int ab = a & 0xFF;
        int ba = (b >> 24) & 0xFF;
        int br = (b >> 16) & 0xFF;
        int bg = (b >> 8) & 0xFF;
        int bb = b & 0xFF;
        int ca = (int) (aa + (ba - aa) * t);
        int cr = (int) (ar + (br - ar) * t);
        int cg = (int) (ag + (bg - ag) * t);
        int cb = (int) (ab + (bb - ab) * t);
        return (ca << 24) | (cr << 16) | (cg << 8) | cb;
    }

    public static void click() {
        play(1.4f, 0.9f);
    }

    public static void blip() {
        play(0.8f, 0.7f);
    }

    public static void playBlip() {
        blip();
    }

    private static void play(float pitch, float volume) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), volume, pitch);
        }
    }
}
