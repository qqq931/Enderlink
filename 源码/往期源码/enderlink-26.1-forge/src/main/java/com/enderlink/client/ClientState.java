package com.enderlink.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.enderlink.net.Net;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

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

    public static void handle(int type, CompoundTag data) {
        if (type == Net.S2C.SYNC) {
            applySync(data);
        } else if (type == Net.S2C.BLOCKED) {
            blockedItem = data.getStringOr("item", "");
            blockedAt = System.currentTimeMillis();
            ElUi.playBlip();
        } else if (type == Net.S2C.CHEST) {
            applyChest(data);
        } else if (type == Net.S2C.UI) {
            String screen = data.getStringOr("screen", "");
            if ("config".equals(screen)) {
                Minecraft.getInstance().setScreen(new ScreenConfig(null));
            } else {
                Minecraft.getInstance().setScreen(new ScreenManage(null));
            }
        } else if (type == 4 || type == 6) {
            identityToken = data.getStringOr("token", "");
            identityAccount = data.getStringOr("account", "");
            identitySuspect = data.getBooleanOr("suspect", false);
        }
    }

    public static void applySync(CompoundTag root) {
        CompoundTag own = root.getCompoundOrEmpty("own");
        used = own.getIntOr("used", 0);
        total = own.getIntOr("total", 0);
        if (total <= 0) {
            total = 27;
        }
        members.clear();
        ListTag list = own.getListOrEmpty("members");
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompoundOrEmpty(i);
            Member m = new Member();
            m.uuid = tag.getStringOr("uuid", "");
            m.name = tag.getStringOr("name", "");
            m.accepted = tag.getBooleanOr("accepted", false);
            m.suspect = tag.getBooleanOr("suspect", false);
            m.bans = tag.getIntOr("bans", 0);
            ListTag bans = tag.getListOrEmpty("list");
            for (int j = 0; j < bans.size(); j++) {
                m.items.add(bans.getCompoundOrEmpty(j).getStringOr("id", ""));
            }
            members.add(m);
        }
        shared.clear();
        ListTag sh = root.getListOrEmpty("shared");
        for (int i = 0; i < sh.size(); i++) {
            CompoundTag tag = sh.getCompoundOrEmpty(i);
            Shared s = new Shared();
            s.owner = tag.getStringOr("owner", "");
            s.name = tag.getStringOr("name", "");
            s.used = tag.getIntOr("used", 0);
            s.suspect = tag.getBooleanOr("suspect", false);
            shared.add(s);
        }
        config.clear();
        CompoundTag cfg = root.getCompoundOrEmpty("config");
        for (String k : cfg.keySet()) {
            config.put(k, cfg.getStringOr(k, ""));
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

    /** 用服务端推来的 27 格覆盖当前打开的共享箱（客户端本地显示层）。 */
    public static void applyChest(CompoundTag data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        net.minecraft.world.inventory.AbstractContainerMenu menu = mc.player.containerMenu;
        if (!(menu instanceof com.enderlink.ContainerEnderLink)) {
            return;
        }
        net.minecraft.world.item.ItemStack[] items = com.enderlink.data.ChestBackup.readItems(
                data, "items", mc.level.registryAccess(), 27);
        for (int i = 0; i < 27 && i < menu.slots.size(); i++) {
            menu.getSlot(i).set(items[i]);
        }
    }

    public static void requestChest() {
        Net.action("chest", new CompoundTag());
    }

    public static void requestSync() {
        Net.action("sync", new CompoundTag());
    }

    public static void requestOpen(UUID owner) {
        CompoundTag d = new CompoundTag();
        d.putString("owner", owner.toString());
        Net.action("open", d);
    }
}
