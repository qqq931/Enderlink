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

import java.util.ArrayList;
import java.util.List;

/** 共享管理：独立界面，行列数随窗口大小自适应。 */
public class ManageScreen extends Screen {
	private static final int ROW_H = 24;

	private static final int C_CARD = 0xFF191A22;
	private static final int C_BORDER = 0xFF2E3040;
	private static final int C_ACCENT = 0xFF8FA9FF;
	private static final int C_DANGER = 0xFFE0574F;
	private static final int C_TEXT = 0xFFF1F2F7;
	private static final int C_MUTED = 0xFF8A8B9B;
	private static final int C_OK = 0xFF6FD98A;
	private static final int C_GOLD = 0xFFF2C15C;

	private final String ownerId;
	private final String ownerName;

	private int cardW;
	private int cardH;
	private int left;
	private int top;
	private int page;
	private int lastVersion = -1;
	private int rowsPerPage = 5;
	private int chipCols = 4;
	private int chipRows = 2;
	private int listTop;
	private int onlineTop;

	public ManageScreen(String ownerId, String ownerName) {
		super(Lang.t("el.manage.title"));
		this.ownerId = ownerId;
		this.ownerName = ownerName;
	}

	@Override
	protected void init() {
		this.cardW = Math.max(316, Math.min(440, this.width - 24));
		this.cardH = Math.max(210, Math.min(310, this.height - 12));
		this.left = (this.width - this.cardW) / 2;
		this.top = (this.height - this.cardH) / 2;

		this.listTop = this.top + 56;
		int footerY = this.top + this.cardH - 34;
		this.onlineTop = Math.max(this.listTop + ROW_H, footerY - 78);
		this.rowsPerPage = MathHelper.clamp((this.onlineTop - 8 - this.listTop) / ROW_H, 1, 5);
		this.chipCols = this.cardW >= 380 ? 4 : 3;
		this.chipRows = this.rowsPerPage >= 4 ? 2 : 1;
		this.rebuild();
	}

	@Override
	public void tick() {
		super.tick();
		if (this.lastVersion != ClientData.version) {
			this.rebuild();
		}
	}

