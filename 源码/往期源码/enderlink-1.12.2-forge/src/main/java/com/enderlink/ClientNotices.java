package com.enderlink;

import com.enderlink.net.MsgS2C;
import com.enderlink.net.Net;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** 服务端往客户端推送一次性提示（红框等）。 */
public final class ClientNotices {

    private ClientNotices() {
    }

    public static void blocked(EntityPlayerMP player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("item", stack.getDisplayName());
        tag.setInteger("count", stack.getCount());
        Net.send(player, MsgS2C.BLOCKED, tag);
    }
}
