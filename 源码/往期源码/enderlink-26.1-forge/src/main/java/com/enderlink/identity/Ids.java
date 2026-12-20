package com.enderlink.identity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 在线玩家上报的凭证缓存（只在服务端内存里）。 */
public final class Ids {

    private static final Map<UUID, String> TOKENS = new HashMap<UUID, String>();
    private static final Map<UUID, String> ACCOUNTS = new HashMap<UUID, String>();

    private Ids() {
    }

    public static void put(UUID uuid, String token, String account) {
        if (uuid == null) {
            return;
        }
        TOKENS.put(uuid, token == null ? "" : token);
        if (account != null && !account.isEmpty()) {
            ACCOUNTS.put(uuid, account);
        }
    }

    public static String token(UUID uuid) {
        String t = TOKENS.get(uuid);
        return t == null ? "" : t;
    }

    public static String account(UUID uuid) {
        String a = ACCOUNTS.get(uuid);
        return a == null ? "" : a;
    }

    public static String shortToken(String token) {
        if (token == null || token.isEmpty()) {
            return "";
        }
        return token.length() <= 8 ? token : token.substring(0, 8);
    }
}
