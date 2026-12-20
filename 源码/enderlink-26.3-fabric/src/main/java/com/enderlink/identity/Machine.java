package com.enderlink.identity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Properties;

import com.enderlink.EnderLink;

/** 身份密钥与机器指纹。凭证 = sha256(密钥|机器指纹|小写账号名) 前 32 位。 */
public final class Machine {

    private static String secret = "";
    private static String fingerprint = "";

    private Machine() {
    }

    public static void load() {
        try {
            File dir = new File("config");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File f = new File(dir, "enderlink-identity.properties");
            Properties p = new Properties();
            if (f.exists()) {
                FileInputStream in = new FileInputStream(f);
                try {
                    p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
                } finally {
                    in.close();
                }
            }
            secret = p.getProperty("secret", "");
            if (secret.isEmpty()) {
                secret = sha256(System.nanoTime() + "-" + Math.random() + "-" + hostName()).substring(0, 48);
                p.setProperty("secret", secret);
                FileOutputStream out = new FileOutputStream(f);
                try {
                    p.store(new OutputStreamWriter(out, StandardCharsets.UTF_8), "EnderLink identity");
                } finally {
                    out.close();
                }
            }
            fingerprint = raw();
        } catch (Exception e) {
            EnderLink.LOG.warn("身份初始化失败: " + e);
            secret = "fallback-secret";
            fingerprint = "fallback-machine";
        }
    }

    private static String hostName() {
        String h = System.getenv("COMPUTERNAME");
        if (h == null || h.isEmpty()) {
            h = System.getenv("HOSTNAME");
        }
        return h == null ? "unknown" : h;
    }

    private static String userName() {
        String u = System.getProperty("user.name");
        return u == null ? "unknown" : u;
    }

    private static String raw() {
        return hostName() + "|" + userName() + "|" + System.getProperty("os.name") + "|"
                + Runtime.getRuntime().availableProcessors();
    }

    public static String fingerprint() {
        return fingerprint;
    }

    public static String derive(String account) {
        String name = account == null ? "" : account.toLowerCase();
        return sha256(secret + "|" + fingerprint + "|" + name).substring(0, 32);
    }

    public static String sha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(text.hashCode());
        }
    }
}
