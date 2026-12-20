package com.enderlink.data;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

/** 一条共享关系：被共享者、是否已接受、禁取清单、设备凭证绑定。 */
public class ShareEntry {

    public UUID viewer;
    public String name;
    public boolean accepted;
    public long invitedAt;
    public final Set<String> banned = new HashSet<>();

    /** 首次接受时绑定的设备凭证（sha256 前 32 位）。 */
    public String boundToken;
    /** 检测到凭证不符时，对方提交的新凭证，等待主人批准。 */
    public String pendingToken;
    public long pendingAt;
    /** 仅运行时使用：本次登录凭证与绑定不符。 */
    public boolean suspect;

    public ShareEntry(UUID viewer, String name) {
        this.viewer = viewer;
        this.name = name;
    }

    public boolean isBanned(String itemKey) {
        return itemKey != null && banned.contains(itemKey);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Viewer", viewer.toString());
        tag.setString("Name", name == null ? "" : name);
        tag.setBoolean("Accepted", accepted);
        tag.setLong("InvitedAt", invitedAt);
        NBTTagList ban = new NBTTagList();
        for (String s : banned) {
            ban.appendTag(new NBTTagString(s));
        }
        tag.setTag("Banned", ban);
        if (boundToken != null) {
            tag.setString("BoundToken", boundToken);
        }
        if (pendingToken != null) {
            tag.setString("PendingToken", pendingToken);
            tag.setLong("PendingAt", pendingAt);
        }
        return tag;
    }

    public static ShareEntry read(NBTTagCompound tag) {
        UUID viewer;
        try {
            viewer = UUID.fromString(tag.getString("Viewer"));
        } catch (Exception e) {
            return null;
        }
        ShareEntry e = new ShareEntry(viewer, tag.getString("Name"));
        e.accepted = tag.getBoolean("Accepted");
        e.invitedAt = tag.getLong("InvitedAt");
        NBTTagList ban = tag.getTagList("Banned", 8);
        for (int i = 0; i < ban.tagCount(); i++) {
            e.banned.add(ban.getStringTagAt(i));
        }
        if (tag.hasKey("BoundToken")) {
            e.boundToken = tag.getString("BoundToken");
        }
        if (tag.hasKey("PendingToken")) {
            e.pendingToken = tag.getString("PendingToken");
            e.pendingAt = tag.getLong("PendingAt");
        }
        return e;
    }
}
