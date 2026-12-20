package com.enderlink.client;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;

/**
 * 界面用的翻译器。
 *
 * 1.12 的 I18n 依赖客户端的 Locale 表，一旦模组的 .lang 没被资源管理器收进来，
 * 就会把键名原样吐出来（截图里满屏 el.*）。所以这里不再赌 I18n：
 * 直接从自己的 jar 里读 assets/enderlink/lang/<语言>.lang，
 * 读不到再退回 I18n，最后才显示键名。语言切换会在下一帧自动跟着变。
 */
public final class Tr {

    private static final Logger LOG = LogManager.getLogger("EnderLink");

    private static final Map<String, String> DICT = new HashMap<String, String>();
    private static String code = "";
    private static boolean logged;

    private Tr() {
    }

    public static String s(String key, Object... args) {
        String v = dict().get(key);
        if (v == null) {
            v = I18n.hasKey(key) ? I18n.format(key) : null;
        }
        if (v == null) {
            return key;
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

    /** 当前语言文件里的原始文本，找不到返回 null（用于判断是否命中）。 */
    public static String raw(String key) {
        return dict().get(key);
    }

    private static Map<String, String> dict() {
        String now = currentCode();
        if (!now.equals(code)) {
            code = now;
            DICT.clear();
            int n = load(now, false);
            if (!"en_us".equals(now)) {
                n += load("en_us", true);
            }
            if (!logged) {
                logged = true;
                LOG.info("[EnderLink] 语言={} 自建词条={} 原版I18n可用={}", now, n,
                        I18n.hasKey("el.ui.config.title"));
            }
        }
        return DICT;
    }

    private static String currentCode() {
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null && mc.getLanguageManager() != null
                    && mc.getLanguageManager().getCurrentLanguage() != null) {
                return mc.getLanguageManager().getCurrentLanguage().getLanguageCode();
            }
        } catch (Throwable ignored) {
        }
        return "en_us";
    }

    /** onlyMissing=true 时不覆盖已有键（en_us 兜底用）。返回读到的条数。 */
    private static int load(String lang, boolean onlyMissing) {
        InputStream in = null;
        try {
            in = Tr.class.getResourceAsStream("/assets/enderlink/lang/" + lang + ".lang");
            if (in == null) {
                return 0;
            }
            BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            int n = 0;
            while ((line = br.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String k = line.substring(0, eq).trim();
                String val = line.substring(eq + 1);
                if (onlyMissing && DICT.containsKey(k)) {
                    continue;
                }
                DICT.put(k, val);
                n++;
            }
            br.close();
            return n;
        } catch (Throwable t) {
            LOG.warn("[EnderLink] 读取语言文件失败: " + lang, t);
            return 0;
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
