package com.enderlink;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;

/** 翻译入口。返回 ITextComponent，由客户端按自己的语言渲染。 */
public final class Lang {

    private Lang() {
    }

    public static ITextComponent t(String key, Object... args) {
        TextComponentTranslation c = new TextComponentTranslation(key, args);
        c.setStyle(new Style().setItalic(false));
        return c;
    }

    public static ITextComponent color(ITextComponent c, TextFormatting f) {
        c.getStyle().setColor(f);
        return c;
    }

    public static ITextComponent tip(String key, Object... args) {
        return color(t(key, args), TextFormatting.GRAY);
    }

    public static ITextComponent err(String key, Object... args) {
        return color(t(key, args), TextFormatting.RED);
    }

    public static ITextComponent ok(String key, Object... args) {
        return color(t(key, args), TextFormatting.GREEN);
    }
}
