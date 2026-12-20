package com.enderlink;

import java.util.UUID;

import com.enderlink.identity.Ids;
import com.enderlink.net.MsgS2C;
import com.enderlink.net.Net;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

/** 客户端请求总入口。所有动作都在服务端线程执行。 */
public final class ServerHandler {

    private ServerHandler() {
    }

    public static void handle(EntityPlayerMP p, String action, NBTTagCompound d) {
        try {
            switch (action) {
                case "hello":
                    Ids.put(p.getUniqueID(), d.getString("token"), d.getString("account"));
                    SharedChests.syncTo(p);
                    break;
                case "sync":
                    SharedChests.syncTo(p);
                    break;
                case "open":
                    SharedChests.open(p, uuid(d, "owner"), d.getString("name"));
                    break;
                case "openOwn":
                    SharedChests.openOwn(p);
                    break;
                case "openConfirm":
                    SharedChests.openConfirm(p, uuid(d, "owner"));
                    break;
                case "invite":
                    SharedChests.invite(p, d.getString("name"));
                    break;
                case "accept":
                    SharedChests.accept(p, uuid(d, "owner"), d.getString("name"));
                    break;
                case "reject":
                    SharedChests.reject(p, uuid(d, "owner"), d.getString("name"));
                    break;
                case "revoke":
                    SharedChests.revoke(p, d.getString("name"));
                    break;
                case "leave":
                    SharedChests.leave(p, uuid(d, "owner"), d.getString("name"));
                    break;
                case "ban":
                    SharedChests.ban(p, d.getString("name"), d.getString("item"));
                    break;
                case "unban":
                    SharedChests.unban(p, d.getString("name"), d.getString("item"));
                    break;
                case "trust":
                    SharedChests.trust(p, d.getString("name"));
                    break;
                case "import":
                    SharedChests.importVanilla(p);
                    break;
                case "config":
                    Config.toggle(d.getString("key"));
                    SharedChests.syncTo(p);
                    break;
                case "identity": {
                    NBTTagCompound tag = new NBTTagCompound();
                    tag.setString("token", Ids.shortToken(Ids.token(p.getUniqueID())));
                    tag.setString("account", p.getName());
                    tag.setBoolean("onlineMode", p.mcServer.isServerInOnlineMode());
                    Net.send(p, MsgS2C.IDENTITY, tag);
                    break;
                }
                case "uiManage":
                    sendUi(p, "manage");
                    break;
                case "uiConfig":
                    sendUi(p, "config");
                    break;
                case "uiList":
                    sendUi(p, "list");
                    break;
                case "uiHelp":
                    sendUi(p, "help");
                    break;
                default:
                    break;
            }
        } catch (Exception e) {
            System.err.println("[EnderLink] 处理请求失败 " + action + ": " + e);
            e.printStackTrace();
        }
    }

    private static void sendUi(EntityPlayerMP p, String screen) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("screen", screen);
        Net.send(p, MsgS2C.UI, tag);
    }

    private static UUID uuid(NBTTagCompound d, String key) {        try {
            return UUID.fromString(d.getString(key));
        } catch (Exception e) {
            return new UUID(0L, 0L);
        }
    }
}
