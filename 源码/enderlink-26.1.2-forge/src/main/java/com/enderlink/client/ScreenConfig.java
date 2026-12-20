package com.enderlink.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;

/** 总控制台：所有开关都能点一下切换。 */
public class ScreenConfig extends ScreenBase {

    private static final String[] KEYS = new String[]{
            "shareEnabled", "banEnabled", "hudEnabled", "hudDuration", "requireIdentity", "notifyJoin"
    };

    public ScreenConfig(Screen parent) {
        super(parent, "el.ui.config.title");
    }

    @Override
    protected void layout() {
        int y = footerY();
        int w = (pw - 24 - 6) / 2;
        button(px + 12, y, w, 18, Tr.s("el.btn.back"), this::onClose);
        button(px + 12 + w + 6, y, w, 18, Tr.s("el.btn.reload"), () -> ClientState.requestSync());
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor ms, int x, int y, int mouseX, int mouseY) {
        int rowW = pw - 24;
        ElUi.text(ms, ElUi.trim(Tr.s("el.ui.config.sub"), rowW), x + 12, y + 26, ElUi.TEXT_DIM);

        int rowY = y + 36;
        for (final String key : KEYS) {
            String value = ClientState.config.get(key);
            if (value == null) {
                value = "-";
            }
            boolean on = "true".equalsIgnoreCase(value);
            ElUi.rect(ms, x + 10, rowY, rowW - 4, 20, 0x33000000);
            ElUi.rect(ms, x + 10, rowY, 2, 20, on ? ElUi.GOOD : ElUi.LINE);
            String name = Tr.s("el.cfg." + key + ".name");
            ElUi.text(ms, name, x + 16, rowY + 6, ElUi.TEXT);
            String state = "true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)
                    ? (on ? "ON" : "OFF") : value;
            int stateW = ElUi.font().width(state);
            ElUi.text(ms, state, x + pw - 24 - stateW, rowY + 6, on ? ElUi.GOOD : ElUi.TEXT_DIM);
            int nameW = ElUi.font().width(name);
            int descW = x + pw - 26 - stateW - 8 - (x + 16 + nameW + 10);
            ElUi.text(ms, ElUi.trim(Tr.s("el.cfg." + key + ".desc"), descW),
                    x + 16 + nameW + 10, rowY + 6, ElUi.TEXT_DIM);
            row(x + 10, rowY, rowW - 4, 20, () -> {
                CompoundTag tag = new CompoundTag();
                tag.putString("key", key);
                action("config", tag);
            });
            rowY += 22;
        }
    }
}
