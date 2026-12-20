package com.enderlink.client;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

/** 身份信息页：本机凭证、账号、文件位置，以及怎么换机。 */
public class GuiEnderLinkIdentity extends GuiEnderLinkBase {

    private final GuiScreen parent;
    private String copied = "";

    public GuiEnderLinkIdentity(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    protected void rebuild() {
        clearAll();
        title = Tr.s("el.ui.id.title");
        subtitle = Tr.s("el.ui.id.sub");

        int cx = px + 12;
        int cw = pw - 24;
        int barY = py + ph - 24;

        add(new ElBtn(cx, barY, 62, 18, Tr.s("el.btn.copy")), new Runnable() {
            @Override
            public void run() {
                setClipboardString(ClientIdentity.token());
                copied = Tr.s("el.ui.id.copied");
            }
        });
        add(new ElBtn(cx + 66, barY, 62, 18, Tr.s("el.btn.reload")), new Runnable() {
            @Override
            public void run() {
                ClientIdentity.load();
                copied = "";
                initGui();
            }
        });
        add(new ElBtn(cx + cw - 62, barY, 62, 18, Tr.s("el.btn.back")), new Runnable() {
            @Override
            public void run() {
                mc.displayGuiScreen(parent);
            }
        });
    }

    @Override
    protected void drawContent(int mouseX, int mouseY) {
        int cx = px + 12;
        int cw = pw - 24;
        int y = py + 38;

        y = line(cx, cw, y, Tr.s("el.ui.id.account"), ClientIdentity.account());
        y = line(cx, cw, y, Tr.s("el.ui.id.token"), ClientIdentity.token().isEmpty() ? "-" : ClientIdentity.token().substring(0, 8));
        y = line(cx, cw, y, Tr.s("el.ui.id.machine"), ClientIdentity.machineShort());
        y = line(cx, cw, y, Tr.s("el.ui.id.serverToken"),
                ClientState.tokenShort.isEmpty() ? "-" : ClientState.tokenShort);

        ElUi.text(Tr.s("el.ui.id.file"), cx, y + 2, ElUi.TEXT_DIM);
        ElUi.text(ElUi.ellipsis(ClientIdentity.file() == null ? "-" : ClientIdentity.file().getAbsolutePath(), cw),
                cx, y + 12, 0xFF7B8290);

        ElUi.text(Tr.s("el.ui.id.note1"), cx, y + 28, ElUi.TEXT_DIM);
        ElUi.text(Tr.s("el.ui.id.note2"), cx, y + 39, ElUi.TEXT_DIM);

        if (!copied.isEmpty()) {
            ElUi.text(copied, cx, py + ph - 34, ElUi.OK);
        }
    }

    private int line(int x, int w, int y, String label, String value) {
        ElUi.text(label, x, y, ElUi.TEXT_DIM);
        ElUi.text(ElUi.ellipsis(value, w - 78), x + 78, y, ElUi.TEXT);
        return y + 12;
    }
}
