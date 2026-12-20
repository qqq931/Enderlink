package com.enderlink.data;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraft.server.MinecraftServer;

/** 世界级存档：所有玩家的共享末影箱数据。挂在主世界 MapStorage 上。 */
public class EnderLinkData extends WorldSavedData {

    public static final String NAME = "enderlink";

    public final Map<UUID, ChestData> chests = new HashMap<>();

    public EnderLinkData() {
        super(NAME);
    }

    public EnderLinkData(String name) {
        super(name);
    }

    public static EnderLinkData get(MinecraftServer server) {
        World over = server.getWorld(0);
        MapStorage storage = over.getMapStorage();
        EnderLinkData data = (EnderLinkData) storage.getOrLoadData(EnderLinkData.class, NAME);
        if (data == null) {
            data = new EnderLinkData();
            storage.setData(NAME, data);
            data.markDirty();
        }
        return data;
    }

    public ChestData chest(UUID owner, String ownerName) {
        ChestData c = chests.get(owner);
        if (c == null) {
            c = new ChestData(owner, ownerName);
            chests.put(owner, c);
            markDirty();
        } else if (ownerName != null && !ownerName.equals(c.ownerName)) {
            c.ownerName = ownerName;
            markDirty();
        }
        return c;
    }

    public ChestData find(UUID owner) {
        return chests.get(owner);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        chests.clear();
        NBTTagList list = nbt.getTagList("Chests", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            ChestData c = ChestData.read(list.getCompoundTagAt(i));
            if (c != null) {
                chests.put(c.owner, c);
            }
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        for (ChestData c : chests.values()) {
            list.appendTag(c.write());
        }
        nbt.setTag("Chests", list);
        return nbt;
    }
}
