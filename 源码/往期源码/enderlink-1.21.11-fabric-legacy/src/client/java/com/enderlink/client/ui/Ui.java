package com.enderlink.client.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

/** 统一的绘制工具：圆角卡片、投影、渐变、扫光、叉号、配色插值。 */
public final class Ui {
	private Ui() {
	}

	public static void shadow(DrawContext context, int x1, int y1, int x2, int y2, int alpha) {
		int color = (MathHelper.clamp(alpha, 0, 255) << 24);
		roundFill(context, x1 + 2, y1 + 3, x2 + 2, y2 + 3, color);
	}

	public static void card(DrawContext context, int x1, int y1, int x2, int y2, int border, int fill) {
		roundFill(context, x1, y1, x2, y2, border);
		roundFill(context, x1 + 1, y1 + 1, x2 - 1, y2 - 1, fill);
	}

	public static void roundFill(DrawContext context, int x1, int y1, int x2, int y2, int color) {
		if (x2 - x1 < 3 || y2 - y1 < 3) {
			context.fill(x1, y1, x2, y2, color);
			return;
		}
		context.fill(x1 + 1, y1, x2 - 1, y2, color);
		context.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
		context.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
	}

	public static void pill(DrawContext context, int x1, int y1, int x2, int y2, int color) {
		roundFill(context, x1, y1, x2, y2, color);
	}

	public static void vGradient(DrawContext context, int x1, int y1, int x2, int y2, int top, int bottom) {
		int h = Math.max(1, y2 - y1);
		for (int i = 0; i < h; i++) {
			context.fill(x1, y1 + i, x2, y1 + i + 1, lerp(top, bottom, i / (float) h));
		}
	}

	public static void hGradient(DrawContext context, int x1, int y1, int x2, int y2, int left, int right) {
		int w = Math.max(1, x2 - x1);
		for (int i = 0; i < w; i++) {
			context.fill(x1 + i, y1, x1 + i + 1, y2, lerp(left, right, i / (float) w));
		}
	}

	/** 一条在一定范围内来回移动的亮线，用于顶部强调条。 */
	public static void shimmer(DrawContext context, int x1, int y1, int x2, int width, long now, int color) {
		int w = x2 - x1;
		if (w <= 0) {
			return;
		}
		float phase = (now % 2600L) / 2600f;
		float head = (float) (Math.sin(phase * Math.PI * 2) * 0.5 + 0.5) * w;
		for (int i = 0; i < width; i++) {
			float pos = head - width + i;
			if (pos < 0 || pos >= w) {
				continue;
			}
			float t = i / (float) width;
			int alpha = (int) (Math.max(0f, Math.min(1f, t)) * 190);
			context.fill(x1 + (int) pos, y1, x1 + (int) pos + 1, y1 + 1, withAlpha(color, alpha));
		}
	}

	public static void cross(DrawContext context, int x, int y, int size, int color) {
		for (int i = 0; i < size; i++) {
			context.fill(x + i, y + i, x + i + 1, y + i + 1, color);
			context.fill(x + size - 1 - i, y + i, x + size - i, y + i + 1, color);
		}
	}

	public static void centered(DrawContext context, TextRenderer tr, String text, int cx, int y, int color) {
		context.drawTextWithShadow(tr, Text.literal(text), cx - tr.getWidth(text) / 2, y, color);
	}

	public static int lerp(int from, int to, float t) {
		t = MathHelper.clamp(t, 0f, 1f);
		int a1 = (from >>> 24) & 0xFF;
		int r1 = (from >>> 16) & 0xFF;
		int g1 = (from >>> 8) & 0xFF;
		int b1 = from & 0xFF;
		int a2 = (to >>> 24) & 0xFF;
		int r2 = (to >>> 16) & 0xFF;
		int g2 = (to >>> 8) & 0xFF;
		int b2 = to & 0xFF;
		int a = (int) (a1 + (a2 - a1) * t);
		int r = (int) (r1 + (r2 - r1) * t);
		int g = (int) (g1 + (g2 - g1) * t);
		int b = (int) (b1 + (b2 - b1) * t);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	public static int withAlpha(int color, int alpha) {
		return (MathHelper.clamp(alpha, 0, 255) << 24) | (color & 0xFFFFFF);
	}

	public static int mix(int a, int b, float t) {
		return lerp(a, b, t);
	}

	public static TextRenderer font() {
		return MinecraftClient.getInstance().textRenderer;
	}
}
