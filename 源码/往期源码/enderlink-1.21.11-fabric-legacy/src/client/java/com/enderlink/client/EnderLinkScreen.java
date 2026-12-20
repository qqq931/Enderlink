package com.enderlink.client;

import com.enderlink.Lang;
import com.enderlink.client.ui.ElButton;
import com.enderlink.client.ui.Ui;
import com.enderlink.net.ActionPayload;
import com.enderlink.screen.EnderLinkScreenHandler;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

public class EnderLinkScreen extends HandledScreen<EnderLinkScreenHandler> {
	private static final int PANEL_X = 176;
	private static final int FULL_H = 264;
	private static final int CELL_H = 32;

	private static final ItemStack ICON = new ItemStack(Items.ENDER_CHEST);

	private static final int C_BG = 0xFF0E0F14;
	private static final int C_CARD = 0xFF191A22;
	private static final int C_CARD_TOP = 0xFF1E2029;
	private static final int C_BORDER = 0xFF2E3040;
	private static final int C_SLOT = 0xFF0B0C10;
	private static final int C_SLOT_BORDER = 0xFF2A2C38;
	private static final int C_ACCENT = 0xFF8FA9FF;
	private static final int C_TEXT = 0xFFF1F2F7;
	private static final int C_MUTED = 0xFF8A8B9B;
	private static final int C_GOLD = 0xFFF2C15C;

	private int page;
	private int lastVersion = -1;
	private int cols = 3;
	private int inner;
	private int gridRows = 3;
	private int perPage = 9;
	private int maxPending = 3;

	public EnderLinkScreen(EnderLinkScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = 344;
		this.backgroundHeight = FULL_H;
	}

	@Override
	protected void init() {
		int w = Math.max(306, Math.min(404, this.width - 24));
		this.backgroundWidth = w;
		this.backgroundHeight = Math.min(FULL_H, this.height - 8);
		super.init();
		this.titleX = 30;
		this.titleY = 10;
		this.layout();
		this.rebuild();
	}

	private void layout() {
		int h = this.backgroundHeight;
		this.gridRows = h >= 236 ? 3 : 2;
		this.inner = this.panelWidth() - 16;
		this.cols = this.inner >= 132 ? 3 : 2;
		this.perPage = this.cols * this.gridRows;
		int mainY = h - 32;
		this.maxPending = MathHelper.clamp((mainY - 6 - this.pendingTop()) / 16, 0, 3);
	}

	private int pagerY() {
		return 38 + this.gridRows * (CELL_H + 4) + 1;
	}

	private int dividerY() {
		return this.pagerY() + 17;
	}

	private int pendingTop() {
		return this.dividerY() + 14;
	}

	private boolean showTips() {
		return this.backgroundHeight >= 246;
	}

	@Override
	protected void handledScreenTick() {
		super.handledScreenTick();
		if (this.lastVersion != ClientData.version) {
			this.rebuild();
		}
	}

	private int panelWidth() {
		return this.backgroundWidth - PANEL_X;
	}

