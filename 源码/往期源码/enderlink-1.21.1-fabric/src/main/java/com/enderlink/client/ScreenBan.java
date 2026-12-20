package com.enderlink.client;


import net.minecraft.registry.Registries;
import net.minecraft.client.gui.DrawContext;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;

/** 对某个成员逐项禁取：点红框的一项就解除。 */
public class ScreenBan extends ScreenBase {

    private final ClientState.Member member;

    public ScreenBan(Screen parent, ClientState.Member member) {
        super(parent, "el.ui.ban.title");
        this.member = member;
    }

    @Override
    protected String titleText() {
        return Tr.s("el.ui.ban.title", member.name);
    }

    @Override
    protected void layout() {
        int y = footerY();
        button(px + 12, y, (pw - 24 - 6) / 2, 18, Tr.s("el.btn.back"), this::close);
        button(px + 12 + (pw - 24 - 6) / 2 + 6, y, (pw - 24 - 6) / 2, 18, Tr.s("el.btn.reload"),
                () -> ClientState.requestSync());
    }

    @Override
    protected void drawContent(DrawContext ms, int x, int y, int mouseX, int mouseY) {
        int rowY = y + 26;
        int rowW = pw - 24;
        String sub = Tr.s("el.ui.ban.count", String.valueOf(member.items.size()));
        ElUi.text(ms, sub, x + 12, rowY, ElUi.TEXT_DIM);
        rowY += 16;

        if (member.items.isEmpty()) {
            ElUi.text(ms, Tr.s("el.ui.ban.empty"), x + 12, rowY, ElUi.TEXT_DIM);
            return;
        }
        int max = Math.max(1, (py + ph - 44 - rowY) / 18);
        int shown = 0;
        for (final String id : member.items) {
            if (shown++ >= max) {
                break;
            }
            ElUi.rect(ms, x + 10, rowY - 3, rowW - 4, 15, 0x33000000);
            ElUi.rect(ms, x + 10, rowY - 3, 2, 15, ElUi.DANGER);
            ElUi.text(ms, ElUi.trim(itemName(id), rowW - 30), x + 16, rowY, ElUi.TEXT);
            ElUi.text(ms, Tr.s("el.btn.revoke"), x + pw - 24 - ElUi.font().getWidth(Tr.s("el.btn.revoke")), rowY,
                    ElUi.TEXT_DIM);
            row(x + 10, rowY - 3, rowW - 4, 15, () -> {
                NbtCompound tag = new NbtCompound();
                tag.putString("name", member.name);
                tag.putString("item", id);
                action("unban", tag);
            });
            rowY += 18;
        }
    }

    private static String itemName(String id) {
        try {
            net.minecraft.util.Identifier key = net.minecraft.util.Identifier.tryParse(id);
            if (key == null) {
                return id;
            }
            net.minecraft.item.Item item = net.minecraft.registry.Registries.ITEM.get(key);
            if (item != null) {
                return Text.translatable(item.getTranslationKey()).getString();
            }
        } catch (Throwable ignored) {
        }
        return id;
    }
}
