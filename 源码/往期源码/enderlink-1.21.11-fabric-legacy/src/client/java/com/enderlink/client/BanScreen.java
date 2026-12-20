package com.enderlink.client;

import com.enderlink.Lang;
import com.enderlink.client.ui.ElButton;
import com.enderlink.client.ui.Ui;
import com.enderlink.net.ActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** 禁用物品：已禁止区 + 「背包 / 末影箱」两个来源标签，全部自适应高度。 */
public class BanScreen extends Screen {
	private static final int C_CARD = 0xFF191A22;
	private static final int C_BORDER = 0xFF2E3040;
	private static final int C_ACCENT = 0xFF8FA9FF;
	private static final int C_DANGER = 0xFFE0574F;
	private static final int C_TEXT = 0xFFF1F2F7;
	private static final int C_MUTED = 0xFF8A8B9B;

	private final String ownerId;
	private final String ownerName;
	private final String targetId;
	private final String targetName;

	private int cardW;
	private int cardH;
	private int left;
	private int top;
	private int page;
	private int lastVersion = -1;
	private int tab;
	private int pageSize = 20;

	public BanScreen(String ownerId, String ownerName, String targetId, String targetName) {
		super(Lang.t("el.ban.title"));
		this.ownerId = ownerId;
		this.ownerName = ownerName;
		this.targetId = targetId;
		this.targetName = targetName;
	}

	@Override
	protected void init() {
		this.cardW = Math.max(300, Math.min(430, this.width - 24));
		this.cardH = Math.max(210, Math.min(310, this.height - 12));
		this.left = (this.width - this.cardW) / 2;
		this.top = (this.height - this.cardH) / 2;
		ClientPlayNetworking.send(new ActionPayload("sync", "", "", 0));
		this.rebuild();
	}

	@Override
	public void tick() {
		super.tick();
		if (this.lastVersion != ClientData.version) {
			this.rebuild();
		}
	}

	private List<String> banned() {
		ClientData.Entry entry = ClientData.findMine(this.targetId);
		return entry == null ? List.of() : entry.banned();
	}

	private void rebuild() {
		this.lastVersion = ClientData.version;
		this.clearChildren();
		int bx = this.left + 14;
		int inner = this.cardW - 28;
		List<String> banned = new ArrayList<>(this.banned());

		int gridRows = this.cardH >= 268 ? 2 : 1;
		this.pageSize = gridRows * 10;
		int pages = Math.max(1, (banned.size() + this.pageSize - 1) / this.pageSize);
		if (this.page >= pages) {
			this.page = pages - 1;
		}
		if (this.page < 0) {
			this.page = 0;
		}

		int gridTop = this.top + 52;
		int cell = 20;
		int gap = 2;
		for (int i = 0; i < this.pageSize; i++) {
			int index = this.page * this.pageSize + i;
			if (index >= banned.size()) {
				break;
			}
			String id = banned.get(index);
			int cx = bx + (i % 10) * (cell + gap);
			int cy = gridTop + (i / 10) * (cell + gap);
			ItemStack stack = this.stackOf(id);
			ElButton btn = new ElButton(cx, cy, cell, cell, Text.empty(), ElButton.Kind.DANGER,
					() -> ClientPlayNetworking.send(new ActionPayload("ban", this.targetId, id, 0)));
			btn.icon(stack).tooltip(Lang.t("el.ban.removeTip", stack.isEmpty() ? id : stack.getName().getString()));
			this.addDrawableChild(btn);
		}
		if (pages > 1) {
			this.addDrawableChild(new ElButton(this.left + this.cardW - 54, this.top + 38, 16, 14,
					Text.literal("<"), ElButton.Kind.GHOST, () -> {
				this.page--;
				this.rebuild();
			}));
			this.addDrawableChild(new ElButton(this.left + this.cardW - 30, this.top + 38, 16, 14,
					Text.literal(">"), ElButton.Kind.GHOST, () -> {
				this.page++;
				this.rebuild();
			}));
		}

		int gridBottom = gridTop + gridRows * (cell + gap);
		int tabY = gridBottom + 8;
		this.addDrawableChild(new ElButton(bx, tabY, 62, 16, Lang.t("el.ban.tabInv"), this.tab == 0
				? ElButton.Kind.ACCENT : ElButton.Kind.GHOST, () -> {
			this.tab = 0;
			this.rebuild();
		}));
		this.addDrawableChild(new ElButton(bx + 66, tabY, 62, 16, Lang.t("el.ban.tabChest"), this.tab == 1
				? ElButton.Kind.ACCENT : ElButton.Kind.GHOST, () -> {
			this.tab = 1;
			this.rebuild();
		}));
		this.addDrawableChild(new ElButton(bx + inner - 72, tabY, 72, 16, Lang.t("el.common.refresh"), ElButton.Kind.GHOST,
				() -> ClientPlayNetworking.send(new ActionPayload("sync", "", "", 0))).tooltip(Lang.t("el.ban.refreshTip")));

		int pickTop = tabY + 22;
		int pcell = 18;
		if (this.tab == 0) {
			if (this.client != null && this.client.player != null) {
				PlayerInventory inv = this.client.player.getInventory();
				for (int i = 0; i < 36; i++) {
					ItemStack stack = inv.getStack(i);
					if (stack.isEmpty()) {
						continue;
					}
					int row;
					int col;
					if (i < 9) {
						row = 3;
						col = i;
					} else {
						row = (i - 9) / 9;
						col = (i - 9) % 9;
					}
					this.addPick(bx + col * pcell, pickTop + row * pcell, pcell, stack);
				}
			}
		} else {
			for (int i = 0; i < ClientData.chestItems.size() && i < 27; i++) {
				String id = ClientData.chestItems.get(i);
				if (id == null || id.isEmpty()) {
					continue;
				}
				ItemStack stack = this.stackOf(id);
				if (stack.isEmpty()) {
					continue;
				}
				this.addPick(bx + (i % 9) * pcell, pickTop + (i / 9) * pcell, pcell, stack);
			}
		}

		this.addDrawableChild(new ElButton(bx, this.top + this.cardH - 28, 68, 20, Lang.t("el.common.back"),
				ElButton.Kind.GHOST, this::back));
	}

