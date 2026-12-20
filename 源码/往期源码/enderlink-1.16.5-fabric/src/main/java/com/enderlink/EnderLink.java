package com.enderlink;

import com.enderlink.identity.Ids;
import com.enderlink.identity.Machine;
import com.enderlink.net.Net;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v1.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;

/** EnderLink：小圈子共享末影箱（Fabric 1.16.5）。 */
public class EnderLink implements ModInitializer {

    public static final String MODID = "enderlink";
    public static final String VERSION = "1.0.0";
    public static final Identifier CHANNEL = new Identifier(MODID, "main");

    public static org.apache.logging.log4j.Logger LOG = org.apache.logging.log4j.LogManager.getLogger("EnderLink");

    @Override
    public void onInitialize() {
        Config.load();
        Machine.load();
        Net.registerServer();
        ModContainers.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, dedicated) -> ElCommand.register(dispatcher));

        // 右键末影箱 = 打开自己的共享箱，原版箱子界面不再弹出。
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!world.getBlockState(hit.getBlockPos()).isOf(Blocks.ENDER_CHEST)) {
                return ActionResult.PASS;
            }
            if (world.isClient()) {
                return ActionResult.SUCCESS;
            }
            if (!(player instanceof ServerPlayerEntity)) {
                return ActionResult.PASS;
            }
            ServerPlayerEntity sp = (ServerPlayerEntity) player;
            sp.getServer().execute(() -> SharedChests.openOwn(sp));
            return ActionResult.SUCCESS;
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.player;
            server.execute(() -> {
                String token = Machine.derive(p.getName().getString());
                Ids.put(p.getUuid(), token, p.getName().getString());
                NbtCompound tag = new NbtCompound();
                tag.putString("token", token);
                tag.putString("account", p.getName().getString());
                Net.send(p, Net.IDENTITY, tag);
                SharedChests.syncTo(p);
                if (Config.bool("notifyJoin")) {
                    p.sendSystemMessage(Lang.tip("el.msg.hello", p.getName().getString()), java.util.UUID.randomUUID());
                    p.sendSystemMessage(Lang.tip("el.msg.howto"), java.util.UUID.randomUUID());
                }
            });
        });
    }
}
