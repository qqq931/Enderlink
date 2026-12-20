package com.enderlink.client;

import com.enderlink.Lang;
import com.enderlink.client.ui.ElButton;
import com.enderlink.client.ui.Ui;
import com.enderlink.net.ActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

/** 控制台：聊天提示与权限的总开关，按窗口高度自动单列/双列。 */
public class ConfigScreen extends Screen {
	private static final String[][] ROWS = {
			{"notifyOwnerOnTake", "el.cfg.ownerTake", "el.cfg.ownerTake.d"},
			{"notifyOwnerOnPut", "el.cfg.ownerPut", "el.cfg.ownerPut.d"},
			{"notifyViewerOnTake", "el.cfg.viewerTake", "el.cfg.viewerTake.d"},
			{"notifyViewerOnPut", "el.cfg.viewerPut", "el.cfg.viewerPut.d"},
			{"showBlockedBanner", "el.cfg.banner", "el.cfg.banner.d"},
			{"allowViewerPut", "el.cfg.viewerPutAllow", "el.cfg.viewerPutAllow.d"},
	};

	private static final int C_CARD = 0xFF191A22;
	private static final int C_BORDER = 0xFF2E3040;
	private static final int C_ACCENT = 0xFF8FA9FF;
	private static final int C_TEXT = 0xFFF1F2F7;
	private static final int C_MUTED = 0xFF8A8B9B;

	private int cardW;
	private int cardH;
	private int left;
	private int top;
	private boolean twoCol;
	private int rowH;

	public ConfigScreen() {
		super(Lang.t("el.config.title"));
	}

	@Override
	protected void init() {
		this.cardW = Math.max(300, Math.min(430, this.width - 24));
		this.cardH = Math.max(180, Math.min(300, this.height - 12));
		this.left = (this.width - this.cardW) / 2;
		this.top = (this.height - this.cardH) / 2;
		int contentTop = this.contentTop();
		int footerY = this.top + this.cardH - 30;
		this.twoCol = (footerY - contentTop) < 6 * 22;
		int rowsPerCol = this.twoCol ? 3 : 6;
		this.rowH = MathHelper.clamp((footerY - 4 - contentTop) / rowsPerCol, 16, 30);
		this.rebuild();
	}

	private int contentTop() {
		return this.top + 50;
	}

	private void rebuild() {
		this.clearChildren();
		int bx = this.left + 14;
		int inner = this.cardW - 28;
		int colW = this.twoCol ? (inner - 8) / 2 : inner;
		int contentTop = this.contentTop();
		for (int i = 0; i < ROWS.length; i++) {
			String key = ROWS[i][0];
			String label = ROWS[i][1];
			boolean on = ClientConfig.get(key);
			int col = this.twoCol ? i % 2 : 0;
			int row = this.twoCol ? i / 2 : i;
			int x = bx + col * (colW + 8);
			int y = contentTop + row * this.rowH;
			ElButton rowBtn = new ElButton(x, y, colW, this.rowH - 3, Lang.t(label),
					on ? ElButton.Kind.SUCCESS : ElButton.Kind.GHOST, () -> {
				boolean next = !ClientConfig.get(key);
				ClientConfig.set(key, next);
				ClientPlayNetworking.send(new ActionPayload("config", key, "", next ? 1 : 0));
				this.rebuild();
			});
			rowBtn.leftAligned().trailing(Lang.t(on ? "el.cfg.on" : "el.cfg.off"), on ? 0xFF8FE6A6 : 0xFF7B7C8C);
			rowBtn.tooltip(Lang.t(ROWS[i][2]));
			this.addDrawableChild(rowBtn);
		}
		this.addDrawableChild(new ElButton(bx + inner - 80, this.top + this.cardH - 28, 80, 20,
				Lang.t("el.config.close"), ElButton.Kind.PLAIN, this::close));
		this.addDrawableChild(new ElButton(bx + inner - 168, this.top + this.cardH - 28, 80, 20,
				Lang.t("el.config.identity"), ElButton.Kind.GHOST, () -> {
			if (this.client != null) {
				this.client.setScreen(new IdentityScreen());
			}
		}).tooltip(Lang.t("el.config.identityTip")));
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		context.fill(0, 0, this.width, this.height, 0xB0000000);
		Ui.shadow(context, this.left, this.top, this.left + this.cardW, this.top + this.cardH, 90);
		Ui.card(context, this.left, this.top, this.left + this.cardW, this.top + this.cardH, C_BORDER, C_CARD);
		Ui.vGradient(context, this.left + 1, this.top + 1, this.left + this.cardW - 1, this.top + 40,
				Ui.withAlpha(C_ACCENT, 48), Ui.withAlpha(C_ACCENT, 0));
		context.fill(this.left + 1, this.top + 1, this.left + this.cardW - 1, this.top + 3, Ui.withAlpha(C_ACCENT, 210));
		Ui.shimmer(context, this.left + 8, this.top + 2, this.left + this.cardW - 8, 42,
				Util.getMeasuringTimeMs(), 0xFFFFFFFF);

		context.drawTextWithShadow(this.textRenderer, Lang.t("el.config.title"), this.left + 14, this.top + 11, C_TEXT);
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.config.subtitle"),
				this.left + 14, this.top + 24, C_MUTED);
		context.fill(this.left + 14, this.top + 42, this.left + this.cardW - 14, this.top + 43, C_BORDER);

		context.drawTextWithShadow(this.textRenderer, Lang.t("el.config.footer"),
				this.left + 14, this.top + this.cardH - 22, C_MUTED);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
