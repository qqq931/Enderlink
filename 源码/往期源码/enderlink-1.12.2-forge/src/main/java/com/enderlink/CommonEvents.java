package com.enderlink;

import net.minecraft.init.Blocks;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.player.EntityPlayerMP;

/** 右击末影箱 -> 打开共享箱，而不是原版箱子。 */
public class CommonEvents {

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getWorld().getBlockState(event.getPos()).getBlock() != Blocks.ENDER_CHEST) {
            return;
        }
        event.setCanceled(true);
        if (event.getEntityPlayer() instanceof EntityPlayerMP) {
            SharedChests.openOwn((EntityPlayerMP) event.getEntityPlayer());
        }
    }

    @SubscribeEvent
    public void onLogin(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            EntityPlayerMP p = (EntityPlayerMP) event.player;
            p.sendMessage(new TextComponentString("\u00a77[EnderLink] \u00a7f/enderlink help"));
            SharedChests.syncTo(p);
        }
    }
}
