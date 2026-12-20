package com.enderlink.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.minecraft.client.gui.screens.Screen;

/** 指令一览：不打开界面也能做所有事。 */
public class ScreenHelp extends ScreenBase {

    private static final String[] LINES = new String[]{
            "el.help.open", "el.help.list", "el.help.invite", "el.help.accept", "el.help.leave",
            "el.help.revoke", "el.help.ban", "el.help.unban", "el.help.import", "el.help.trust",
            "el.help.config", "el.help.id"
    };

    public ScreenHelp(Screen parent) {
        super(parent, "el.ui.help.title");
    }

    @Override
    protected void layout() {
        button(px + 12, footerY(), pw - 24, 18, Tr.s("el.btn.back"), this::onClose);
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor ms, int x, int y, int mouseX, int mouseY) {
        int rowY = y + 26;
        ElUi.text(ms, Tr.s("el.ui.help.sub"), x + 12, rowY, ElUi.TEXT_DIM);
        rowY += 14;
        int rowW = pw - 24;
        int max = Math.max(1, (py + ph - 42 - rowY) / 12);
        int shown = 0;
        for (String key : LINES) {
            if (shown++ >= max) {
                break;
            }
            ElUi.text(ms, ElUi.trim(Tr.s(key), rowW), x + 12, rowY, ElUi.TEXT);
            rowY += 12;
        }
    }
}
