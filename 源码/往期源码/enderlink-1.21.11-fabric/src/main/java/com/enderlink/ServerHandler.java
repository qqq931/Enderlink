package com.enderlink;

import java.util.UUID;

import com.enderlink.identity.Ids;
import com.enderlink.net.Net;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;

/** 客户端请求总入口，全部在服务端线程执行。 */
public final class ServerHandler {

    private ServerHandler() {
    }

    public static void handle(ServerPlayerEntity p, String action, NbtCompound d) {
        try {
            if ("hello".equals(action)) {
                Ids.put(p.getUuid(), d.getString("token", ""), d.getString("account", ""));
                SharedChests.syncTo(p);
            } else if ("sync".equals(action)) {
                SharedChests.syncTo(p);
            } else if ("open".equals(action)) {
                SharedChests.open(p, uuid(d, "owner"));
            } else if ("openOwn".equals(action)) {
                SharedChests.openOwn(p);
            } else if ("invite".equals(action)) {
                SharedChests.invite(p, d.getString("name", ""));
            } else if ("accept".equals(action)) {
                SharedChests.accept(p, uuid(d, "owner"), d.getString("name", ""));
            } else if ("reject".equals(action)) {
                SharedChests.reject(p, uuid(d, "owner"), d.getString("name", ""));
            } else if ("revoke".equals(action)) {
                SharedChests.revoke(p, d.getString("name", ""));
            } else if ("leave".equals(action)) {
                SharedChests.leave(p, uuid(d, "owner"), d.getString("name", ""));
            } else if ("ban".equals(action)) {
                SharedChests.ban(p, d.getString("name", ""), d.getString("item", ""));
            } else if ("unban".equals(action)) {
                SharedChests.unban(p, d.getString("name", ""), d.getString("item", ""));
            } else if ("trust".equals(action)) {
                SharedChests.trust(p, d.getString("name", ""));
            } else if ("import".equals(action)) {
                SharedChests.importVanilla(p);
            } else if ("config".equals(action)) {
                Config.toggle(d.getString("key", ""));
                SharedChests.syncTo(p);
            } else if ("identity".equals(action)) {
                NbtCompound tag = new NbtCompound();
                tag.putString("token", Ids.shortToken(Ids.token(p.getUuid())));
                tag.putString("account", p.getName().getString());
                tag.putBoolean("onlineMode", p.getEntityWorld().getServer().isOnlineMode());
                tag.putBoolean("suspect", false);
                Net.send(p, Net.IDENTITY, tag);
            } else if ("uiManage".equals(action)) {
                NbtCompound tag = new NbtCompound();
                tag.putString("screen", "manage");
                Net.send(p, Net.UI, tag);
            } else if ("uiConfig".equals(action)) {
                NbtCompound tag = new NbtCompound();
                tag.putString("screen", "config");
                Net.send(p, Net.UI, tag);
            }
        } catch (Exception e) {
            EnderLink.LOG.warn("处理请求失败 " + action + ": " + e);
        }
    }

    private static UUID uuid(NbtCompound d, String key) {
        try {
            return UUID.fromString(d.getString(key, ""));
        } catch (Exception e) {
            return new UUID(0L, 0L);
        }
    }
}