	private void rebuild() {
		this.lastVersion = ClientData.version;
		this.clearChildren();
		int x0 = this.x;
		int y0 = this.y;
		int px = x0 + PANEL_X + 8;
		int right = x0 + this.backgroundWidth - 8;
		int h = this.backgroundHeight;
		int cellW = (this.inner - (this.cols - 1) * 4) / this.cols;

		this.addDrawableChild(new ElButton(right - 54, y0 + 8, 54, 14, Lang.t("el.main.config"),
				ElButton.Kind.GHOST, this::openConfig).tooltip(Lang.t("el.main.configTip")));

		List<ClientData.Entry> received = new ArrayList<>(ClientData.received);
		int pages = Math.max(1, (received.size() + this.perPage - 1) / this.perPage);
		if (this.page >= pages) {
			this.page = pages - 1;
		}
		if (this.page < 0) {
			this.page = 0;
		}

		int gridTop = y0 + 38;
		for (int i = 0; i < this.perPage; i++) {
			int index = this.page * this.perPage + i;
			if (index >= received.size()) {
				break;
			}
			ClientData.Entry entry = received.get(index);
			int cx = px + (i % this.cols) * (cellW + 4);
			int cy = gridTop + (i / this.cols) * (CELL_H + 4);
			ElButton cell = new ElButton(cx, cy, cellW, CELL_H, Text.literal(shorten(entry.name(), 6)),
					ElButton.Kind.CELL, () -> ClientPlayNetworking.send(new ActionPayload("open", entry.id(), "", 0)));
			cell.icon(ICON).sub(Lang.t("el.main.open")).tooltip(Lang.t("el.main.openTip", entry.name()));
			this.addDrawableChild(cell);
		}

		if (pages > 1) {
			int pagerY = y0 + this.pagerY();
			this.addDrawableChild(new ElButton(px, pagerY, 18, 14, Text.literal("<"), ElButton.Kind.GHOST, () -> {
				this.page--;
				this.rebuild();
			}).tooltip(Lang.t("el.main.prev")));
			this.addDrawableChild(new ElButton(right - 18, pagerY, 18, 14, Text.literal(">"), ElButton.Kind.GHOST, () -> {
				this.page++;
				this.rebuild();
			}).tooltip(Lang.t("el.main.next")));
		}

		int i = 0;
		for (ClientData.Entry entry : new ArrayList<>(ClientData.pending)) {
			if (i >= this.maxPending) {
				break;
			}
			int cy = y0 + this.pendingTop() + i * 16;
			ElButton ok = new ElButton(right - 48, cy, 20, 14, Lang.t("el.main.acceptShort"), ElButton.Kind.SUCCESS,
					() -> ClientPlayNetworking.send(new ActionPayload("respond", entry.id(), "", 1)));
			ok.tooltip(Lang.t("el.main.acceptTip", entry.name()));
			this.addDrawableChild(ok);
			ElButton no = new ElButton(right - 25, cy, 20, 14, Lang.t("el.main.rejectShort"), ElButton.Kind.DANGER,
					() -> ClientPlayNetworking.send(new ActionPayload("respond", entry.id(), "", 0)));
			no.tooltip(Lang.t("el.main.rejectTip", entry.name()));
			this.addDrawableChild(no);
			i++;
		}

		String mainKey = this.handler.own ? "el.main.manage" : "el.main.leave";
		ElButton mainBtn = new ElButton(px, y0 + h - 32, this.inner, 22, Lang.t(mainKey),
				this.handler.own ? ElButton.Kind.ACCENT : ElButton.Kind.DANGER, this::onMain);
		mainBtn.tooltip(Lang.t(this.handler.own ? "el.main.manageTip" : "el.main.leaveTip"));
		this.addDrawableChild(mainBtn);
	}

	private void openConfig() {
		if (this.client != null) {
			this.client.setScreen(new ConfigScreen());
		}
	}