	private void rebuild() {
		this.lastVersion = ClientData.version;
		this.clearChildren();
		int inner = this.cardW - 32;
		int bx = this.left + 16;

		List<ClientData.Entry> mine = new ArrayList<>(ClientData.mine);
		int pages = Math.max(1, (mine.size() + this.rowsPerPage - 1) / this.rowsPerPage);
		if (this.page >= pages) {
			this.page = pages - 1;
		}
		if (this.page < 0) {
			this.page = 0;
		}

		for (int i = 0; i < this.rowsPerPage; i++) {
			int index = this.page * this.rowsPerPage + i;
			if (index >= mine.size()) {
				break;
			}
			ClientData.Entry entry = mine.get(index);
			int y = this.listTop + i * ROW_H;
			ElButton revoke = new ElButton(bx + inner - 100, y, 48, 18, Lang.t("el.manage.revoke"), ElButton.Kind.DANGER,
					() -> ClientPlayNetworking.send(new ActionPayload("revoke", entry.id(), "", 0)));
			revoke.tooltip(Lang.t("el.manage.revokeTip", entry.name()));
			this.addDrawableChild(revoke);
			ElButton ban = new ElButton(bx + inner - 48, y, 48, 18, Lang.t("el.manage.restrict"), ElButton.Kind.ACCENT,
					() -> this.openBan(entry.id(), entry.name()));
			ban.tooltip(Lang.t("el.manage.restrictTip", entry.name()));
			this.addDrawableChild(ban);
			if (entry.pending() && inner >= 200) {
				ElButton approve = new ElButton(bx + inner - 152, y, 48, 18, Lang.t("el.manage.approve"), ElButton.Kind.SUCCESS,
						() -> ClientPlayNetworking.send(new ActionPayload("trust", entry.id(), "", 0)));
				approve.tooltip(Lang.t("el.manage.approveTip", entry.pendingId()));
				this.addDrawableChild(approve);
			} else if ("foreign".equals(entry.device()) && inner >= 200) {
				ElButton reBind = new ElButton(bx + inner - 152, y, 48, 18, Lang.t("el.manage.rebind"), ElButton.Kind.SUCCESS,
						() -> ClientPlayNetworking.send(new ActionPayload("trust", entry.id(), "", 0)));
				reBind.tooltip(Lang.t("el.manage.rebindTip"));
				this.addDrawableChild(reBind);
			}
		}

		if (pages > 1) {
			this.addDrawableChild(new ElButton(bx + inner - 84, this.top + 34, 16, 14, Text.literal("<"),
					ElButton.Kind.GHOST, () -> {
				this.page--;
				this.rebuild();
			}));
			this.addDrawableChild(new ElButton(bx + inner - 20, this.top + 34, 16, 14, Text.literal(">"),
					ElButton.Kind.GHOST, () -> {
				this.page++;
				this.rebuild();
			}));
		}

		int shown = 0;
		int chipW = (inner - (this.chipCols - 1) * 4) / this.chipCols;
		for (ClientData.Entry entry : new ArrayList<>(ClientData.online)) {
			if (entry.id().equals(this.ownerId)) {
				continue;
			}
			if (shown >= this.chipCols * this.chipRows) {
				break;
			}
			int cx = bx + (shown % this.chipCols) * (chipW + 4);
			int cy = this.onlineTop + 18 + (shown / this.chipCols) * 22;
			ElButton chip = new ElButton(cx, cy, chipW, 18, Text.literal(shorten(entry.name(), 8)),
					ElButton.Kind.PLAIN, () -> ClientPlayNetworking.send(new ActionPayload("invite", entry.name(), "", 0)));
			chip.leftAligned().tooltip(Lang.t("el.manage.inviteTip", entry.name()));
			this.addDrawableChild(chip);
			shown++;
		}

		this.addDrawableChild(new ElButton(bx + inner - 84, this.top + 8, 84, 14, Lang.t("el.manage.import"),
				ElButton.Kind.GHOST, () -> ClientPlayNetworking.send(new ActionPayload("import", "", "", 0)))
				.tooltip(Lang.t("el.manage.importTip")));

		this.addDrawableChild(new ElButton(bx + inner - 292, this.top + this.cardH - 32, 78, 20,
				Lang.t("el.main.config"), ElButton.Kind.GHOST, this::openConfig).tooltip(Lang.t("el.main.configTip")));		this.addDrawableChild(new ElButton(bx + inner - 208, this.top + this.cardH - 32, 120, 20,
				Lang.t("el.manage.backToChest"), ElButton.Kind.ACCENT, this::backToChest));
		this.addDrawableChild(new ElButton(bx + inner - 76, this.top + this.cardH - 32, 76, 20,
				Lang.t("el.common.close"), ElButton.Kind.GHOST, this::close));
	}

	private void openBan(String targetId, String targetName) {
		if (this.client != null) {
			this.client.setScreen(new BanScreen(this.ownerId, this.ownerName, targetId, targetName));
		}
	}

	private void openConfig() {
		if (this.client != null) {
			this.client.setScreen(new ConfigScreen());
		}
	}

	private void backToChest() {
		ClientPlayNetworking.send(new ActionPayload("openown", "", "", 0));
		this.close();
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		context.fill(0, 0, this.width, this.height, 0xB0000000);
		Ui.shadow(context, this.left, this.top, this.left + this.cardW, this.top + this.cardH, 100);
		Ui.card(context, this.left, this.top, this.left + this.cardW, this.top + this.cardH, C_BORDER, C_CARD);
		Ui.vGradient(context, this.left + 1, this.top + 1, this.left + this.cardW - 1, this.top + 44,
				Ui.withAlpha(C_ACCENT, 48), Ui.withAlpha(C_ACCENT, 0));
		context.fill(this.left + 1, this.top + 1, this.left + this.cardW - 1, this.top + 3, Ui.withAlpha(C_ACCENT, 210));
		Ui.shimmer(context, this.left + 8, this.top + 2, this.left + this.cardW - 8, 46,
				Util.getMeasuringTimeMs(), 0xFFFFFFFF);

		context.drawTextWithShadow(this.textRenderer, Lang.t("el.manage.title"), this.left + 16, this.top + 12, C_TEXT);
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.manage.subtitle", this.ownerName),
				this.left + 16, this.top + 26, C_MUTED);
		context.fill(this.left + 14, this.top + 44, this.left + this.cardW - 14, this.top + 45, C_BORDER);

