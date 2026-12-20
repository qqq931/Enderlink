package com.enderlink.identity;

import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** 机器指纹 + 凭证派生。与新版同一套公式：sha256(secret|machine|账号小写) 取前 32 位。 */
public final class Machine {

    private Machine() {
    }

    public static String raw(String installId) {
        String host = "";
        try {
            host = InetAddress.getLocalHost().getHostName();
        } catch (Exception ignored) {
        }
        return System.getProperty("os.name", "") + '|'
                + System.getProperty("os.version", "") + '|'
                + System.getProperty("os.arch", "") + '|'
                + System.getProperty("user.name", "") + '|'
                + Runtime.getRuntime().availableProcessors() + '|'
                + host + '|' + (installId == null ? "" : installId);
    }

    public static String derive(String secret, String machineRaw, String account) {
        String src = secret + '|' + machineRaw + '|' + (account == null ? "" : account.toLowerCase());
        return sha256(src).substring(0, 32);
    }

    public static String sha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] out = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : out) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (Exception e) {
            return "0000000000000000";
        }
    }
}
