package com.enderlink.identity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 服务端内存中的凭证表：玩家 UUID -> 本次登录上报的设备凭证。 */
public final class Ids {

    public static final Map<UUID, String> TOKENS = new ConcurrentHashMap<>();
    public static final Map<UUID, String> ACCOUNTS = new ConcurrentHashMap<>();

    private Ids() {
    }

    public static void put(UUID id, String token, String account) {
        if (token != null && !token.isEmpty()) {
            TOKENS.put(id, token);
        }
        if (account != null) {
            ACCOUNTS.put(id, account);
        }
    }

    public static void clear(UUID id) {
        TOKENS.remove(id);
        ACCOUNTS.remove(id);
    }

    public static String token(UUID id) {
        return TOKENS.get(id);
    }

    public static String shortToken(String token) {
        if (token == null || token.length() < 8) {
            return "";
        }
        return token.substring(0, 8);
    }
}
