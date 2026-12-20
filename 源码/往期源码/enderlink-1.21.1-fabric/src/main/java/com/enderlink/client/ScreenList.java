package com.enderlink.client;

import java.util.UUID;

import net.minecraft.client.gui.DrawContext;

import net.minecraft.client.gui.screen.Screen;

/** 共享箱总览：自己的箱子 + 别人共享给你的箱子。 */
public class ScreenList extends ScreenBase {

    public ScreenList(Screen parent) {
        super(parent, "el.ui.main.title");
        // 列表上的“已用 x/27”来自服务端快照，每次打开都重新拉一次，否则会一直停在进服时的旧值
        ClientState.requestSync();
    }

    @Override
    protected void layout() {
        int y = footerY();
        int w = (pw - 24 - 6 * 3) / 4;
        button(px + 12, y, w, 18, Tr.s("el.btn.import"), () -> action("import", null));
        button(px + 12 + (w + 6), y, w, 18, Tr.s("el.btn.manage"), () -> client.setScreen(new ScreenManage(this)));
        button(px + 12 + (w + 6) * 2, y, w, 18, Tr.s("el.btn.config"), () -> client.setScreen(new ScreenConfig(this)));
        button(px + 12 + (w + 6) * 3, y, w, 18, Tr.s("el.btn.help"), () -> client.setScreen(new ScreenHelp(this)));
    }

    @Override
    protected void drawContent(DrawContext ms, int x, int y, int mouseX, int mouseY) {
        int rowY = y + 26;
        int rowW = pw - 24;
        ElUi.text(ms, Tr.s("el.ui.main.mine"), x + 12, rowY, ElUi.ACCENT);
        rowY += 12;
        String mine = Tr.s("el.ui.main.used", String.valueOf(ClientState.used));
        ElUi.text(ms, ElUi.trim(mine, rowW), x + 12, rowY, ElUi.TEXT);
        row(x + 8, rowY - 3, rowW, 16, () -> action("openOwn", null));
        rowY += 20;

        ElUi.rect(ms, x + 12, rowY, rowW, 1, ElUi.LINE);
        rowY += 8;

        if (ClientState.shared.isEmpty()) {
            ElUi.text(ms, Tr.s("el.ui.main.empty"), x + 12, rowY, ElUi.TEXT_DIM);
            ElUi.text(ms, Tr.s("el.ui.main.empty2"), x + 12, rowY + 13, ElUi.TEXT_DIM);
            return;
        }
        int max = Math.max(1, (py + ph - 46 - rowY) / 22);
        int shown = 0;
        for (final ClientState.Shared s : ClientState.shared) {
            if (shown++ >= max) {
                ElUi.text(ms, "...", x + 12, rowY, ElUi.TEXT_DIM);
                break;
            }
            ElUi.rect(ms, x + 10, rowY - 3, rowW - 4, 18, 0x33000000);
            ElUi.text(ms, ElUi.trim(s.name, rowW - 90), x + 14, rowY, ElUi.TEXT);
            String meta = Tr.s("el.ui.main.used", String.valueOf(s.used));
            ElUi.text(ms, meta, x + pw - 24 - ElUi.font().getWidth(meta), rowY, ElUi.TEXT_DIM);
            if (s.suspect) {
                ElUi.rect(ms, x + 10, rowY - 3, 2, 18, ElUi.DANGER);
            }
            row(x + 10, rowY - 3, rowW - 4, 18, () -> {
                try {
                    ClientState.requestOpen(UUID.fromString(s.owner));
                } catch (Exception ignored) {
                }
            });
            rowY += 22;
        }
    }
}
