package com.enderlink;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/** 简单的键值配置：每项开关都能被指令与界面控制。 */
public final class Config {

    public static final String[] ALL = new String[]{
            "shareEnabled", "banEnabled", "hudEnabled", "hudDuration", "requireIdentity", "notifyJoin"
    };

    private static final Map<String, String> VALUES = new LinkedHashMap<String, String>();
    private static File file;

    static {
        VALUES.put("shareEnabled", "true");
        VALUES.put("banEnabled", "true");
        VALUES.put("hudEnabled", "true");
        VALUES.put("hudDuration", "24");
        VALUES.put("requireIdentity", "true");
        VALUES.put("notifyJoin", "true");
    }

    private Config() {
    }

    public static void load() {
        file = new File(new File("config"), "enderlink.properties");
        try {
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }
            if (!file.exists()) {
                save();
                return;
            }
            Properties p = new Properties();
            FileInputStream in = new FileInputStream(file);
            try {
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            } finally {
                in.close();
            }
            for (String k : ALL) {
                String v = p.getProperty(k);
                if (v != null && !v.trim().isEmpty()) {
                    VALUES.put(k, v.trim());
                }
            }
        } catch (Exception e) {
            EnderLink.LOG.warn("配置读取失败: " + e);
        }
    }

    public static void save() {
        try {
            Properties p = new Properties();
            for (Map.Entry<String, String> e : VALUES.entrySet()) {
                p.setProperty(e.getKey(), e.getValue());
            }
            FileOutputStream out = new FileOutputStream(file);
            try {
                p.store(new OutputStreamWriter(out, StandardCharsets.UTF_8), "EnderLink config");
            } finally {
                out.close();
            }
        } catch (Exception e) {
            EnderLink.LOG.warn("配置保存失败: " + e);
        }
    }

    public static boolean bool(String key) {
        return "true".equalsIgnoreCase(VALUES.get(key));
    }

    public static int number(String key) {
        try {
            return Integer.parseInt(VALUES.get(key));
        } catch (Exception e) {
            return 0;
        }
    }

    public static String get(String key) {
        return VALUES.containsKey(key) ? VALUES.get(key) : "";
    }

    public static boolean valid(String key) {
        for (String k : ALL) {
            if (k.equals(key)) {
                return true;
            }
        }
        return false;
    }

    /** 切换布尔项，数字项按 0/1 轮换；返回切换后的值。 */
    public static String toggle(String key) {
        if (!valid(key)) {
            return "";
        }
        String cur = VALUES.get(key);
        String next;
        if ("true".equalsIgnoreCase(cur) || "false".equalsIgnoreCase(cur)) {
            next = "true".equalsIgnoreCase(cur) ? "false" : "true";
        } else {
            next = "0".equals(cur) ? "1" : "0";
        }
        VALUES.put(key, next);
        save();
        return next;
    }

    public static void set(String key, String value) {
        if (!valid(key)) {
            return;
        }
        VALUES.put(key, value);
        save();
    }
}
