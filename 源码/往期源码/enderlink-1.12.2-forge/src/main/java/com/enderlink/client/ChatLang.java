package com.enderlink.client;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * 服务端发来的是 translate 组件，客户端解析时又走 Locale 表。
 * 为了不让聊天栏里蹦出 el.* 键名，这里进来就自己换一遍。
 */
public class ChatLang {

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent event) {
        ITextComponent msg = event.getMessage();
        if (msg == null) {
            return;
        }
        ITextComponent fixed = fix(msg);
        if (fixed != null) {
            event.setMessage(fixed);
        }
    }

    private static ITextComponent fix(ITextComponent c) {
        if (c == null) {
            return null;
        }
        ITextComponent out;
        if (c instanceof TextComponentTranslation) {
            TextComponentTranslation t = (TextComponentTranslation) c;
            if (t.getKey() != null && t.getKey().startsWith("el.")) {
                String s = Tr.s(t.getKey(), t.getFormatArgs());
                if (!s.equals(t.getKey())) {
                    TextComponentString r = new TextComponentString(s);
                    r.setStyle(t.getStyle().createShallowCopy());
                    for (ITextComponent sib : t.getSiblings()) {
                        ITextComponent f = fix(sib);
                        if (f != null) {
                            r.appendSibling(f);
                        }
                    }
                    return r;
                }
            }
            out = new TextComponentTranslation(t.getKey(), t.getFormatArgs());
        } else if (c instanceof TextComponentString) {
            out = new TextComponentString(((TextComponentString) c).getText());
        } else {
            out = c;
        }
        if (out != c) {
            out.setStyle(c.getStyle().createShallowCopy());
        }
        for (ITextComponent sib : c.getSiblings()) {
            ITextComponent f = fix(sib);
            if (f != null) {
                out.appendSibling(f);
            }
        }
        return out;
    }
}
