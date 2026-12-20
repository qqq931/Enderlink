package com.enderlink.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import net.minecraft.world.PersistentStateType;
import net.minecraft.world.World;
import net.minecraft.server.world.ServerWorld;

/** 存档：所有共享箱的内容与权限都在这里。 */
public class EnderLinkData extends PersistentState {

    public static final String NAME = "enderlink";

    /** 1.21.11 起存档统一由 Codec 编解码，这里仍以 NBT 为外壳，物品走 ElNbt 里的注册表序列化。 */
    private static final Codec<EnderLinkData> CODEC =
            NbtCompound.CODEC.xmap(EnderLinkData::new, EnderLinkData::asCompound);

    private static final PersistentStateType<EnderLinkData> TYPE =
            new PersistentStateType<EnderLinkData>(NAME, EnderLinkData::new, CODEC, null);

    public final Map<UUID, Chest> chests = new HashMap<UUID, Chest>();

    public EnderLinkData() {
    }

    public EnderLinkData(NbtCompound nbt) {
        load(nbt);
    }

    public static EnderLinkData get(net.minecraft.server.MinecraftServer server) {
        ElNbt.bind(server);
        ServerWorld world = server.getOverworld();
        PersistentStateManager storage = world.getPersistentStateManager();
        return storage.getOrCreate(TYPE);
    }

    /** 兼容旧调用：把存档标记为需要写盘。 */
    public void setChanged() {
        markDirty();
    }

    public Chest chest(UUID owner) {
        Chest c = chests.get(owner);
        if (c == null) {
            c = new Chest();
            c.owner = this;
            chests.put(owner, c);
        }
        return c;
    }

    public Chest find(UUID owner) {
        return chests.get(owner);
    }

    public void load(NbtCompound nbt) {
        chests.clear();
        NbtList list = nbt.getListOrEmpty("chests");
        for (int i = 0; i < list.size(); i++) {
            NbtCompound tag = list.getCompoundOrEmpty(i);
            try {
                UUID owner = UUID.fromString(tag.getString("owner", ""));
                Chest c = Chest.read(tag);
                c.owner = this;
                chests.put(owner, c);
            } catch (Exception ignored) {
            }
        }
    }

    /** 整个存档写成 compound，交给 Codec 落盘。 */
    public NbtCompound asCompound() {
        NbtCompound nbt = new NbtCompound();
        NbtList list = new NbtList();
        for (Map.Entry<UUID, Chest> e : chests.entrySet()) {
            NbtCompound tag = e.getValue().write();
            tag.putString("owner", e.getKey().toString());
            list.add(tag);
        }
        nbt.put("chests", list);
        return nbt;
    }

    /** 一个共享箱：27 格内容 + 成员与禁取规则。 */
    public static class Chest {

        /** 指回存档，改动时把整个存档标记为需要写盘。 */
        public EnderLinkData owner;

        public final ItemStack[] slots = new ItemStack[27];
        public final Map<UUID, Share> shares = new HashMap<UUID, Share>();
        public long touched;

        public Chest() {
            for (int i = 0; i < slots.length; i++) {
                slots[i] = ItemStack.EMPTY;
            }
        }

        public Share share(UUID player) {
            Share s = shares.get(player);
            if (s == null) {
                s = new Share();
                shares.put(player, s);
            }
            return s;
        }

        public int usedStacks() {
            int n = 0;
            for (ItemStack s : slots) {
                if (!s.isEmpty()) {
                    n++;
                }
            }
            return n;
        }

        public int freeSlots() {
            return slots.length - usedStacks();
        }

        /** 尝试放入，返回没放进去的数量。 */
        public int insert(ItemStack stack) {
            if (stack.isEmpty()) {
                return 0;
            }
            int left = stack.getCount();
            int max = Math.min(stack.getMaxCount(), 64);
            for (int i = 0; i < slots.length && left > 0; i++) {
                ItemStack cur = slots[i];
                if (!cur.isEmpty() && ItemStack.areEqual(cur, stack)) {
                    int room = Math.min(max, cur.getMaxCount()) - cur.getCount();
                    if (room > 0) {
                        int move = Math.min(room, left);
                        cur.setCount(cur.getCount() + move);
                        left -= move;
                    }
                }
            }
            for (int i = 0; i < slots.length && left > 0; i++) {
                if (slots[i].isEmpty()) {
                    int move = Math.min(max, left);
                    ItemStack copy = stack.copy();
                    copy.setCount(move);
                    slots[i] = copy;
                    left -= move;
                }
            }
            if (left != stack.getCount()) {
                markChanged();
            }
            return left;
        }

