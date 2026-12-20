package com.enderlink;

import com.enderlink.identity.Ids;
import com.enderlink.identity.Machine;
import com.enderlink.net.Net;

import net.minecraft.block.Blocks;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** 服务端公共事件：登录同步、指令注册、机器指纹。 */
public final class CommonEvents {

    public CommonEvents() {
        Machine.load();
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        ElCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayerEntity)) {
            return;
        }
        final ServerPlayerEntity p = (ServerPlayerEntity) event.getPlayer();
        p.server.execute(() -> {
            String token = Machine.derive(p.getName().getString());
            Ids.put(p.getUUID(), token, p.getName().getString());
            CompoundNBT tag = new CompoundNBT();
            tag.putString("token", token);
            tag.putString("account", p.getName().getString());
            Net.send(p, 6, tag);
            SharedChests.syncTo(p);
            if (Config.bool("notifyJoin")) {
                p.sendMessage(Lang.tip("el.msg.hello", p.getName().getString()), UUID_ZERO());
                p.sendMessage(Lang.tip("el.msg.howto", p.getName().getString()), UUID_ZERO());
            }
        });
    }

    /** 右键末影箱 = 打开自己的共享箱（服务端接管，原版末影箱界面不出现）。 */
    @SubscribeEvent
    public void onRightClickEnderChest(PlayerInteractEvent.RightClickBlock event) {
        if (event.getWorld().isClientSide()) {
            return;
        }
        if (event.getWorld().getBlockState(event.getPos()).getBlock() != Blocks.ENDER_CHEST) {
            return;
        }
        if (!(event.getPlayer() instanceof ServerPlayerEntity)) {
            return;
        }
        event.setCanceled(true);
        final ServerPlayerEntity p = (ServerPlayerEntity) event.getPlayer();
        p.server.execute(() -> SharedChests.openOwn(p));
    }

    private static java.util.UUID UUID_ZERO() {
        return java.util.UUID.randomUUID();
    }
}
