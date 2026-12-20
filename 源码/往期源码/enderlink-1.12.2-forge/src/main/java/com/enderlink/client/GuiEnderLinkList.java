package com.enderlink.client;

import java.util.ArrayList;
import java.util.List;

import com.enderlink.net.Net;

import net.minecraft.client.resources.I18n;
import net.minecraft.nbt.NBTTagCompound;

/** 主界面：我的箱子 + 收到的邀请 + 已共享的箱子（分页）。 */
public class GuiEnderLinkList extends GuiEnderLinkBase {

    private static final int PER_PAGE = 3;

    private static class Row {
        int x;
        int y;
        int w;
        int h;
        int hot;
        String line1;
        String line2;
        int color;
    }

    private final List<Row> rows = new ArrayList<>();
    private int page = 0;
    private int totalPages = 1;

    @Override
    protected void rebuild() {
        clearAll();
        rows.clear();
        title = Tr.s("el.ui.main.title");
        subtitle = Tr.s("el.ui.main.sub", ClientState.ownName, ClientState.ownUsed);

        int cx = px + 12;
        int cw = pw - 24;
        int cy = py + 38;

        Row own = new Row();
        own.x = cx;
        own.y = cy;
        own.w = cw;
        own.h = 26;
        own.line1 = Tr.s("el.ui.main.mine");
        own.line2 = Tr.s("el.ui.main.used", ClientState.ownUsed);
        own.color = ElUi.ACCENT;
        own.hot = hot(cx, cy, cw, 26, new Runnable() {
            @Override
            public void run() {
                Net.action("openOwn", new NBTTagCompound());
            }
        });
        rows.add(own);

        int y = cy + 30;

        // 邀请（最多两条，直接给按钮，避免点进二级页）
        int shownInvites = 0;
        for (final ClientState.Share s : ClientState.INVITES) {
            if (shownInvites >= 2) {
                break;
            }
            Row r = new Row();
            r.x = cx;
            r.y = y;
            r.w = cw;
            r.h = 22;
            r.line1 = s.name;
            r.line2 = Tr.s("el.ui.main.invited");
            r.color = ElUi.WARN;
            r.hot = -1;
            rows.add(r);

            add(new ElBtn(cx + cw - 74, y + 3, 34, 16, Tr.s("el.btn.accept")), new Runnable() {
                @Override
                public void run() {
                    NBTTagCompound d = new NBTTagCompound();
                    d.setString("owner", s.owner);
                    d.setString("name", s.name);
                    Net.action("accept", d);
                }
            });
            add(new ElBtn(cx + cw - 36, y + 3, 34, 16, Tr.s("el.btn.reject")).accent(ElUi.DANGER), new Runnable() {
                @Override
                public void run() {
                    NBTTagCompound d = new NBTTagCompound();
                    d.setString("owner", s.owner);
                    d.setString("name", s.name);
                    Net.action("reject", d);
                }
            });
            y += 25;
            shownInvites++;
        }

        // 已共享的箱子
        List<ClientState.Share> list = ClientState.RECEIVED;
        totalPages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        if (page >= totalPages) {
            page = totalPages - 1;
        }
        if (page < 0) {
            page = 0;
        }
        int from = page * PER_PAGE;
        int to = Math.min(list.size(), from + PER_PAGE);
        for (int i = from; i < to; i++) {
            final ClientState.Share s = list.get(i);
            Row r = new Row();
            r.x = cx;
            r.y = y;
            r.w = cw;
            r.h = 22;
            r.line1 = s.name;
            String state = s.suspect ? Tr.s("el.ui.main.suspect")
                    : (s.pending ? Tr.s("el.ui.main.pending")
                    : (s.banned > 0 ? Tr.s("el.ui.main.bannedN", s.banned) : Tr.s("el.ui.main.normal")));
            r.line2 = state;
            r.color = s.suspect || s.pending ? ElUi.DANGER : ElUi.TEXT_DIM;
            r.hot = hot(cx, y, cw, 22, new Runnable() {
                @Override
                public void run() {
                    NBTTagCompound d = new NBTTagCompound();
                    d.setString("owner", s.owner);
                    d.setString("name", s.name);
                    Net.action("open", d);
                }
            });
            rows.add(r);
            y += 24;
        }

        if (ClientState.RECEIVED.isEmpty()) {
            // 占位提示，画在 drawContent 里
        }

        // 底栏
        int barY = py + ph - 24;
        int bw = (pw - 24 - 8) / 3;
        add(new ElBtn(cx, barY, bw, 18, Tr.s("el.btn.manage")), new Runnable() {
            @Override
            public void run() {
                mc.displayGuiScreen(new GuiEnderLinkManage(null));
            }
        });
        add(new ElBtn(cx + bw + 4, barY, bw, 18, Tr.s("el.btn.config")), new Runnable() {
            @Override
            public void run() {
                mc.displayGuiScreen(new GuiEnderLinkConfig(null));
            }
        });
        add(new ElBtn(cx + (bw + 4) * 2, barY, bw, 18, Tr.s("el.btn.commands")), new Runnable() {
            @Override
            public void run() {
                mc.displayGuiScreen(new GuiEnderLinkHelp());
            }
        });

        // 翻页
        if (totalPages > 1) {
            add(new ElBtn(px + pw - 52, py + 8, 14, 14, "<"), new Runnable() {
                @Override
                public void run() {
                    page = Math.max(0, page - 1);
                    initGui();
                }
            });
            add(new ElBtn(px + pw - 34, py + 8, 14, 14, ">"), new Runnable() {
                @Override
                public void run() {
                    page = Math.min(totalPages - 1, page + 1);
                    initGui();
                }
            });
        }
    }

    @Override
    protected void drawContent(int mouseX, int mouseY) {
        for (Row r : rows) {
            boolean hovered = r.hot >= 0 && isHot(r.hot);
            ElUi.rect(r.x, r.y, r.w, r.h, hovered ? ElUi.CARD_HOVER : ElUi.CARD);
            ElUi.rect(r.x, r.y, 3, r.h, r.color);
            ElUi.outline(r.x, r.y, r.w, r.h, hovered ? r.color : ElUi.PANEL_EDGE);
            ElUi.text(ElUi.ellipsis(r.line1, r.w - 90), r.x + 9, r.y + 4, ElUi.TEXT);
            ElUi.text(ElUi.ellipsis(r.line2, r.w - 90), r.x + 9, r.y + 13, r.color == ElUi.ACCENT ? ElUi.ACCENT : ElUi.TEXT_DIM);
        }

        if (ClientState.RECEIVED.isEmpty() && ClientState.INVITES.isEmpty()) {
            int cy = py + ph / 2 - 10;
            ElUi.textCenter(Tr.s("el.ui.main.empty"), px + pw / 2, cy, ElUi.TEXT_DIM);
            ElUi.textCenter(Tr.s("el.ui.main.empty2"), px + pw / 2, cy + 12, ElUi.TEXT_DIM);
        }

        if (totalPages > 1) {
            ElUi.textCenter((page + 1) + "/" + totalPages, px + pw / 2, py + 8, ElUi.TEXT_DIM);
        }

        ElUi.text(Tr.s("el.ui.main.footer", ClientState.tokenShort.isEmpty() ? "-" : ClientState.tokenShort),
                px + 12, py + ph - 12, 0xFF6B7280);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
    }
}
