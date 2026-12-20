package com.enderlink;

import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.LiteralText;
import net.minecraft.util.Formatting;
import net.minecraft.text.TranslatableText;

/** 统一文案入口：所有展示文字都走语言文件。 */
public final class Lang {

    private Lang() {
    }

    public static MutableText t(String key, Object... args) {
        return new TranslatableText(key, args);
    }

    public static String raw(String key) {
        return new TranslatableText(key).getString();
    }

    public static MutableText colored(Text base, Formatting color) {
        return base.copy().formatted(color);
    }

    public static MutableText ok(String key, Object... args) {
        return t(key, args).formatted(Formatting.GREEN);
    }

    public static MutableText err(String key, Object... args) {
        return t(key, args).formatted(Formatting.RED);
    }

    public static MutableText warn(String key, Object... args) {
        return t(key, args).formatted(Formatting.YELLOW);
    }

    public static MutableText tip(String key, Object... args) {
        return t(key, args).formatted(Formatting.GRAY);
    }

    public static MutableText accent(String key, Object... args) {
        return t(key, args).formatted(Formatting.AQUA);
    }

    public static MutableText plain(String text) {
        return new LiteralText(text);
    }
}
