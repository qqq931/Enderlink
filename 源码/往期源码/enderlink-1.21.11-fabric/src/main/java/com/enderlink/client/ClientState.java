package com.enderlink.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.enderlink.net.Net;

import net.minecraft.client.MinecraftClient;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

/** 客户端缓存的服务端状态。 */
public final class ClientState {

    /** 开箱请求的服务端回话：界面据此知道这是谁的箱子。 */
    public static final class Pending {
        public UUID owner = new UUID(0L, 0L);
        public String name = "";
        public boolean own;
    }

    public static final class Member {
        public String uuid = "";
        public String name = "";
        public boolean accepted;
        public boolean suspect;
        public int bans;
        public final List<String> items = new ArrayList<String>();
    }

    public static final class Shared {
        public String owner = "";
        public String name = "";
        public int used;
        public boolean suspect;
    }

    public static int used;
    public static int total = 27;
    public static final List<Member> members = new ArrayList<Member>();
    public static final List<Shared> shared = new ArrayList<Shared>();
    public static final Map<String, String> config = new LinkedHashMap<String, String>();
    public static String blockedItem = "";
    public static long blockedAt;
    public static String identityToken = "";
    public static String identityAccount = "";
    public static boolean identitySuspect;
    public static Pending pending;

    private ClientState() {
    }

    public static void handle(int type, NbtCompound data) {
        if (type == Net.SYNC) {
            applySync(data);
        } else if (type == Net.BLOCKED) {
            blockedItem = data.getString("item", "");
            blockedAt = System.currentTimeMillis();
            ElUi.blip();
        } else if (type == Net.OPEN) {
            Pending p = new Pending();
            try {
                p.owner = UUID.fromString(data.getString("owner", ""));
            } catch (Exception ignored) {
            }
            p.name = data.getString("name", "");
            p.own = data.getBoolean("own", false);
            pending = p;
        } else if (type == Net.UI) {
            String screen = data.getString("screen", "");
            if ("config".equals(screen)) {
                MinecraftClient.getInstance().setScreen(new ScreenConfig(null));
            } else {
                MinecraftClient.getInstance().setScreen(new ScreenManage(null));
            }
        } else if (type == Net.IDENTITY) {
            identityToken = data.getString("token", "");
            identityAccount = data.getString("account", "");
            identitySuspect = data.getBoolean("suspect", false);
        }
    }

    public static void applySync(NbtCompound root) {
        NbtCompound own = root.getCompoundOrEmpty("own");
        used = own.getInt("used", 0);
        total = own.getInt("total", 0);
        if (total <= 0) {
            total = 27;
        }
        members.clear();
        NbtList list = own.getListOrEmpty("members");
        for (int i = 0; i < list.size(); i++) {
            NbtCompound tag = list.getCompoundOrEmpty(i);
            Member m = new Member();
            m.uuid = tag.getString("uuid", "");
            m.name = tag.getString("name", "");
            m.accepted = tag.getBoolean("accepted", false);
            m.suspect = tag.getBoolean("suspect", false);
            m.bans = tag.getInt("bans", 0);
            NbtList bans = tag.getListOrEmpty("list");
            for (int j = 0; j < bans.size(); j++) {
                m.items.add(bans.getCompoundOrEmpty(j).getString("id", ""));
            }
            members.add(m);
        }
        shared.clear();
        NbtList sh = root.getListOrEmpty("shared");
        for (int i = 0; i < sh.size(); i++) {
            NbtCompound tag = sh.getCompoundOrEmpty(i);
            Shared s = new Shared();
            s.owner = tag.getString("owner", "");
            s.name = tag.getString("name", "");
            s.used = tag.getInt("used", 0);
            s.suspect = tag.getBoolean("suspect", false);
            shared.add(s);
        }
        config.clear();
        NbtCompound cfg = root.getCompoundOrEmpty("config");
        for (String k : cfg.getKeys()) {
            config.put(k, cfg.getString(k, ""));
        }
    }

    public static Member member(String name) {
        for (Member m : members) {
            if (m.name.equalsIgnoreCase(name)) {
                return m;
            }
        }
        return null;
    }

    public static Shared sharedBy(String name) {
        for (Shared s : shared) {
            if (s.name.equalsIgnoreCase(name)) {
                return s;
            }
        }
        return null;
    }

    public static void requestSync() {
        Net.action("sync", new NbtCompound());
    }

    public static void requestOpen(UUID owner) {
        NbtCompound d = new NbtCompound();
        d.putString("owner", owner.toString());
        Net.action("open", d);
    }

    public static void requestOpenOwn() {
        Net.action("openOwn", new NbtCompound());
    }
}
