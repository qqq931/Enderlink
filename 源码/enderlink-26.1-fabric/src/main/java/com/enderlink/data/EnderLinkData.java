package com.enderlink.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.world.item.ItemStack;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.nbt.Tag;

/** 存档：所有共享箱的内容与权限都在这里。 */
public class EnderLinkData extends SavedData {

    public static final String NAME = "enderlink";

    public final Map<UUID, Chest> chests = new HashMap<UUID, Chest>();

    public EnderLinkData() {
    }

    public EnderLinkData(CompoundTag nbt, HolderLookup.Provider provider) {
        load(nbt, provider);
    }

    public static EnderLinkData get(net.minecraft.server.MinecraftServer server) {
        ServerLevel world = server.getLevel(Level.OVERWORLD);
        SavedDataStorage storage = world.getDataStorage();
        final HolderLookup.Provider provider = server.registryAccess();
        com.mojang.serialization.Codec<EnderLinkData> codec = CompoundTag.CODEC.xmap(
                tag -> new EnderLinkData(tag, provider),
                data -> data.save(new CompoundTag(), provider));
        net.minecraft.world.level.saveddata.SavedDataType<EnderLinkData> type =
                new net.minecraft.world.level.saveddata.SavedDataType<EnderLinkData>(
                        net.minecraft.resources.Identifier.parse(NAME), EnderLinkData::new, codec,
                        net.minecraft.util.datafix.DataFixTypes.LEVEL);
        return storage.computeIfAbsent(type);
    }

    /** 26.1：物品用 Codec 编解码（旧 save/parseOptional 已移除）。 */
    public static net.minecraft.nbt.Tag encodeItem(ItemStack stack, HolderLookup.Provider provider) {
        return ItemStack.CODEC.encodeStart(
                        net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE, provider), stack)
                .result().orElseGet(CompoundTag::new);
    }

    public static ItemStack decodeItem(net.minecraft.nbt.Tag tag, HolderLookup.Provider provider) {
        return ItemStack.CODEC.parse(
                        net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE, provider), tag)
                .result().orElse(ItemStack.EMPTY);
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

    public void load(CompoundTag nbt, HolderLookup.Provider provider) {
        chests.clear();
        ListTag list = nbt.getListOrEmpty("chests");
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompoundOrEmpty(i);
            try {
                UUID owner = UUID.fromString(tag.getStringOr("owner", ""));
                Chest c = Chest.read(tag, provider);
                c.owner = this;
                chests.put(owner, c);
            } catch (Exception ignored) {
            }
        }
    }

    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Chest> e : chests.entrySet()) {
            CompoundTag tag = e.getValue().write(provider);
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

        public CompoundTag write(HolderLookup.Provider provider) {
            CompoundTag tag = new CompoundTag();
            ListTag items = new ListTag();
            for (int i = 0; i < slots.length; i++) {
                if (!slots[i].isEmpty()) {
                    Tag saved = encodeItem(slots[i], provider);
                    if (saved instanceof CompoundTag) {
                        CompoundTag it = (CompoundTag) saved;
                        it.putByte("slot", (byte) i);
                        items.add(it);
                    }
                }
            }
            tag.put("items", items);
            ListTag members = new ListTag();
            for (Map.Entry<UUID, Share> e : shares.entrySet()) {
                CompoundTag m = e.getValue().write();
                m.putString("uuid", e.getKey().toString());
                members.add(m);
            }
            tag.put("shares", members);
            return tag;
        }

        public static Chest read(CompoundTag tag, HolderLookup.Provider provider) {
            Chest c = new Chest();
            ListTag items = tag.getListOrEmpty("items");
            for (int i = 0; i < items.size(); i++) {
                CompoundTag it = items.getCompoundOrEmpty(i);
                int slot = it.getByteOr("slot", (byte) 0) & 255;
                if (slot >= 0 && slot < c.slots.length) {
                    c.slots[slot] = decodeItem(it, provider);
                    if (c.slots[slot] == null) {
                        c.slots[slot] = ItemStack.EMPTY;
                    }
                }
            }
            ListTag members = tag.getListOrEmpty("shares");
            for (int i = 0; i < members.size(); i++) {
                CompoundTag m = members.getCompoundOrEmpty(i);
                try {
                    c.shares.put(UUID.fromString(m.getStringOr("uuid", "")), Share.read(m));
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

        public CompoundTag write() {
            CompoundTag tag = new CompoundTag();
            tag.putBoolean("accepted", accepted);
            tag.putString("name", name == null ? "" : name);
            ListTag bans = new ListTag();
            for (String s : banned) {
                CompoundTag b = new CompoundTag();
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

        public static Share read(CompoundTag tag) {
            Share s = new Share();
            s.accepted = tag.getBooleanOr("accepted", false);
            s.name = tag.getStringOr("name", "");
            ListTag bans = tag.getListOrEmpty("bans");
            for (int i = 0; i < bans.size(); i++) {
                String id = bans.getCompoundOrEmpty(i).getStringOr("id", "");
                if (!id.isEmpty()) {
                    s.banned.add(id);
                }
            }
            s.boundToken = tag.getStringOr("token", "");
            s.pendingToken = tag.getStringOr("pending", "");
            s.pendingAccount = tag.getStringOr("pendingAccount", "");
            s.suspect = tag.getBooleanOr("suspect", false);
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
        return Mth.clamp(v, lo, hi);
    }
}
