package com.enderlink.client;

import com.enderlink.Lang;
import com.enderlink.client.ui.ElButton;
import com.enderlink.client.ui.Ui;
import com.enderlink.net.HelloPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.nio.file.Path;

/** 本机身份密钥的说明页：看清楚它在哪、是什么、怎么备份。 */
public class IdentityScreen extends Screen {
	private static final int C_CARD = 0xFF191A22;
	private static final int C_BORDER = 0xFF2E3040;
	private static final int C_ACCENT = 0xFF8FA9FF;
	private static final int C_TEXT = 0xFFF1F2F7;
	private static final int C_MUTED = 0xFF8A8B9B;
	private static final int C_OK = 0xFF6FD98A;
	private static final int C_GOLD = 0xFFF2C15C;

	private int cardW;
	private int cardH;
	private int left;
	private int top;
	private Text note;

	public IdentityScreen() {
		super(Lang.t("el.identity.title"));
	}

	@Override
	protected void init() {
		this.cardW = Math.max(300, Math.min(460, this.width - 24));
		this.cardH = Math.max(210, Math.min(300, this.height - 12));
		this.left = (this.width - this.cardW) / 2;
		this.top = (this.height - this.cardH) / 2;
		this.rebuild();
	}

	private void rebuild() {
		this.clearChildren();
		int bx = this.left + 14;
		int inner = this.cardW - 28;
		int footer = this.top + this.cardH - 30;

		this.addDrawableChild(new ElButton(bx, footer, (inner - 16) / 3, 20, Lang.t("el.identity.reload"),
				ElButton.Kind.ACCENT, () -> {
			String token = ClientIdentity.reload(ClientIdentity.currentAccount());
			ClientPlayNetworking.send(new HelloPayload(token));
			this.note = Lang.t("el.identity.reloaded");
			this.rebuild();
		}).tooltip(Lang.t("el.identity.reloadTip")));

		this.addDrawableChild(new ElButton(bx + (inner - 16) / 3 + 8, footer, (inner - 16) / 3, 20,
				Lang.t("el.identity.copy"), ElButton.Kind.GHOST, () -> {
			if (this.client != null) {
				this.client.keyboard.setClipboard(ClientIdentity.path().toString());
			}
			this.note = Lang.t("el.identity.copied");
			this.rebuild();
		}).tooltip(Lang.t("el.identity.copyTip")));

		this.addDrawableChild(new ElButton(bx + inner - (inner - 16) / 3, footer, (inner - 16) / 3, 20,
				Lang.t("el.identity.folder"), ElButton.Kind.GHOST, () -> {
			Path path = ClientIdentity.path();
			Util.getOperatingSystem().open(path.getParent());
			this.note = Lang.t("el.identity.opened");
			this.rebuild();
		}));

		this.addDrawableChild(new ElButton(bx + inner - 78, this.top + 8, 64, 16, Lang.t("el.common.back"),
				ElButton.Kind.PLAIN, this::close).tooltip(Lang.t("el.identity.backTip")));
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

		context.drawTextWithShadow(this.textRenderer, Lang.t("el.identity.title"), this.left + 14, this.top + 11, C_TEXT);

		int x = this.left + 14;
		int y = this.top + 48;
		int line = 14;

		context.drawTextWithShadow(this.textRenderer, Lang.t("el.identity.file"), x, y, C_MUTED);
		context.drawTextWithShadow(this.textRenderer,
				Text.literal("config/" + ClientIdentity.path().getFileName()), x + 46, y, C_TEXT);
		y += line;
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.identity.secret"), x, y, C_MUTED);
		context.drawTextWithShadow(this.textRenderer, Text.literal(ClientIdentity.secretShort()), x + 46, y, C_TEXT);
		y += line;
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.identity.credential"), x, y, C_MUTED);
		context.drawTextWithShadow(this.textRenderer, Text.literal(ClientIdentity.shortId()), x + 46, y, C_OK);
		context.drawTextWithShadow(this.textRenderer,
				Lang.t("el.identity.derive", ClientIdentity.fingerprintShort()), x + 112, y, C_MUTED);
		y += line + 4;

		context.drawTextWithShadow(this.textRenderer, Lang.t("el.identity.account"), x, y, C_MUTED);
		context.drawTextWithShadow(this.textRenderer,
				Text.literal(ClientIdentity.account().isEmpty() ? "?" : ClientIdentity.account()), x + 46, y, C_TEXT);
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.identity.accountNote"), x + 112, y, C_MUTED);
		y += line;
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.identity.note1"), x, y, C_MUTED);
		y += line;
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.identity.note2"), x, y, C_MUTED);
		y += line;
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.identity.note3"), x, y, C_GOLD);
		y += line;
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.identity.note4"), x, y, C_MUTED);

		int footer = this.top + this.cardH - 44;
		context.fill(this.left + 14, footer, this.left + this.cardW - 14, footer + 1, C_BORDER);
		if (this.note != null) {
			context.drawTextWithShadow(this.textRenderer, this.note, x, footer + 4, C_OK);
		}
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void close() {
		if (this.client != null) {
			this.client.setScreen(new ConfigScreen());
		}
	}
}
