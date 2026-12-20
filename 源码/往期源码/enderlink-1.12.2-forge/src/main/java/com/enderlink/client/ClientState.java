package com.enderlink.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.enderlink.ConfigKeys;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/** 客户端侧状态缓存，所有界面都从这里取数据。 */
public final class ClientState {

    public static class Share {
        public String owner = "";
        public String name = "";
        public int banned;
        public boolean suspect;
        public boolean pending;
        public boolean accepted;
        public boolean bound;
        public boolean online;
        public final Set<String> bannedKeys = new HashSet<>();
    }

    public static final List<Share> RECEIVED = new ArrayList<>();
    public static final List<Share> INVITES = new ArrayList<>();
    public static final List<Share> MINE = new ArrayList<>();
    public static final Map<String, Boolean> CONFIG = new LinkedHashMap<>();

    public static String ownName = "";
    public static int ownUsed = 0;
    public static String tokenShort = "";

    public static UUID openOwner;
    public static String openName = "";
    public static boolean openOwn = true;
    public static boolean openCanPut = true;
    public static final Set<String> openBanned = new HashSet<>();

    private ClientState() {
    }

    public static void applySync(NBTTagCompound tag) {
        NBTTagCompound own = tag.getCompoundTag("own");
        ownName = own.getString("name");
        ownUsed = own.getInteger("used");
        RECEIVED.clear();
        INVITES.clear();
        MINE.clear();
        for (int i = 0; i < tag.getTagList("received", 10).tagCount(); i++) {
            RECEIVED.add(readShare(tag.getTagList("received", 10).getCompoundTagAt(i), true));
        }
        for (int i = 0; i < tag.getTagList("invites", 10).tagCount(); i++) {
            INVITES.add(readShare(tag.getTagList("invites", 10).getCompoundTagAt(i), false));
        }
        for (int i = 0; i < tag.getTagList("mine", 10).tagCount(); i++) {
            MINE.add(readShare(tag.getTagList("mine", 10).getCompoundTagAt(i), true));
        }
        CONFIG.clear();
        NBTTagCompound cfg = tag.getCompoundTag("config");
        for (String key : ConfigKeys.ALL) {
            CONFIG.put(key, cfg.getBoolean(key));
        }
        tokenShort = tag.getString("token");
    }

    private static Share readShare(NBTTagCompound t, boolean acceptedField) {
        Share s = new Share();
        s.owner = t.getString("owner");
        s.name = t.getString("name");
        s.banned = t.getInteger("banned");
        s.suspect = t.getBoolean("suspect");
        s.pending = t.getBoolean("pending");
        s.accepted = t.getBoolean("accepted");
        s.bound = t.getBoolean("bound");
        s.online = t.getBoolean("online");
        NBTTagList keys = t.getTagList("bannedKeys", 8);
        for (int i = 0; i < keys.tagCount(); i++) {
            s.bannedKeys.add(keys.getStringTagAt(i));
        }
        return s;
    }

    public static void applyOpen(NBTTagCompound t) {
        try {
            openOwner = UUID.fromString(t.getString("owner"));
        } catch (Exception e) {
            openOwner = null;
        }
        openName = t.getString("name");
        openOwn = t.getBoolean("own");
        openCanPut = t.getBoolean("canPut");
        openBanned.clear();
        NBTTagList banned = t.getTagList("banned", 8);
        for (int i = 0; i < banned.tagCount(); i++) {
            openBanned.add(banned.getStringTagAt(i));
        }
    }

    public static boolean hasPendingOpen() {
        return openOwner != null;
    }
}
