package com.enderlink.client;

import com.enderlink.Lang;
import com.enderlink.net.ActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class InviteScreen extends Screen {
	private static final int CARD_W = 280;
	private static final int CARD_H = 112;

	private final String ownerId;
	private final String ownerName;

	public InviteScreen(String ownerId, String ownerName) {
		super(Lang.t("el.invite.title"));
		this.ownerId = ownerId;
		this.ownerName = ownerName;
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int top = (this.height - CARD_H) / 2;
		this.addDrawableChild(ButtonWidget.builder(Lang.t("el.invite.accept"), b -> this.respond(true))
				.dimensions(cx - 116, top + CARD_H - 34, 110, 20).build());
		this.addDrawableChild(ButtonWidget.builder(Lang.t("el.invite.reject"), b -> this.respond(false))
				.dimensions(cx + 6, top + CARD_H - 34, 110, 20).build());
	}

	private void respond(boolean accept) {
		ClientPlayNetworking.send(new ActionPayload("respond", this.ownerId, "", accept ? 1 : 0));
		this.close();
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		context.fill(0, 0, this.width, this.height, 0x88000000);
		int cx = this.width / 2;
		int left = cx - CARD_W / 2;
		int top = (this.height - CARD_H) / 2;

		context.fill(left, top, left + CARD_W, top + CARD_H, 0xFF4A4A58);
		context.fill(left + 1, top + 1, left + CARD_W - 1, top + CARD_H - 1, 0xFF1B1B22);
		context.fill(left + 1, top + 1, left + CARD_W - 1, top + 3, 0xFF6E9BFF);
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.invite.title"), left + 12, top + 10, 0xFFEDEDF2);
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.invite.body", this.ownerName),
				left + 12, top + 32, 0xFF8B8B99);
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.invite.hint"),
				left + 12, top + 48, 0xFF6E9BFF);

		super.render(context, mouseX, mouseY, delta);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
