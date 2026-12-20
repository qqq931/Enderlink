package com.enderlink;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.enderlink.identity.Ids;
import com.enderlink.identity.Machine;
import com.enderlink.net.Net;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;

/** EnderLink：小圈子共享末影箱（Fabric 26.1）。 */
public class EnderLink implements ModInitializer {

    public static final String MODID = "enderlink";
    public static final String VERSION = "1.0.0";

    public static final Logger LOG = LogManager.getLogger("EnderLink");

    @Override
    public void onInitialize() {
        Config.load();
        Machine.load();
        Net.registerServer();
        ModContainers.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, access, dedicated) -> ElCommand.register(dispatcher));

        // 右键末影箱 = 打开自己的共享箱，原版末影箱界面不再弹出。
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.getBlockState(hit.getBlockPos()).getBlock() != Blocks.ENDER_CHEST) {
                return InteractionResult.PASS;
            }
            if (world.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            if (!(player instanceof ServerPlayer)) {
                return InteractionResult.PASS;
            }
            final ServerPlayer sp = (ServerPlayer) player;
            sp.level().getServer().execute(() -> SharedChests.openOwn(sp));
            return InteractionResult.SUCCESS;
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            final ServerPlayer p = handler.player;
            server.execute(() -> {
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
        });
    }
}
