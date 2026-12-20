package com.enderlink.client.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

/**
 * 统一控件：原版分发点击/悬浮/tooltip；自带入场（220ms 缓出）、悬浮渐变、
 * 按下反馈、投影、圆角与右侧状态文字。
 */
public class ElButton extends ClickableWidget {
	public enum Kind {
		PLAIN(0xFF23252F, 0xFF2F3340, 0xFF3B3F4E, 0xFF8FA9FF),
		ACCENT(0xFF2C3B5E, 0xFF3B4F7C, 0xFF4A628F, 0xFF9DB7FF),
		DANGER(0xFF3B2727, 0xFF4E3030, 0xFF5E3A3A, 0xFFF0827A),
		GHOST(0xFF1F2028, 0xFF2A2C36, 0xFF343642, 0xFF5C79C0),
		CELL(0xFF23252F, 0xFF31384B, 0xFF3E4658, 0xFF8FA9FF),
		SUCCESS(0xFF24382A, 0xFF2F4B37, 0xFF3A5A43, 0xFF7FE09A);

		final int fill;
		final int fillHover;
		final int border;
		final int borderHover;

		Kind(int fill, int fillHover, int border, int borderHover) {
			this.fill = fill;
			this.fillHover = fillHover;
			this.border = border;
			this.borderHover = borderHover;
		}
	}

	private final Text label;
	private Text sub;
	private Text trailing;
	private int trailingColor = 0xFF8B8B99;
	private ItemStack icon;
	private final Kind kind;
	private final Runnable action;
	private long born = -1L;
	private float hover;
	private float press;
	private boolean centered = true;
	private boolean shadowed = true;

	public ElButton(int x, int y, int width, int height, Text label, Kind kind, Runnable action) {
		super(x, y, width, height, label);
		this.label = label;
		this.kind = kind;
		this.action = action;
	}

	public ElButton icon(ItemStack stack) {
		this.icon = stack;
		return this;
	}

	public ElButton sub(Text text) {
		this.sub = text;
		return this;
	}

	public ElButton trailing(Text text, int color) {
		this.trailing = text;
		this.trailingColor = color;
		return this;
	}

	public ElButton noShadow() {
		this.shadowed = false;
		return this;
	}

	public ElButton tooltip(String text) {
		this.setTooltip(Tooltip.of(Text.literal(text)));
		return this;
	}

	/** 支持传入可翻译文本，多语言时用它。 */
	public ElButton tooltip(Text text) {
		this.setTooltip(Tooltip.of(text));
		return this;
	}

	public ElButton leftAligned() {
		this.centered = false;
		return this;
	}

	@Override
	public void onClick(net.minecraft.client.gui.Click click, boolean doubled) {
		this.press = 1f;
		if (this.action != null) {
			this.action.run();
		}
	}

	@Override
	protected void appendClickableNarrations(net.minecraft.client.gui.screen.narration.NarrationMessageBuilder builder) {
		this.appendDefaultNarrations(builder);
	}

	@Override
	protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
		long now = Util.getMeasuringTimeMs();
		if (this.born < 0L) {
			this.born = now;
		}
		float life = MathHelper.clamp((now - this.born) / 220f, 0f, 1f);
		float eased = 1f - (1f - life) * (1f - life) * (1f - life);

		boolean over = this.isMouseOver(mouseX, mouseY) && this.active;
		float speed = MathHelper.clamp(delta * 0.55f, 0.1f, 1f);
		this.hover += ((over ? 1f : 0f) - this.hover) * speed;
		this.press = Math.max(0f, this.press - 0.06f);

		int x = this.getX();
		int y = this.getY() + Math.round((1f - eased) * 9f) + Math.round(this.press * 1f) - Math.round(this.hover * 1f);
		int w = this.getWidth();
		int h = this.getHeight();

		int fill = Ui.lerp(this.kind.fill, this.kind.fillHover, this.hover);
		int border = Ui.lerp(this.kind.border, this.kind.borderHover, this.hover);
		if (this.shadowed) {
			Ui.shadow(context, x, y, x + w, y + h, (int) (46 + 26 * this.hover));
		}
		Ui.card(context, x, y, x + w, y + h, border, fill);

		if (this.hover > 0.08f) {
			Ui.pill(context, x + 1, y + 1, x + w - 1, y + 2, Ui.withAlpha(this.kind.borderHover, (int) (150 * this.hover)));
			context.fill(x, y + 3, x + 1, y + h - 3, Ui.withAlpha(this.kind.borderHover, (int) (210 * this.hover)));
		}

		int textColor = this.active ? 0xFFF1F2F7 : 0xFF6E6E7A;
		int contentTop = y + (h - 8) / 2;
		TextRenderer tr = MinecraftClient.getInstance().textRenderer;

		if (this.icon != null && this.sub == null && this.label.getString().isEmpty()) {
			context.drawItem(this.icon, x + (w - 16) / 2, y + (h - 16) / 2);
			return;
		}
		if (this.icon != null && this.sub != null) {
			context.drawItem(this.icon, x + (w - 16) / 2, y + 2);
			Ui.centered(context, tr, this.label.getString(), x + w / 2, y + h - 10, textColor);
			return;
		}
		if (this.icon != null) {
			context.drawItem(this.icon, x + 4, y + (h - 16) / 2);
			context.drawTextWithShadow(tr, Text.literal(this.label.getString()), x + 24, contentTop, textColor);
			this.drawTrailing(context, tr, x, y, w, contentTop);
			return;
		}
		if (this.sub != null) {
			Ui.centered(context, tr, this.label.getString(), x + w / 2, y + 2, textColor);
			Ui.centered(context, tr, this.sub.getString(), x + w / 2, y + h - 10, 0xFF8B8B99);
			return;
		}

		String name = this.label.getString();
		int tw = tr.getWidth(name);
		int tx = this.centered ? x + (w - tw) / 2 : x + 8;
		context.drawTextWithShadow(tr, Text.literal(name), tx, contentTop, textColor);
		this.drawTrailing(context, tr, x, y, w, contentTop);
	}

	private void drawTrailing(DrawContext context, TextRenderer tr, int x, int y, int w, int contentTop) {
		if (this.trailing == null) {
			return;
		}
		int sw = tr.getWidth(this.trailing);
		context.drawTextWithShadow(tr, this.trailing, x + w - sw - 7, contentTop, this.trailingColor);
	}
}
