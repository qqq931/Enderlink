package com.enderlink;

import net.minecraft.util.text.IFormattableTextComponent;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;

/** 统一文案入口：所有展示文字都走语言文件。 */
public final class Lang {

    private Lang() {
    }

    public static IFormattableTextComponent t(String key, Object... args) {
        return new TranslationTextComponent(key, args);
    }

    public static String raw(String key) {
        return new TranslationTextComponent(key).getString();
    }

    public static IFormattableTextComponent colored(ITextComponent base, TextFormatting color) {
        return base.copy().withStyle(color);
    }

    public static IFormattableTextComponent ok(String key, Object... args) {
        return t(key, args).withStyle(TextFormatting.GREEN);
    }

    public static IFormattableTextComponent err(String key, Object... args) {
        return t(key, args).withStyle(TextFormatting.RED);
    }

    public static IFormattableTextComponent warn(String key, Object... args) {
        return t(key, args).withStyle(TextFormatting.YELLOW);
    }

    public static IFormattableTextComponent tip(String key, Object... args) {
        return t(key, args).withStyle(TextFormatting.GRAY);
    }

    public static IFormattableTextComponent accent(String key, Object... args) {
        return t(key, args).withStyle(TextFormatting.AQUA);
    }

    public static IFormattableTextComponent plain(String text) {
        return new StringTextComponent(text);
    }
}
