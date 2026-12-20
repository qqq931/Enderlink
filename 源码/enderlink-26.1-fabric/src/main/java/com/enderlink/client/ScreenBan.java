package com.enderlink.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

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
        button(px + 12, y, (pw - 24 - 6) / 2, 18, Tr.s("el.btn.back"), this::onClose);
        button(px + 12 + (pw - 24 - 6) / 2 + 6, y, (pw - 24 - 6) / 2, 18, Tr.s("el.btn.reload"),
                () -> ClientState.requestSync());
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor ms, int x, int y, int mouseX, int mouseY) {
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
            ElUi.text(ms, Tr.s("el.btn.revoke"), x + pw - 24 - ElUi.font().width(Tr.s("el.btn.revoke")), rowY,
                    ElUi.TEXT_DIM);
            row(x + 10, rowY - 3, rowW - 4, 15, () -> {
                CompoundTag tag = new CompoundTag();
                tag.putString("name", member.name);
                tag.putString("item", id);
                action("unban", tag);
            });
            rowY += 18;
        }
    }

    private static String itemName(String id) {
        try {
            net.minecraft.core.Holder<net.minecraft.world.item.Item> holder =
                    net.minecraft.core.registries.BuiltInRegistries.ITEM
                            .get(net.minecraft.resources.Identifier.parse(id)).orElse(null);
            if (holder != null) {
                return Component.translatable(holder.value().getDescriptionId()).getString();
            }
        } catch (Throwable ignored) {
        }
        return id;
    }
}
