package com.enderlink.client;

import net.minecraft.client.gui.DrawContext;

import com.enderlink.ContainerEnderLink;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** 共享箱界面：27 格 + 背包，头部信息收进面板，格位底按容器坐标画。 */
public class ScreenChest extends HandledScreen<ContainerEnderLink> {

    private static final int PAD = 10;
    private static final int CHEST_X = 29;
    private static final int CHEST_Y = 48;
    private static final int INV_X = 29;
    private static final int INV_Y = 124;
    private static final int HOT_Y = 186;

    private final ContainerEnderLink c;
    private final long openedAt = System.currentTimeMillis();

    private int manX;
    private int cfgX;
    private int clsX;
    private int btnY;

    public ScreenChest(ContainerEnderLink c, PlayerInventory inv, Text title) {
        super(c, inv, title);
        this.c = c;
        this.backgroundWidth = 218;
        this.backgroundHeight = 214;
    }

    @Override
    public void init() {
        super.init();
        btnY = y + 9;
        clsX = x + backgroundWidth - PAD - 17;
        cfgX = clsX - 5 - 46;
        manX = cfgX - 6 - 46;
    }

    @Override
    protected void drawBackground(DrawContext ms, float partialTicks, int mouseX, int mouseY) {
        ElUi.panel(ms, x, y, backgroundWidth, backgroundHeight, ElUi.PANEL);
        ElUi.accentLine(ms, x, y, backgroundWidth, ElUi.progress(openedAt, 220));
        ElUi.rect(ms, x + PAD, y + 108, backgroundWidth - PAD * 2, 1, ElUi.LINE);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                cell(ms, x + CHEST_X + col * 18, y + CHEST_Y + row * 18);
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                cell(ms, x + INV_X + col * 18, y + INV_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            cell(ms, x + INV_X + col * 18, y + HOT_Y);
        }
    }

    private void cell(DrawContext ms, int cx, int cy) {
        ElUi.rect(ms, cx - 1, cy - 1, 18, 18, 0xFF2B323E);
        ElUi.rect(ms, cx, cy, 16, 16, 0x990A0D12);
    }

    @Override
    protected void drawForeground(DrawContext ms, int mouseX, int mouseY) {
        String title = c.own ? Tr.s("el.chest.own") : Tr.s("el.chest.other", c.ownerName);
        ElUi.text(ms, ElUi.trim(title, manX - x - PAD - 8), PAD, 12, ElUi.TEXT);
        String sub = c.own ? Tr.s("el.chest.hint.own")
                : (c.canPut() ? Tr.s("el.chest.hint.viewer") : Tr.s("el.chest.hint.readonly"));
        ElUi.text(ms, ElUi.trim(sub, backgroundWidth - PAD * 2), PAD, 30, ElUi.TEXT_DIM);
        ElUi.text(ms, Tr.s("el.ui.inventory"), PAD, 113, ElUi.TEXT_DIM);
    }

    @Override
    public void render(DrawContext ms, int mouseX, int mouseY, float partialTicks) {
        super.render(ms, mouseX, mouseY, partialTicks);
        btn(ms, manX, btnY, 46, 15, Tr.s("el.btn.manage"), mouseX, mouseY, ElUi.ACCENT);
        btn(ms, cfgX, btnY, 46, 15, Tr.s("el.btn.config"), mouseX, mouseY, ElUi.ACCENT);
        btn(ms, clsX, btnY, 17, 15, "x", mouseX, mouseY, ElUi.DANGER);
    }

    private void btn(DrawContext ms, int bx, int by, int w, int h, String label, int mx, int my, int accent) {
        boolean hot = mx >= bx && mx < bx + w && my >= by && my < by + h;
        ElUi.panel(ms, bx, by, w, h, hot ? ElUi.mix(ElUi.PANEL_ALT, accent, 0.25f) : ElUi.PANEL_ALT);
        if (hot) {
            ElUi.frame(ms, bx, by, bx + w, by + h, accent);
        }
        ElUi.centered(ms, label, bx + w / 2, by + (h - 8) / 2, hot ? ElUi.TEXT : ElUi.TEXT_DIM);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.gui.Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        if (click.button() == 0) {
            if (hit(mx, my, clsX, btnY, 17, 15)) {
                ElUi.click();
                this.close();
                return true;
            }
            if (hit(mx, my, cfgX, btnY, 46, 15)) {
                ElUi.click();
                com.enderlink.net.Net.action("uiConfig", new net.minecraft.nbt.NbtCompound());
                return true;
            }
            if (hit(mx, my, manX, btnY, 46, 15)) {
                ElUi.click();
                com.enderlink.net.Net.action("uiManage", new net.minecraft.nbt.NbtCompound());
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    private static boolean hit(double mx, double my, int bx, int by, int w, int h) {
        return mx >= bx && mx < bx + w && my >= by && my < by + h;
    }

    @Override
    public void removed() {
        super.removed();
        // 关箱时先用本地这 27 格算一遍，数字立刻是对的，再向服务端要一次权威快照
        if (c.own) {
            int n = 0;
            for (int i = 0; i < 27; i++) {
                if (!c.getSlot(i).getStack().isEmpty()) {
                    n++;
                }
            }
            ClientState.used = n;
        }
        ClientState.requestSync();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
