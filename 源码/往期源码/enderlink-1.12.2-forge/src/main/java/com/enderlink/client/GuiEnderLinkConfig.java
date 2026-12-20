package com.enderlink.client;

import com.enderlink.ConfigKeys;
import com.enderlink.net.Net;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.nbt.NBTTagCompound;

/** 总控制台：六个开关 + 身份入口。以后要加开关直接往 ConfigKeys 里加。 */
public class GuiEnderLinkConfig extends GuiEnderLinkBase {

    private final GuiScreen parent;

    public GuiEnderLinkConfig(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    protected void rebuild() {
        clearAll();
        title = Tr.s("el.ui.config.title");
        subtitle = Tr.s("el.ui.config.sub");

        int cx = px + 12;
        int cw = pw - 24;
        int y = py + 38;
        for (final String key : ConfigKeys.ALL) {
            final boolean on = Boolean.TRUE.equals(ClientState.CONFIG.get(key));
            hot(cx, y, cw, 21, new Runnable() {
                @Override
                public void run() {
                    NBTTagCompound d = new NBTTagCompound();
                    d.setString("key", key);
                    Net.action("config", d);
                    ClientState.CONFIG.put(key, !on);
                }
            });
            y += 23;
        }

        int barY = py + ph - 24;
        add(new ElBtn(cx, barY, 76, 18, Tr.s("el.btn.identity")), new Runnable() {
            @Override
            public void run() {
                mc.displayGuiScreen(new GuiEnderLinkIdentity(GuiEnderLinkConfig.this));
            }
        });
        add(new ElBtn(cx + cw - 66, barY, 66, 18, Tr.s("el.btn.back")), new Runnable() {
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
        int index = 0;
        for (String key : ConfigKeys.ALL) {
            boolean on = Boolean.TRUE.equals(ClientState.CONFIG.get(key));
            boolean hovered = isHot(index);
            ElUi.rect(cx, y, cw, 21, hovered ? ElUi.CARD_HOVER : ElUi.CARD);
            ElUi.rect(cx, y, 3, 21, on ? ElUi.ACCENT : 0xFF3A3F4A);
            ElUi.text(Tr.s("el.cfg." + key + ".name"), cx + 9, y + 3, ElUi.TEXT);
            ElUi.text(ElUi.ellipsis(Tr.s("el.cfg." + key + ".desc"), cw - 50), cx + 9, y + 12, 0xFF7B8290);

            int swX = cx + cw - 33;
            ElUi.rect(swX, y + 6, 24, 9, on ? ElUi.ACCENT : 0xFF3A3F4A);
            ElUi.rect(swX + (on ? 13 : 1), y + 4, 10, 13, on ? 0xFFEDEFF2 : 0xFF6B7280);
            y += 23;
            index++;
        }
    }
}
