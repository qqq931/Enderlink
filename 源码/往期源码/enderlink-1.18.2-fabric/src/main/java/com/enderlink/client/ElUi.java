package com.enderlink.client;

import net.minecraft.client.util.math.MatrixStack;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.sound.SoundEvents;

/** 视觉常量与绘制小工具。继承 DrawableHelper 只是为了能用它的 fill。 */
public final class ElUi extends DrawableHelper {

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

    public static TextRenderer font() {
        return MinecraftClient.getInstance().textRenderer;
    }

    /** 起止坐标版填充（内部用）。 */
    public static void area(MatrixStack ms, int x1, int y1, int x2, int y2, int color) {
        fill(ms, x1, y1, x2, y2, color);
    }

    /** 矩形：x/y 为左上角，w/h 为宽高。 */
    public static void rect(MatrixStack ms, int x, int y, int w, int h, int color) {
        fill(ms, x, y, x + w, y + h, color);
    }

    public static void shadow(MatrixStack ms, int x, int y, int w, int h) {
        rect(ms, x + 2, y + 3, w, h, 0x55000000);
        rect(ms, x + 4, y + 5, w, h, 0x33000000);
    }

    public static void panel(MatrixStack ms, int x, int y, int w, int h, int color) {
        rect(ms, x, y, w, h, color);
        frame(ms, x, y, x + w, y + h, LINE);
    }

    public static void frame(MatrixStack ms, int x1, int y1, int x2, int y2, int color) {
        area(ms, x1, y1, x2, y1 + 1, color);
        area(ms, x1, y2 - 1, x2, y2, color);
        area(ms, x1, y1, x1 + 1, y2, color);
        area(ms, x2 - 1, y1, x2, y2, color);
    }

    /** 顶部强调线，随开屏进度从左往右扫过。 */
    public static void accentLine(MatrixStack ms, int x, int y, int w, float t) {
        int len = (int) (w * t);
        if (len <= 0) {
            return;
        }
        area(ms, x, y, x + len, y + 2, ACCENT);
        area(ms, x, y, x + Math.min(len, 40), y + 2, 0x88FFFFFF);
    }

    public static void text(MatrixStack ms, String s, int x, int y, int color) {
        font().drawWithShadow(ms, s, x, y, color);
    }

    public static void centered(MatrixStack ms, String s, int cx, int y, int color) {
        font().drawWithShadow(ms, s, cx - font().getWidth(s) / 2, y, color);
    }

    public static String trim(String s, int width) {
        if (s == null) {
            return "";
        }
        if (font().getWidth(s) <= width) {
            return s;
        }
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (font().getWidth(sb.toString() + c + "...") > width) {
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
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.UI_BUTTON_CLICK, volume, pitch);
        }
    }
}
