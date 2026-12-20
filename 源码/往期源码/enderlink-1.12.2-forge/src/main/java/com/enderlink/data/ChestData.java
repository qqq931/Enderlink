package com.enderlink.data;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/** 单个玩家拥有的共享末影箱：27 格 + 共享名单。 */
public class ChestData {

    public static final int SIZE = 27;

    public UUID owner;
    public String ownerName;
    public final ItemStack[] slots = new ItemStack[SIZE];
    public final Map<UUID, ShareEntry> shares = new LinkedHashMap<>();

    public ChestData(UUID owner, String ownerName) {
        this.owner = owner;
        this.ownerName = ownerName;
        for (int i = 0; i < SIZE; i++) {
            slots[i] = ItemStack.EMPTY;
        }
    }

    public ShareEntry share(UUID viewer, String name) {
        ShareEntry e = shares.get(viewer);
        if (e == null) {
            e = new ShareEntry(viewer, name);
            shares.put(viewer, e);
        } else if (name != null) {
            e.name = name;
        }
        return e;
    }

    public ShareEntry findShare(UUID viewer) {
        return shares.get(viewer);
    }

    public void removeShare(UUID viewer) {
        shares.remove(viewer);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Owner", owner.toString());
        tag.setString("OwnerName", ownerName == null ? "" : ownerName);
        NBTTagList items = new NBTTagList();
        for (int i = 0; i < SIZE; i++) {
            if (slots[i] != null && !slots[i].isEmpty()) {
                NBTTagCompound s = new NBTTagCompound();
                s.setByte("Slot", (byte) i);
                slots[i].writeToNBT(s);
                items.appendTag(s);
            }
        }
        tag.setTag("Items", items);
        NBTTagList list = new NBTTagList();
        for (ShareEntry e : shares.values()) {
            list.appendTag(e.write());
        }
        tag.setTag("Shares", list);
        return tag;
    }

    public static ChestData read(NBTTagCompound tag) {
        UUID owner;
        try {
            owner = UUID.fromString(tag.getString("Owner"));
        } catch (Exception e) {
            return null;
        }
        ChestData c = new ChestData(owner, tag.getString("OwnerName"));
        NBTTagList items = tag.getTagList("Items", 10);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound s = items.getCompoundTagAt(i);
            int slot = s.getByte("Slot") & 255;
            if (slot >= 0 && slot < SIZE) {
                c.slots[slot] = new ItemStack(s);
            }
        }
        NBTTagList shares = tag.getTagList("Shares", 10);
        for (int i = 0; i < shares.tagCount(); i++) {
            ShareEntry e = ShareEntry.read(shares.getCompoundTagAt(i));
            if (e != null) {
                c.shares.put(e.viewer, e);
            }
        }
        return c;
    }
}
