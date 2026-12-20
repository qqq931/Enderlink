package com.enderlink.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.enderlink.net.Net;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.nbt.NBTTagCompound;

/** 管理界面：我的共享名单、邀请、收回、禁取、批准换机。 */
public class GuiEnderLinkManage extends GuiEnderLinkBase {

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

    private final GuiScreen parent;
    private final List<Row> rows = new ArrayList<>();
    private GuiTextField nameField;
    private int page = 0;
    private int totalPages = 1;

    public GuiEnderLinkManage(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    protected void rebuild() {
        clearAll();
        rows.clear();
        title = Tr.s("el.ui.manage.title");
        subtitle = Tr.s("el.ui.manage.sub", ClientState.MINE.size());

        int cx = px + 12;
        int cw = pw - 24;
        int cy = py + 38;

        nameField = new GuiTextField(0, fontRenderer, cx, cy, cw - 62, 18);
        nameField.setMaxStringLength(16);
        nameField.setText("");
        add(new ElBtn(cx + cw - 58, cy, 58, 18, Tr.s("el.btn.invite")), new Runnable() {
            @Override
            public void run() {
                String name = nameField.getText().trim();
                if (name.isEmpty()) {
                    return;
                }
                NBTTagCompound d = new NBTTagCompound();
                d.setString("name", name);
                Net.action("invite", d);
                nameField.setText("");
            }
        });

        int y = cy + 24;
        List<ClientState.Share> list = ClientState.MINE;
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
            r.h = 24;
            r.line1 = s.name.isEmpty() ? s.owner : s.name;
            String state;
            if (!s.accepted) {
                state = Tr.s("el.ui.manage.waiting");
                r.color = ElUi.WARN;
            } else if (s.pending) {
                state = Tr.s("el.ui.manage.rebind");
                r.color = ElUi.DANGER;
            } else if (s.banned > 0) {
                state = Tr.s("el.ui.manage.bannedN", s.banned);
                r.color = ElUi.ACCENT;
            } else {
                state = Tr.s("el.ui.manage.normal");
                r.color = ElUi.TEXT_DIM;
            }
            r.line2 = state + (s.online ? "  ●" : "  ○");
            r.hot = -1;
            rows.add(r);

            int bx = cx + cw - 3 * 40 - 4;
            add(new ElBtn(bx, y + 4, 38, 16, Tr.s("el.btn.ban")), new Runnable() {
                @Override
                public void run() {
                    mc.displayGuiScreen(new GuiEnderLinkBan(GuiEnderLinkManage.this, s.name, collectChestStacks()));
                }
            });
            add(new ElBtn(bx + 40, y + 4, 38, 16, Tr.s("el.btn.trust")), new Runnable() {
                @Override
                public void run() {
                    NBTTagCompound d = new NBTTagCompound();
                    d.setString("name", s.name);
                    Net.action("trust", d);
                }
            });
            add(new ElBtn(bx + 80, y + 4, 38, 16, Tr.s("el.btn.revoke")).accent(ElUi.DANGER), new Runnable() {
                @Override
                public void run() {
                    NBTTagCompound d = new NBTTagCompound();
                    d.setString("name", s.name);
                    Net.action("revoke", d);
                }
            });
            y += 27;
        }

        int barY = py + ph - 24;
        int bw = (pw - 24 - 8) / 3;
        add(new ElBtn(cx, barY, bw, 18, Tr.s("el.btn.import")), new Runnable() {
            @Override
            public void run() {
                Net.action("import", new NBTTagCompound());
            }
        });
        add(new ElBtn(cx + bw + 4, barY, bw, 18, Tr.s("el.btn.identity")), new Runnable() {
            @Override
            public void run() {
                mc.displayGuiScreen(new GuiEnderLinkIdentity(GuiEnderLinkManage.this));
            }
        });
        add(new ElBtn(cx + (bw + 4) * 2, barY, bw, 18, Tr.s("el.btn.back")), new Runnable() {
            @Override
            public void run() {
                mc.displayGuiScreen(parent);
            }
        });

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

    private List<net.minecraft.item.ItemStack> collectChestStacks() {
        List<net.minecraft.item.ItemStack> out = new ArrayList<>();
        if (mc.player != null && mc.player.openContainer instanceof com.enderlink.ContainerEnderLink) {
            com.enderlink.ContainerEnderLink c = (com.enderlink.ContainerEnderLink) mc.player.openContainer;
            for (int i = 0; i < 27; i++) {
                net.minecraft.inventory.Slot slot = c.inventorySlots.get(i);
                out.add(slot == null ? net.minecraft.item.ItemStack.EMPTY : slot.getStack());
            }
        }
        return out;
    }

    @Override
    protected void drawContent(int mouseX, int mouseY) {
        nameField.drawTextBox();
        if (nameField.getText().isEmpty() && !nameField.isFocused()) {
            ElUi.text(Tr.s("el.ui.manage.hint"), nameField.x + 5, nameField.y + 5, 0xFF5C6270);
        }

        for (Row r : rows) {
            ElUi.rect(r.x, r.y, r.w, r.h, ElUi.CARD);
            ElUi.rect(r.x, r.y, 3, r.h, r.color);
            ElUi.text(ElUi.ellipsis(r.line1, r.w - 130), r.x + 9, r.y + 4, ElUi.TEXT);
            ElUi.text(ElUi.ellipsis(r.line2, r.w - 130), r.x + 9, r.y + 14, r.color);
        }

        if (ClientState.MINE.isEmpty()) {
            ElUi.textCenter(Tr.s("el.ui.manage.empty"), px + pw / 2, py + ph / 2 - 20, ElUi.TEXT_DIM);
        }

        if (totalPages > 1) {
            ElUi.textCenter((page + 1) + "/" + totalPages, px + pw / 2, py + 8, ElUi.TEXT_DIM);
        }
    }

    @Override
    public void keyTyped(char typedChar, int keyCode) throws IOException {
        if (nameField.isFocused()) {
            if (keyCode == 28) {
                String name = nameField.getText().trim();
                if (!name.isEmpty()) {
                    NBTTagCompound d = new NBTTagCompound();
                    d.setString("name", name);
                    Net.action("invite", d);
                    nameField.setText("");
                }
                return;
            }
            if (nameField.textboxKeyTyped(typedChar, keyCode)) {
                return;
            }
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        nameField.mouseClicked(mouseX, mouseY, mouseButton);
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void updateScreen() {
        nameField.updateCursorCounter();
    }
}
