package com.enderlink.client;

import com.enderlink.Lang;
import com.enderlink.client.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

/** 屏幕上方的红框提示：操作被禁物品时出现。 */
public final class Banner {
	private static final long IN = 170L;
	private static final long HOLD = 1500L;
	private static final long OUT = 320L;
	private static final long TOTAL = IN + HOLD + OUT;

	private static String item = "";
	private static long start = -1L;
	private static boolean shown;

	private Banner() {
	}

	public static void push(String itemName) {
		item = itemName == null ? "" : itemName;
		start = Util.getMeasuringTimeMs();
		shown = true;
	}

	public static void clear() {
		shown = false;
		start = -1L;
	}

	public static void render(DrawContext context, int width) {
		if (!shown || start < 0L) {
			return;
		}
		long now = Util.getMeasuringTimeMs();
		long t = now - start;
		if (t > TOTAL) {
			shown = false;
			return;
		}

		float alpha;
		float slide;
		if (t < IN) {
			float p = t / (float) IN;
			float eased = 1f - (1f - p) * (1f - p) * (1f - p);
			alpha = eased;
			slide = (1f - eased) * -34f;
		} else if (t < IN + HOLD) {
			alpha = 1f;
			slide = 0f;
		} else {
			float p = (t - IN - HOLD) / (float) OUT;
			alpha = 1f - p;
			slide = -10f * p;
		}

		TextRenderer tr = MinecraftClient.getInstance().textRenderer;
		Text title = Lang.t("el.banner.title");
		Text sub = item.isEmpty() ? Lang.t("el.banner.sub") : Text.literal(item);
		int textW = Math.max(tr.getWidth(title), tr.getWidth(sub));
		int w = MathHelper.clamp(textW + 78, 236, 360);
		int h = 36;
		int x = (width - w) / 2;
		int y = 14 + Math.round(slide);

		int a = (int) (alpha * 255);
		int bg = Ui.withAlpha(0xFF2A1214, (int) (alpha * 238));
		int border = Ui.withAlpha(0xFFE0574F, a);
		int glow = Ui.withAlpha(0xFFE0574F, (int) (alpha * 60));

		// 外发光
		context.fill(x - 2, y - 2, x + w + 2, y + h + 2, glow);
		Ui.card(context, x, y, x + w, y + h, border, bg);
		context.fill(x + 1, y + 1, x + 3, y + h - 1, border);
		// 左侧深色圆底 + 叉号
		Ui.pill(context, x + 8, y + 7, x + 30, y + h - 7, Ui.withAlpha(0xFF3D1A1C, a));
		Ui.cross(context, x + 15, y + 14, 9, Ui.withAlpha(0xFFF08A82, a));

		context.drawTextWithShadow(tr, title, x + 38, y + 7, Ui.withAlpha(0xFFFFFFFF, a));
		context.drawTextWithShadow(tr, sub, x + 38, y + 20, Ui.withAlpha(0xFFF0A6A0, a));
	}
}
