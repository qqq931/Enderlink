package com.enderlink;

import java.util.function.Predicate;

import com.enderlink.identity.Ids;
import com.enderlink.identity.Machine;
import com.enderlink.net.Net;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/**
 * 服务端公共事件：登录同步、指令注册、机器指纹。
 *
 * <p>26.x 的 eventbus 7 不再认 {@code EVENT_BUS.register(对象)} 那种反射扫描——
 * 没有 @SubscribeEvent 方法会直接抛 "No listeners found"，所以全部走事件自带的静态 BUS。
 */
public final class CommonEvents {

    private CommonEvents() {
    }

    public static void register() {
        Machine.load();
        // 26.1：每个事件有自带静态 BUS；可取消事件用 Predicate，返回 true 即取消
        RegisterCommandsEvent.BUS.addListener(e -> ElCommand.register(e.getDispatcher()));
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener(CommonEvents::onLogin);
        PlayerInteractEvent.RightClickBlock.BUS.addListener(
                (Predicate<PlayerInteractEvent.RightClickBlock>) CommonEvents::onRightClickEnderChest);
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }
        final ServerPlayer p = (ServerPlayer) event.getEntity();
        p.level().getServer().execute(() -> {
            String token = Machine.derive(p.getName().getString());
            Ids.put(p.getUUID(), token, p.getName().getString());
            CompoundTag tag = new CompoundTag();
            tag.putString("token", token);
            tag.putString("account", p.getName().getString());
            Net.send(p, 6, tag);
            SharedChests.syncTo(p);
            if (Config.bool("notifyJoin")) {
                p.sendSystemMessage(Lang.tip("el.msg.hello", p.getName().getString()));
                p.sendSystemMessage(Lang.tip("el.msg.howto"));
            }
        });
    }

    /** 右键末影箱 = 打开自己的共享箱（服务端接管，原版末影箱界面不出现）。返回 true 表示取消原版行为。 */
    public static boolean onRightClickEnderChest(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return false;
        }
        if (event.getLevel().getBlockState(event.getPos()).getBlock() != Blocks.ENDER_CHEST) {
            return false;
        }
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return false;
        }
        final ServerPlayer p = (ServerPlayer) event.getEntity();
        p.level().getServer().execute(() -> SharedChests.openOwn(p));
        return true;
    }
}
