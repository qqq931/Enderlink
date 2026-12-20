package com.enderlink.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.DimensionSavedDataManager;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

/** 存档：所有共享箱的内容与权限都在这里。 */
public class EnderLinkData extends WorldSavedData {

    public static final String NAME = "enderlink";

    public final Map<UUID, Chest> chests = new HashMap<UUID, Chest>();

    public EnderLinkData() {
        super(NAME);
    }

    public EnderLinkData(String name) {
        super(name);
    }

    public static EnderLinkData get(net.minecraft.server.MinecraftServer server) {
        ServerWorld world = server.getLevel(World.OVERWORLD);
        DimensionSavedDataManager storage = world.getDataStorage();
        return storage.computeIfAbsent(EnderLinkData::new, NAME);
    }

    /** 兼容旧调用：把存档标记为需要写盘。 */
    public void setChanged() {
        setDirty();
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

    @Override
    public void load(CompoundNBT nbt) {
        chests.clear();
        ListNBT list = nbt.getList("chests", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundNBT tag = list.getCompound(i);
            try {
                UUID owner = UUID.fromString(tag.getString("owner"));
                Chest c = Chest.read(tag);
                c.owner = this;
                chests.put(owner, c);
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT nbt) {
        ListNBT list = new ListNBT();
        for (Map.Entry<UUID, Chest> e : chests.entrySet()) {
            CompoundNBT tag = e.getValue().write();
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
            int max = Math.min(stack.getMaxStackSize(), 64);
            for (int i = 0; i < slots.length && left > 0; i++) {
                ItemStack cur = slots[i];
                if (!cur.isEmpty() && ItemStack.matches(cur, stack)) {
                    int room = Math.min(max, cur.getMaxStackSize()) - cur.getCount();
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
                owner.setDirty();
            }
        }

        public CompoundNBT write() {
            CompoundNBT tag = new CompoundNBT();
            ListNBT items = new ListNBT();
            for (int i = 0; i < slots.length; i++) {
                if (!slots[i].isEmpty()) {
                    CompoundNBT it = new CompoundNBT();
                    it.putByte("slot", (byte) i);
                    slots[i].save(it);
                    items.add(it);
                }
            }
            tag.put("items", items);
            ListNBT members = new ListNBT();
            for (Map.Entry<UUID, Share> e : shares.entrySet()) {
                CompoundNBT m = e.getValue().write();
                m.putString("uuid", e.getKey().toString());
                members.add(m);
            }
            tag.put("shares", members);
            return tag;
        }

        public static Chest read(CompoundNBT tag) {
            Chest c = new Chest();
            ListNBT items = tag.getList("items", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < items.size(); i++) {
                CompoundNBT it = items.getCompound(i);
                int slot = it.getByte("slot") & 255;
                if (slot >= 0 && slot < c.slots.length) {
                    c.slots[slot] = ItemStack.of(it);
                    if (c.slots[slot] == null) {
                        c.slots[slot] = ItemStack.EMPTY;
                    }
                }
            }
            ListNBT members = tag.getList("shares", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < members.size(); i++) {
                CompoundNBT m = members.getCompound(i);
                try {
                    c.shares.put(UUID.fromString(m.getString("uuid")), Share.read(m));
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

        public CompoundNBT write() {
            CompoundNBT tag = new CompoundNBT();
            tag.putBoolean("accepted", accepted);
            tag.putString("name", name == null ? "" : name);
            ListNBT bans = new ListNBT();
            for (String s : banned) {
                CompoundNBT b = new CompoundNBT();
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

        public static Share read(CompoundNBT tag) {
            Share s = new Share();
            s.accepted = tag.getBoolean("accepted");
            s.name = tag.getString("name");
            ListNBT bans = tag.getList("bans", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < bans.size(); i++) {
                String id = bans.getCompound(i).getString("id");
                if (!id.isEmpty()) {
                    s.banned.add(id);
                }
            }
            s.boundToken = tag.getString("token");
            s.pendingToken = tag.getString("pending");
            s.pendingAccount = tag.getString("pendingAccount");
            s.suspect = tag.getBoolean("suspect");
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
