package com.enderlink.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiScreen;

/** 所有界面的公共骨架：自适应面板 + 开启动画 + 统一按钮/热点管理。 */
public abstract class GuiEnderLinkBase extends GuiScreen {

    protected int px;
    protected int py;
    protected int pw;
    protected int ph;
    protected String title = "";
    protected String subtitle = "";

    protected final List<ElBtn> buttons = new ArrayList<>();
    protected final List<Runnable> actions = new ArrayList<>();

    private final List<int[]> hotRects = new ArrayList<>();
    private final List<Runnable> hotActions = new ArrayList<>();
    protected int hotIndex = -1;

    private final long openedAt = System.currentTimeMillis();

    protected void layout() {
        pw = Math.min(width - 24, 308);
        ph = Math.min(height - 24, 208);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    protected abstract void rebuild();

    protected ElBtn add(ElBtn btn, Runnable action) {
        buttons.add(btn);
        actions.add(action);
        return btn;
    }

    /** 自绘卡片的点击区域。 */
    protected int hot(int x, int y, int w, int h, Runnable action) {
        hotRects.add(new int[]{x, y, w, h});
        hotActions.add(action);
        return hotRects.size() - 1;
    }

    protected boolean isHot(int index) {
        return hotIndex == index;
    }

    protected void clearAll() {
        buttons.clear();
        actions.clear();
        hotRects.clear();
        hotActions.clear();
    }

    protected float openProgress() {
        return ElUi.ease((System.currentTimeMillis() - openedAt) / 220f);
    }

    @Override
    public void initGui() {
        layout();
        clearAll();
        rebuild();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        hotIndex = -1;
        for (int i = 0; i < hotRects.size(); i++) {
            int[] r = hotRects.get(i);
            if (mouseX >= r[0] && mouseX < r[0] + r[2] && mouseY >= r[1] && mouseY < r[1] + r[3]) {
                hotIndex = i;
            }
        }

        drawGradientRect(0, 0, width, height, 0x99000000, 0xB0000000);
        ElUi.panel(px, py, pw, ph, openProgress());

        ElUi.text(title, px + 12, py + 10, ElUi.TEXT);
        if (!subtitle.isEmpty()) {
            ElUi.text(ElUi.ellipsis(subtitle, pw - 70), px + 12, py + 21, ElUi.TEXT_DIM);
        }
        ElUi.rect(px + 1, py + 33, pw - 2, 1, ElUi.PANEL_EDGE);

        drawContent(mouseX, mouseY);
        for (ElBtn b : buttons) {
            b.update(mouseX, mouseY);
            b.draw();
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    protected abstract void drawContent(int mouseX, int mouseY);

    @Override
    public void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0) {
            for (int i = 0; i < buttons.size(); i++) {
                if (buttons.get(i).clicked(mouseX, mouseY)) {
                    actions.get(i).run();
                    return;
                }
            }
            for (int i = 0; i < hotRects.size(); i++) {
                int[] r = hotRects.get(i);
                if (mouseX >= r[0] && mouseX < r[0] + r[2] && mouseY >= r[1] && mouseY < r[1] + r[3]) {
                    hotActions.get(i).run();
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
