package com.enderlink;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.enderlink.data.ChestData;
import com.enderlink.data.EnderLinkData;
import com.enderlink.data.ShareEntry;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

public class GuiHandler implements IGuiHandler {

    public static final int CHEST = 0;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != CHEST) {
            return null;
        }
        if (player instanceof EntityPlayerMP) {
            EntityPlayerMP mp = (EntityPlayerMP) player;
            UUID owner = SharedChests.PENDING_OWNER.remove(mp.getUniqueID());
            if (owner == null) {
                return null;
            }
            EnderLinkData data = SharedChests.data(mp);
            ChestData c = data.chest(owner, mp.getName());
            boolean own = owner.equals(mp.getUniqueID());
            Set<String> banned = new HashSet<>();
            if (!own) {
                ShareEntry e = c.findShare(mp.getUniqueID());
                if (e == null || !e.accepted) {
                    return null;
                }
                banned.addAll(e.banned);
            }
            return new ContainerEnderLink(mp, new InventoryChest(c, data), own,
                    own || Config.allowViewerPut, banned, owner, c.ownerName);
        }
        // 客户端：同一个方法会被调用一次，用本地缓存的打开参数构造镜像容器
        return EnderLink.proxy.createClientContainer(player, new InventoryBasic("EnderLink", false, ChestData.SIZE));
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != CHEST) {
            return null;
        }
        return EnderLink.proxy.createChestGui(player);
    }
}
