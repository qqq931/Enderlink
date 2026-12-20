package com.enderlink.client;

import net.minecraft.client.gui.GuiGraphics;

import com.enderlink.ContainerEnderLink;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;

/** 共享箱界面：27 格 + 背包，头部信息收进面板，格位底按容器坐标画。 */
public class ScreenChest extends AbstractContainerScreen<ContainerEnderLink> {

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

    public ScreenChest(ContainerEnderLink c, Inventory inv, Component title) {
        super(c, inv, title);
        this.c = c;
        this.imageWidth = 218;
        this.imageHeight = 214;
    }

    @Override
    public void init() {
        super.init();
        btnY = topPos + 9;
        clsX = leftPos + imageWidth - PAD - 17;
        cfgX = clsX - 5 - 46;
        manX = cfgX - 6 - 46;
    }

    @Override
    protected void renderBg(GuiGraphics ms, float partialTicks, int mouseX, int mouseY) {
        ElUi.panel(ms, leftPos, topPos, imageWidth, imageHeight, ElUi.PANEL);
        ElUi.accentLine(ms, leftPos, topPos, imageWidth, ElUi.progress(openedAt, 220));
        ElUi.rect(ms, leftPos + PAD, topPos + 108, imageWidth - PAD * 2, 1, ElUi.LINE);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                cell(ms, leftPos + CHEST_X + col * 18, topPos + CHEST_Y + row * 18);
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                cell(ms, leftPos + INV_X + col * 18, topPos + INV_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            cell(ms, leftPos + INV_X + col * 18, topPos + HOT_Y);
        }
    }

    private void cell(GuiGraphics ms, int x, int y) {
        ElUi.rect(ms, x - 1, y - 1, 18, 18, 0xFF2B323E);
        ElUi.rect(ms, x, y, 16, 16, 0x990A0D12);
    }

    @Override
    protected void renderLabels(GuiGraphics ms, int mouseX, int mouseY) {
        String title = c.own ? Tr.s("el.chest.own") : Tr.s("el.chest.other", c.ownerName);
        ElUi.text(ms, ElUi.trim(title, manX - leftPos - PAD - 8), PAD, 12, ElUi.TEXT);
        String sub = c.own ? Tr.s("el.chest.hint.own")
                : (c.canPut() ? Tr.s("el.chest.hint.viewer") : Tr.s("el.chest.hint.readonly"));
        ElUi.text(ms, ElUi.trim(sub, imageWidth - PAD * 2), PAD, 30, ElUi.TEXT_DIM);
        ElUi.text(ms, Tr.s("el.ui.inventory"), PAD, 113, ElUi.TEXT_DIM);
    }

    @Override
    public void render(GuiGraphics ms, int mouseX, int mouseY, float partialTicks) {
        super.render(ms, mouseX, mouseY, partialTicks);
        btn(ms, manX, btnY, 46, 15, Tr.s("el.btn.manage"), mouseX, mouseY, ElUi.ACCENT);
        btn(ms, cfgX, btnY, 46, 15, Tr.s("el.btn.config"), mouseX, mouseY, ElUi.ACCENT);
        btn(ms, clsX, btnY, 17, 15, "x", mouseX, mouseY, ElUi.DANGER);
    }

    private void btn(GuiGraphics ms, int x, int y, int w, int h, String label, int mx, int my, int accent) {
        boolean hot = mx >= x && mx < x + w && my >= y && my < y + h;
        ElUi.panel(ms, x, y, w, h, hot ? ElUi.mix(ElUi.PANEL_ALT, accent, 0.25f) : ElUi.PANEL_ALT);
        if (hot) {
            ElUi.frame(ms, x, y, x + w, y + h, accent);
        }
        ElUi.centered(ms, label, x + w / 2, y + (h - 8) / 2, hot ? ElUi.TEXT : ElUi.TEXT_DIM);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            if (hit(mx, my, clsX, btnY, 17, 15)) {
                ElUi.click();
                this.onClose();
                return true;
            }
            if (hit(mx, my, cfgX, btnY, 46, 15)) {
                ElUi.click();
                com.enderlink.net.Net.action("uiConfig", new net.minecraft.nbt.CompoundTag());
                return true;
            }
            if (hit(mx, my, manX, btnY, 46, 15)) {
                ElUi.click();
                com.enderlink.net.Net.action("uiManage", new net.minecraft.nbt.CompoundTag());
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