        public void markChanged() {
            touched = System.currentTimeMillis();
            if (owner != null) {
                owner.markDirty();
            }
        }

        public NbtCompound write() {
            NbtCompound tag = new NbtCompound();
            NbtList items = new NbtList();
            for (int i = 0; i < slots.length; i++) {
                if (!slots[i].isEmpty()) {
                    NbtCompound it = ElNbt.encode(slots[i]);
                    if (it.isEmpty()) {
                        continue;
                    }
                    it.putByte("slot", (byte) i);
                    items.add(it);
                }
            }
            tag.put("items", items);
            NbtList members = new NbtList();
            for (Map.Entry<UUID, Share> e : shares.entrySet()) {
                NbtCompound m = e.getValue().write();
                m.putString("uuid", e.getKey().toString());
                members.add(m);
            }
            tag.put("shares", members);
            return tag;
        }

        public static Chest read(NbtCompound tag) {
            Chest c = new Chest();
            NbtList items = tag.getListOrEmpty("items");
            for (int i = 0; i < items.size(); i++) {
                NbtCompound it = items.getCompoundOrEmpty(i);
                int slot = it.getByte("slot", (byte) 0) & 255;
                if (slot >= 0 && slot < c.slots.length) {
                    c.slots[slot] = ElNbt.decode(it);
                }
            }
            NbtList members = tag.getListOrEmpty("shares");
            for (int i = 0; i < members.size(); i++) {
                NbtCompound m = members.getCompoundOrEmpty(i);
                try {
                    c.shares.put(UUID.fromString(m.getString("uuid", "")), Share.read(m));
                } catch (Exception ignored) {
                }
            }
            return c;
        }
    }

    /** 单个成员：是否已接受邀请、被禁物品、身份凭证。 */
    public static class Share {

        public boolean accepted;
        public String name = "";
        public final Set<String> banned = new HashSet<String>();
        public String boundToken = "";
        public String pendingToken = "";
        public String pendingAccount = "";
        public boolean suspect;

        public boolean banned(String item) {
            return banned.contains(item);
        }

        public boolean ban(String item) {
            return banned.add(item);
        }

        public boolean unban(String item) {
            return banned.remove(item);
        }

        public List<String> sortedBans() {
            List<String> list = new ArrayList<String>(banned);
            list.sort(String::compareTo);
            return list;
        }

        public NbtCompound write() {
            NbtCompound tag = new NbtCompound();
            tag.putBoolean("accepted", accepted);
            tag.putString("name", name == null ? "" : name);
            NbtList bans = new NbtList();
            for (String s : banned) {
                NbtCompound b = new NbtCompound();
                b.putString("id", s);
                bans.add(b);
            }
            tag.put("bans", bans);
            tag.putString("token", boundToken == null ? "" : boundToken);
            tag.putString("pending", pendingToken == null ? "" : pendingToken);
            tag.putString("pendingAccount", pendingAccount == null ? "" : pendingAccount);
            tag.putBoolean("suspect", suspect);
            return tag;
        }

        public static Share read(NbtCompound tag) {
            Share s = new Share();
            s.accepted = tag.getBoolean("accepted", false);
            s.name = tag.getString("name", "");
            NbtList bans = tag.getListOrEmpty("bans");
            for (int i = 0; i < bans.size(); i++) {
                String id = bans.getCompoundOrEmpty(i).getString("id", "");
                if (!id.isEmpty()) {
                    s.banned.add(id);
                }
            }
            s.boundToken = tag.getString("token", "");
            s.pendingToken = tag.getString("pending", "");
            s.pendingAccount = tag.getString("pendingAccount", "");
            s.suspect = tag.getBoolean("suspect", false);
            return s;
        }
    }

    /** 供界面展示的成员快照。 */
    public static class Member {
        public final UUID uuid;
        public final String name;
        public final boolean accepted;
        public final int banned;
        public final boolean suspect;

        public Member(UUID uuid, String name, boolean accepted, int banned, boolean suspect) {
            this.uuid = uuid;
            this.name = name;
            this.accepted = accepted;
            this.banned = banned;
            this.suspect = suspect;
        }
    }

    public static int clamp(int v, int lo, int hi) {
        return MathHelper.clamp(v, lo, hi);
    }
}
