package com.enderlink.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

/** 指令速查：界面能做的，这里全都有对应指令。 */
public class GuiEnderLinkHelp extends GuiEnderLinkBase {

    private final List<String> lines = new ArrayList<>();
    private int page = 0;
    private static final int PER_PAGE = 8;

    @Override
    protected void rebuild() {
        clearAll();
        title = Tr.s("el.ui.help.title");
        subtitle = Tr.s("el.ui.help.sub");
        lines.clear();
        for (String key : new String[]{"el.help.open", "el.help.list", "el.help.invite", "el.help.accept",
                "el.help.leave", "el.help.revoke", "el.help.ban", "el.help.unban", "el.help.import",
                "el.help.trust", "el.help.config", "el.help.id"}) {
            lines.add(Tr.s(key));
        }

        int inner = Math.max(1, (ph - 70) / 13);
        int pages = Math.max(1, (lines.size() + inner - 1) / inner);
        if (page >= pages) {
            page = pages - 1;
        }
        if (page < 0) {
            page = 0;
        }

        int barY = py + ph - 24;
        add(new ElBtn(px + 12, barY, 62, 18, Tr.s("el.btn.back")), new Runnable() {
            @Override
            public void run() {
                mc.displayGuiScreen(null);
            }
        });
        if (pages > 1) {
            final int total = pages;
            add(new ElBtn(px + pw - 60, barY, 16, 18, "<"), new Runnable() {
                @Override
                public void run() {
                    page = Math.max(0, page - 1);
                    initGui();
                }
            });
            add(new ElBtn(px + pw - 40, barY, 16, 18, ">"), new Runnable() {
                @Override
                public void run() {
                    page = Math.min(total - 1, page + 1);
                    initGui();
                }
            });
        }
    }

    @Override
    protected void drawContent(int mouseX, int mouseY) {
        int cx = px + 12;
        int cw = pw - 24;
        int y = py + 40;
        int inner = Math.max(1, (ph - 70) / 13);
        int start = page * inner;
        for (int i = 0; i < inner && start + i < lines.size(); i++) {
            ElUi.rect(cx, y - 2, cw, 12, i % 2 == 0 ? 0x22FFFFFF : 0x11FFFFFF);
            ElUi.text(ElUi.ellipsis(lines.get(start + i), cw - 6), cx + 4, y, ElUi.TEXT);
            y += 13;
        }
    }
}
