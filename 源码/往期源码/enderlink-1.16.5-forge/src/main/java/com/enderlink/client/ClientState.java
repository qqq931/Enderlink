package com.enderlink.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.enderlink.net.Net;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraftforge.common.util.Constants;

/** 客户端缓存的服务端状态。 */
public final class ClientState {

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

    private ClientState() {
    }

    public static void handle(int type, CompoundNBT data) {
        if (type == Net.S2C.SYNC) {
            applySync(data);
        } else if (type == Net.S2C.BLOCKED) {
            blockedItem = data.getString("item");
            blockedAt = System.currentTimeMillis();
            ElUi.playBlip();
        } else if (type == Net.S2C.UI) {
            String screen = data.getString("screen");
            if ("config".equals(screen)) {
                Minecraft.getInstance().setScreen(new ScreenConfig(null));
            } else {
                Minecraft.getInstance().setScreen(new ScreenManage(null));
            }
        } else if (type == 4 || type == 6) {
            identityToken = data.getString("token");
            identityAccount = data.getString("account");
            identitySuspect = data.getBoolean("suspect");
        }
    }

    public static void applySync(CompoundNBT root) {
        CompoundNBT own = root.getCompound("own");
        used = own.getInt("used");
        total = own.getInt("total");
        if (total <= 0) {
            total = 27;
        }
        members.clear();
        ListNBT list = own.getList("members", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundNBT tag = list.getCompound(i);
            Member m = new Member();
            m.uuid = tag.getString("uuid");
            m.name = tag.getString("name");
            m.accepted = tag.getBoolean("accepted");
            m.suspect = tag.getBoolean("suspect");
            m.bans = tag.getInt("bans");
            ListNBT bans = tag.getList("list", Constants.NBT.TAG_COMPOUND);
            for (int j = 0; j < bans.size(); j++) {
                m.items.add(bans.getCompound(j).getString("id"));
            }
            members.add(m);
        }
        shared.clear();
        ListNBT sh = root.getList("shared", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < sh.size(); i++) {
            CompoundNBT tag = sh.getCompound(i);
            Shared s = new Shared();
            s.owner = tag.getString("owner");
            s.name = tag.getString("name");
            s.used = tag.getInt("used");
            s.suspect = tag.getBoolean("suspect");
            shared.add(s);
        }
        config.clear();
        CompoundNBT cfg = root.getCompound("config");
        for (String k : cfg.getAllKeys()) {
            config.put(k, cfg.getString(k));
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
        Net.action("sync", new CompoundNBT());
    }

    public static void requestOpen(UUID owner) {
        CompoundNBT d = new CompoundNBT();
        d.putString("owner", owner.toString());
        Net.action("open", d);
    }
}
