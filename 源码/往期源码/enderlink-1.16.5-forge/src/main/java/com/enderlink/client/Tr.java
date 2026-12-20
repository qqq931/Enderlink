package com.enderlink.client;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.Minecraft;
import net.minecraft.util.text.TranslationTextComponent;

/**
 * 界面文案解析：直接从自己的 jar 读 lang json，
 * 不依赖客户端的语言表是否把我们的键收进来（1.12 就栽过这个）。
 */
public final class Tr {

    private static final Map<String, String> DICT = new HashMap<String, String>();
    private static String code = "";
    private static boolean loaded;

    private Tr() {
    }

    public static String s(String key, Object... args) {
        String v = dict().get(key);
        if (v == null) {
            v = new TranslationTextComponent(key).getString();
            if (v.equals(key)) {
                return key;
            }
        }
        if (args == null || args.length == 0) {
            return v;
        }
        try {
            return String.format(v, args);
        } catch (RuntimeException e) {
            return v;
        }
    }

    private static Map<String, String> dict() {
        String now = currentCode();
        if (!loaded || !now.equals(code)) {
            code = now;
            DICT.clear();
            load(now, false);
            if (!"en_us".equals(now)) {
                load("en_us", true);
            }
            loaded = true;
        }
        return DICT;
    }

    private static String currentCode() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getLanguageManager() != null
                    && mc.getLanguageManager().getSelected() != null) {
                return mc.getLanguageManager().getSelected().getCode();
            }
        } catch (Throwable ignored) {
        }
        return "en_us";
    }

    private static void load(String lang, boolean onlyMissing) {
        InputStream in = null;
        try {
            in = Tr.class.getResourceAsStream("/assets/enderlink/lang/" + lang + ".json");
            if (in == null) {
                return;
            }
            JsonObject obj = new JsonParser().parse(
                    new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : obj.entrySet()) {
                if (onlyMissing && DICT.containsKey(e.getKey())) {
                    continue;
                }
                DICT.put(e.getKey(), e.getValue().getAsString());
            }
        } catch (Throwable ignored) {
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
        }
    }
}
