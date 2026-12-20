package com.enderlink;

import java.util.UUID;

import com.enderlink.identity.Ids;
import com.enderlink.net.Net;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;

/** 客户端请求总入口，全部在服务端线程执行。 */
public final class ServerHandler {

    private ServerHandler() {
    }

    public static void handle(ServerPlayer p, String action, CompoundTag d) {
        try {
            if ("hello".equals(action)) {
                Ids.put(p.getUUID(), d.getStringOr("token", ""), d.getStringOr("account", ""));
                SharedChests.syncTo(p);
            } else if ("sync".equals(action)) {
                SharedChests.syncTo(p);
            } else if ("open".equals(action)) {
                SharedChests.open(p, uuid(d, "owner"));
            } else if ("chest".equals(action)) {
                SharedChests.pushChest(p);
            } else if ("openOwn".equals(action)) {
                SharedChests.openOwn(p);
            } else if ("invite".equals(action)) {
                SharedChests.invite(p, d.getStringOr("name", ""));
            } else if ("accept".equals(action)) {
                SharedChests.accept(p, uuid(d, "owner"), d.getStringOr("name", ""));
            } else if ("reject".equals(action)) {
                SharedChests.reject(p, uuid(d, "owner"), d.getStringOr("name", ""));
            } else if ("revoke".equals(action)) {
                SharedChests.revoke(p, d.getStringOr("name", ""));
            } else if ("leave".equals(action)) {
                SharedChests.leave(p, uuid(d, "owner"), d.getStringOr("name", ""));
            } else if ("ban".equals(action)) {
                SharedChests.ban(p, d.getStringOr("name", ""), d.getStringOr("item", ""));
            } else if ("unban".equals(action)) {
                SharedChests.unban(p, d.getStringOr("name", ""), d.getStringOr("item", ""));
            } else if ("trust".equals(action)) {
                SharedChests.trust(p, d.getStringOr("name", ""));
            } else if ("import".equals(action)) {
                SharedChests.importVanilla(p);
            } else if ("config".equals(action)) {
                Config.toggle(d.getStringOr("key", ""));
                SharedChests.syncTo(p);
            } else if ("identity".equals(action)) {
                CompoundTag tag = new CompoundTag();
                tag.putString("token", Ids.shortToken(Ids.token(p.getUUID())));
                tag.putString("account", p.getName().getString());
                tag.putBoolean("onlineMode", p.level().getServer().usesAuthentication());
                tag.putBoolean("suspect", false);
                Net.send(p, 4, tag);
            } else if ("uiManage".equals(action)) {
                CompoundTag tag = new CompoundTag();
                tag.putString("screen", "manage");
                Net.send(p, Net.S2C.UI, tag);
            } else if ("uiConfig".equals(action)) {
                CompoundTag tag = new CompoundTag();
                tag.putString("screen", "config");
                Net.send(p, Net.S2C.UI, tag);
            }
        } catch (Exception e) {
            EnderLink.LOG.warn("处理请求失败 " + action + ": " + e);
        }
    }

    private static UUID uuid(CompoundTag d, String key) {
        try {
            return UUID.fromString(d.getStringOr(key, ""));
        } catch (Exception e) {
            return new UUID(0L, 0L);
        }
    }
}
