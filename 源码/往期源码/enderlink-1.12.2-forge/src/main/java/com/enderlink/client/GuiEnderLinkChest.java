package com.enderlink.client;

import com.enderlink.ContainerEnderLink;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;

/** 共享箱界面：27 格 + 背包。头部信息收进面板，格位底按容器真实坐标画，不会错位。 */
public class GuiEnderLinkChest extends GuiContainer {

    private static final int PAD = 10;

    private final ContainerEnderLink container;
    private final ElBtn manageBtn;
    private final ElBtn configBtn;
    private final ElBtn closeBtn;
    private final long openedAt = System.currentTimeMillis();

    public GuiEnderLinkChest(ContainerEnderLink container) {
        super(container);
        this.container = container;
        this.xSize = 218;
        this.ySize = 214;
        this.manageBtn = new ElBtn(0, 0, 46, 15, Tr.s("el.btn.manage"));
        this.configBtn = new ElBtn(0, 0, 46, 15, Tr.s("el.btn.config"));
        this.closeBtn = new ElBtn(0, 0, 17, 15, "x").accent(ElUi.DANGER);
    }

    @Override
    public void initGui() {
        super.initGui();
        int right = guiLeft + xSize - PAD;
        int top = guiTop + 9;
        closeBtn.x = right - closeBtn.w;
        closeBtn.y = top;
        configBtn.x = closeBtn.x - 5 - configBtn.w;
        configBtn.y = top;
        manageBtn.x = configBtn.x - 6 - manageBtn.w;
        manageBtn.y = top;
    }

    private float openProgress() {
        return ElUi.ease((System.currentTimeMillis() - openedAt) / 220f);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        ElUi.panel(guiLeft, guiTop, xSize, ySize, openProgress());
        // 箱子与背包之间的分隔线
        ElUi.rect(guiLeft + PAD, guiTop + 108, xSize - PAD * 2, 1, ElUi.PANEL_EDGE);
        for (int i = 0; i < container.inventorySlots.size(); i++) {
            Slot s = container.inventorySlots.get(i);
            ElUi.rect(guiLeft + s.xPos - 1, guiTop + s.yPos - 1, 18, 18, 0xFF2B323E);
            ElUi.rect(guiLeft + s.xPos, guiTop + s.yPos, 16, 16, 0x990A0D12);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = container.isOwn() ? Tr.s("el.chest.own")
                : Tr.s("el.chest.other", container.ownerName());
        int titleMax = manageBtn.x - guiLeft - PAD - 8;
        ElUi.text(ElUi.ellipsis(title, titleMax), PAD, 12, ElUi.TEXT);

        String sub = container.isOwn() ? Tr.s("el.chest.hint.own")
                : (container.isPutAllowed() ? Tr.s("el.chest.hint.viewer") : Tr.s("el.chest.hint.readonly"));
        ElUi.text(ElUi.ellipsis(sub, xSize - PAD * 2), PAD, 30, ElUi.TEXT_DIM);

        ElUi.text(Tr.s("el.ui.inventory"), PAD, 113, ElUi.TEXT_DIM);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        manageBtn.update(mouseX, mouseY);
        configBtn.update(mouseX, mouseY);
        closeBtn.update(mouseX, mouseY);
        manageBtn.draw();
        configBtn.draw();
        closeBtn.draw();
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int mouseButton) throws java.io.IOException {
        if (mouseButton == 0) {
            if (closeBtn.clicked(mouseX, mouseY)) {
                mc.displayGuiScreen(null);
                return;
            }
            if (configBtn.clicked(mouseX, mouseY)) {
                mc.displayGuiScreen(new GuiEnderLinkConfig(this));
                return;
            }
            if (manageBtn.clicked(mouseX, mouseY)) {
                mc.displayGuiScreen(new GuiEnderLinkManage(this));
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