	private void onMain() {
		if (this.handler.own) {
			if (this.client != null) {
				this.client.setScreen(new ManageScreen(this.handler.owner.toString(), this.handler.ownerName));
			}
		} else {
			ClientPlayNetworking.send(new ActionPayload("leave", this.handler.owner.toString(), "", 0));
			this.close();
		}
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		int x0 = this.x;
		int y0 = this.y;
		int h = this.backgroundHeight;
		long now = Util.getMeasuringTimeMs();

		Ui.vGradient(context, x0, y0, x0 + this.backgroundWidth, y0 + h, 0xFF14151C, C_BG);
		context.fill(x0, y0, x0 + this.backgroundWidth, y0 + 1, 0xFF33364A);

		int lx2 = x0 + PANEL_X - 6;
		Ui.shadow(context, x0 + 5, y0 + 5, lx2, y0 + h - 5, 80);
		Ui.card(context, x0 + 5, y0 + 5, lx2, y0 + h - 5, C_BORDER, C_CARD);
		Ui.vGradient(context, x0 + 6, y0 + 6, lx2 - 1, y0 + 30, C_CARD_TOP, C_CARD);
		context.fill(x0 + 6, y0 + 6, lx2 - 1, y0 + 7, Ui.withAlpha(C_ACCENT, 120));
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.main.inventory"), x0 + 12, y0 + 86, C_MUTED);

		for (Slot slot : this.handler.slots) {
			int sx = x0 + slot.x;
			int sy = y0 + slot.y;
			context.fill(sx - 2, sy - 2, sx + 18, sy + 18, 0xFF101118);
			context.fill(sx - 1, sy - 1, sx + 17, sy + 17, C_SLOT_BORDER);
			context.fill(sx, sy, sx + 16, sy + 16, C_SLOT);
		}
		context.fill(x0 + 7, y0 + 21, x0 + PANEL_X - 9, y0 + 23, Ui.withAlpha(C_ACCENT, 40));

		if (this.showTips()) {
			int hintY = y0 + 186;
			context.fill(x0 + 12, hintY - 6, lx2 - 7, hintY - 5, C_BORDER);
			context.drawTextWithShadow(this.textRenderer, Lang.t("el.main.hintTitle"), x0 + 12, hintY, C_ACCENT);
			context.drawTextWithShadow(this.textRenderer, Lang.t("el.main.hint1"), x0 + 12, hintY + 14, C_MUTED);
			context.drawTextWithShadow(this.textRenderer, Lang.t("el.main.hint2"), x0 + 12, hintY + 26, C_MUTED);
			context.drawTextWithShadow(this.textRenderer, Lang.t("el.main.hint3"), x0 + 12, hintY + 38, C_MUTED);
			context.drawTextWithShadow(this.textRenderer, Lang.t("el.main.hint4"), x0 + 12, hintY + 50, C_MUTED);
		}

		int px = x0 + PANEL_X;
		int px2 = x0 + this.backgroundWidth - 5;
		Ui.shadow(context, px, y0 + 5, px2 - 1, y0 + h - 5, 90);
		Ui.card(context, px, y0 + 5, px2, y0 + h - 5, C_BORDER, C_CARD);
		context.fill(px + 1, y0 + 5, px2 - 1, y0 + 7, Ui.withAlpha(C_ACCENT, 220));
		Ui.shimmer(context, px + 10, y0 + 6, px2 - 10, 44, now, 0xFFFFFFFF);
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.main.share"), px + 12, y0 + 11, C_ACCENT);
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.main.shareToMe"), px + 12, y0 + 26, C_MUTED);

		if (ClientData.received.isEmpty()) {
			context.drawTextWithShadow(this.textRenderer, Lang.t("el.main.empty1"), px + 12, y0 + 48, C_MUTED);
			context.drawTextWithShadow(this.textRenderer, Lang.t("el.main.empty2"), px + 12, y0 + 60, C_MUTED);
		}
		int pages = Math.max(1, (ClientData.received.size() + this.perPage - 1) / this.perPage);
		if (pages > 1) {
			String label = (this.page + 1) + " / " + pages;
			Ui.centered(context, this.textRenderer, label, px + this.panelWidth() / 2, y0 + this.pagerY() + 3, C_MUTED);
		}

		context.fill(px + 8, y0 + this.dividerY(), px2 - 8, y0 + this.dividerY() + 1, C_BORDER);
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.main.pending"),
				px + 12, y0 + this.dividerY() + 4, C_GOLD);

		int i = 0;
		for (ClientData.Entry entry : new ArrayList<>(ClientData.pending)) {
			if (i >= this.maxPending) {
				break;
			}
			int cy = y0 + this.pendingTop() + i * 16;
			context.fill(px + 8, cy, px2 - 8, cy + 15, i % 2 == 0 ? 0xFF20222C : 0xFF1D1F28);
			context.fill(px + 8, cy, px + 10, cy + 15, Ui.withAlpha(C_GOLD, 190));
			context.drawTextWithShadow(this.textRenderer, Text.literal(shorten(entry.name(), 8)),
					px + 14, cy + 4, C_TEXT);
			i++;
		}
		if (ClientData.pending.isEmpty()) {
			context.drawTextWithShadow(this.textRenderer, Lang.t("el.main.none"), px + 12, y0 + this.pendingTop() + 2, C_MUTED);
		}
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		context.drawItem(ICON, this.titleX - 20, this.titleY - 4);
		context.drawTextWithShadow(this.textRenderer, this.title, this.titleX, this.titleY, C_TEXT);
		if (this.focusedSlot != null) {
			int sx = this.focusedSlot.x;
			int sy = this.focusedSlot.y;
			int c = Ui.withAlpha(C_ACCENT, 235);
			context.fill(sx - 2, sy - 2, sx + 18, sy - 1, c);
			context.fill(sx - 2, sy + 17, sx + 18, sy + 18, c);
			context.fill(sx - 2, sy - 1, sx - 1, sy + 17, c);
			context.fill(sx + 17, sy - 1, sx + 18, sy + 17, c);
		}
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		Banner.render(context, this.width);
	}

	private static String shorten(String text, int max) {
		if (text == null) {
			return "";
		}
		return text.length() <= max ? text : text.substring(0, max);
	}
}
