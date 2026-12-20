package com.enderlink;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TranslatableComponent;

/** 统一文案入口：所有展示文字都走语言文件。 */
public final class Lang {

    private Lang() {
    }

    public static MutableComponent t(String key, Object... args) {
        return new TranslatableComponent(key, args);
    }

    public static String raw(String key) {
        return new TranslatableComponent(key).getString();
    }

    public static MutableComponent colored(Component base, ChatFormatting color) {
        return base.copy().withStyle(color);
    }

    public static MutableComponent ok(String key, Object... args) {
        return t(key, args).withStyle(ChatFormatting.GREEN);
    }

    public static MutableComponent err(String key, Object... args) {
        return t(key, args).withStyle(ChatFormatting.RED);
    }

    public static MutableComponent warn(String key, Object... args) {
        return t(key, args).withStyle(ChatFormatting.YELLOW);
    }

    public static MutableComponent tip(String key, Object... args) {
        return t(key, args).withStyle(ChatFormatting.GRAY);
    }

    public static MutableComponent accent(String key, Object... args) {
        return t(key, args).withStyle(ChatFormatting.AQUA);
    }

    public static MutableComponent plain(String text) {
        return new TextComponent(text);
    }
}
