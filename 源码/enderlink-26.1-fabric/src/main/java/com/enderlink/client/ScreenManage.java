package com.enderlink.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.minecraft.client.gui.screens.Screen;

/** 管理共享对象：看谁在用你的箱子，点进去逐项禁取。 */
public class ScreenManage extends ScreenBase {

    public ScreenManage(Screen parent) {
        super(parent, "el.ui.manage.title");
    }

    @Override
    protected void layout() {
        int y = footerY();
        int w = (pw - 24 - 6) / 2;
        button(px + 12, y, w, 18, Tr.s("el.btn.reload"), () -> ClientState.requestSync());
        button(px + 12 + w + 6, y, w, 18, Tr.s("el.btn.back"), this::onClose);
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor ms, int x, int y, int mouseX, int mouseY) {
        int rowY = y + 26;
        int rowW = pw - 24;
        ElUi.text(ms, Tr.s("el.ui.manage.sub", String.valueOf(ClientState.members.size())), x + 12, rowY, ElUi.ACCENT);
        rowY += 14;

        if (ClientState.members.isEmpty()) {
            ElUi.text(ms, Tr.s("el.ui.manage.empty"), x + 12, rowY, ElUi.TEXT_DIM);
            ElUi.text(ms, Tr.s("el.ui.manage.hint"), x + 12, rowY + 13, ElUi.TEXT_DIM);
            return;
        }
        int max = Math.max(1, (py + ph - 48 - rowY) / 22);
        int shown = 0;
        for (final ClientState.Member m : ClientState.members) {
            if (shown++ >= max) {
                break;
            }
            ElUi.rect(ms, x + 10, rowY - 3, rowW - 4, 18, 0x33000000);
            ElUi.text(ms, ElUi.trim(m.name, rowW - 110), x + 14, rowY, ElUi.TEXT);
            String state;
            if (m.accepted) {
                state = m.bans > 0 ? Tr.s("el.ui.manage.bannedN", String.valueOf(m.bans)) : Tr.s("el.ui.manage.normal");
            } else {
                state = Tr.s("el.ui.manage.waiting");
            }
            ElUi.text(ms, state, x + pw - 24 - ElUi.font().width(state), rowY, m.accepted ? ElUi.TEXT_DIM : ElUi.WARN);
            if (m.suspect) {
                ElUi.rect(ms, x + 10, rowY - 3, 2, 18, ElUi.DANGER);
            }
            row(x + 10, rowY - 3, rowW - 4, 18, () -> minecraft.setScreen(new ScreenBan(this, m)));
            rowY += 22;
        }
    }
}