	private void addPick(int x, int y, int size, ItemStack stack) {
		String itemId = Registries.ITEM.getId(stack.getItem()).toString();
		ElButton btn = new ElButton(x, y, size, size, Text.empty(), ElButton.Kind.PLAIN,
				() -> ClientPlayNetworking.send(new ActionPayload("ban", this.targetId, itemId, 0)));
		btn.icon(stack).tooltip(Lang.t("el.ban.addTip", stack.getName().getString()));
		this.addDrawableChild(btn);
	}

	private void back() {
		if (this.client != null) {
			this.client.setScreen(new ManageScreen(this.ownerId, this.ownerName));
		}
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		context.fill(0, 0, this.width, this.height, 0xB0000000);
		Ui.shadow(context, this.left, this.top, this.left + this.cardW, this.top + this.cardH, 100);
		Ui.card(context, this.left, this.top, this.left + this.cardW, this.top + this.cardH, C_BORDER, C_CARD);
		Ui.vGradient(context, this.left + 1, this.top + 1, this.left + this.cardW - 1, this.top + 42,
				Ui.withAlpha(C_DANGER, 44), Ui.withAlpha(C_DANGER, 0));
		context.fill(this.left + 1, this.top + 1, this.left + this.cardW - 1, this.top + 3, C_DANGER);
		Ui.shimmer(context, this.left + 8, this.top + 2, this.left + this.cardW - 8, 42,
				net.minecraft.util.Util.getMeasuringTimeMs(), 0xFFFFFFFF);

		context.drawTextWithShadow(this.textRenderer, Lang.t("el.ban.subtitle", this.targetName),
				this.left + 14, this.top + 10, C_TEXT);
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.ban.note"),
				this.left + 14, this.top + 22, C_MUTED);
		context.drawTextWithShadow(this.textRenderer, Lang.t("el.ban.count", this.banned().size()),
				this.left + 14, this.top + 38, C_MUTED);
		if (this.banned().isEmpty()) {
			context.drawTextWithShadow(this.textRenderer, Lang.t("el.ban.empty"),
					this.left + 14, this.top + 56, C_MUTED);
		}

		int gridRows = this.cardH >= 268 ? 2 : 1;
		int gridBottom = this.top + 52 + gridRows * 22;
		context.fill(this.left + 14, gridBottom + 2, this.left + this.cardW - 14, gridBottom + 3, C_BORDER);

		int tabY = gridBottom + 8;
		context.drawTextWithShadow(this.textRenderer, Lang.t(this.tab == 0 ? "el.ban.hintInv" : "el.ban.hintChest"),
				this.left + 14 + 140, tabY + 4, C_ACCENT);

		context.drawTextWithShadow(this.textRenderer, Lang.t("el.ban.sync"),
				this.left + 14 + 76, this.top + this.cardH - 22, C_MUTED);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	private ItemStack stackOf(String id) {
		Identifier identifier = Identifier.tryParse(id);
		if (identifier == null) {
			return ItemStack.EMPTY;
		}
		Item item = Registries.ITEM.get(identifier);
		return item == null ? ItemStack.EMPTY : new ItemStack(item);
	}
}