		List<ClientData.Entry> mine = new ArrayList<>(ClientData.mine);
		int pages = Math.max(1, (mine.size() + this.rowsPerPage - 1) / this.rowsPerPage);
		if (pages > 1) {
			String label = (this.page + 1) + "/" + pages;
			int tw = this.textRenderer.getWidth(label);
			context.drawTextWithShadow(this.textRenderer, Text.literal(label),
					this.left + this.cardW - 104 - tw, this.top + 38, C_MUTED);
		}

		if (mine.isEmpty()) {
			context.drawTextWithShadow(this.textRenderer, Lang.t("el.manage.empty"),
					this.left + 16, this.listTop + 4, C_MUTED);
		}
		for (int i = 0; i < this.rowsPerPage; i++) {
			int index = this.page * this.rowsPerPage + i;
			if (index >= mine.size()) {
				break;
			}
			ClientData.Entry entry = mine.get(index);
			int y = this.listTop + i * ROW_H;
			Ui.pill(context, this.left + 12, y - 2, this.left + this.cardW - 12, y + 18,
					i % 2 == 0 ? 0xFF22242E : 0xFF1F212A);
			context.drawTextWithShadow(this.textRenderer, Text.literal(shorten(entry.name(), 11)),
					this.left + 16, y + 4, C_TEXT);
			Ui.pill(context, this.left + 124, y + 1, this.left + 168, y + 15,
					entry.accepted() ? 0xFF26382B : 0xFF3A3222);
			context.drawTextWithShadow(this.textRenderer, Lang.t(entry.accepted() ? "el.manage.accepted" : "el.manage.pendingAccept"),
					this.left + 130, y + 4, entry.accepted() ? C_OK : C_GOLD);
			context.drawTextWithShadow(this.textRenderer, Lang.t("el.manage.bannedCount", entry.banned().size()),
					this.left + 174, y + 4, entry.banned().isEmpty() ? C_MUTED : C_DANGER);
			if (this.cardW >= 460) {
				String device = entry.device();
				Text devLabel;
				int color;
				if (entry.pending()) {
					devLabel = Lang.t("el.manage.devPending", entry.pendingId());
					color = C_GOLD;
				} else {
					switch (device == null ? "" : device) {
						case "premium" -> {
							devLabel = Lang.t("el.manage.devPremium");
							color = C_MUTED;
						}
						case "bound" -> {
							devLabel = Lang.t("el.manage.devBound", entry.deviceId());
							color = C_OK;
						}
						case "foreign" -> {
							devLabel = Lang.t("el.manage.devForeign");
							color = C_DANGER;
						}
						default -> {
							devLabel = Lang.t("el.manage.devUnbound");
							color = C_GOLD;
						}
					}
				}
				context.drawTextWithShadow(this.textRenderer, devLabel, this.left + 222, y + 4, color);
			}
		}

		context.fill(this.left + 14, this.onlineTop, this.left + this.cardW - 14, this.onlineTop + 1, C_BORDER);
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.manage.inviteTitle"),
				this.left + 16, this.onlineTop + 4, C_MUTED);
		boolean any = false;
		for (ClientData.Entry entry : ClientData.online) {
			if (!entry.id().equals(this.ownerId)) {
				any = true;
				break;
			}
		}
		if (!any) {
			context.drawTextWithShadow(this.textRenderer, Lang.t("el.manage.noOnline"),
					this.left + 16, this.onlineTop + 18, C_MUTED);
		}
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	private static String shorten(String text, int max) {
		if (text == null) {
			return "";
		}
		return text.length() <= max ? text : text.substring(0, max);
	}
}
