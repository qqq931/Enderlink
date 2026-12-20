package com.enderlink;

import java.util.UUID;

import com.enderlink.data.EnderLinkData;
import com.enderlink.identity.Ids;
import com.enderlink.net.Net;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;

/** /enderlink（别名 /el）—— 不打开界面也能把功能用完。 */
public final class ElCommand {

    private ElCommand() {
    }

    private static final SuggestionProvider<ServerCommandSource> MEMBERS = (ctx, builder) -> {
        ServerPlayerEntity p = player(ctx.getSource());
        if (p != null) {
            for (String name : SharedChests.memberNames(p)) {
                builder.suggest(name);
            }
        }
        return builder.buildFuture();
    };

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        LiteralArgumentBuilder<ServerCommandSource> root = CommandManager.literal("enderlink")
                .then(CommandManager.literal("help").executes(c -> help(c.getSource())));

        root.then(CommandManager.literal("open").executes(c -> openOwn(c.getSource()))
                .then(CommandManager.argument("owner", StringArgumentType.word())
                        .suggests(openTargets())
                        .executes(c -> open(c.getSource(), StringArgumentType.getString(c, "owner")))));
        root.then(CommandManager.literal("list").executes(c -> list(c.getSource())));
        root.then(CommandManager.literal("invite").then(CommandManager.argument("player", StringArgumentType.word())
                .executes(c -> invite(c.getSource(), StringArgumentType.getString(c, "player")))));
        root.then(CommandManager.literal("accept").then(CommandManager.argument("owner", StringArgumentType.word())
                .suggests(openTargets())
                .executes(c -> accept(c.getSource(), StringArgumentType.getString(c, "owner")))));
        root.then(CommandManager.literal("reject").then(CommandManager.argument("owner", StringArgumentType.word())
                .executes(c -> reject(c.getSource(), StringArgumentType.getString(c, "owner")))));
        root.then(CommandManager.literal("leave").then(CommandManager.argument("owner", StringArgumentType.word())
                .suggests(openTargets())
                .executes(c -> leave(c.getSource(), StringArgumentType.getString(c, "owner")))));
        root.then(CommandManager.literal("revoke").then(CommandManager.argument("player", StringArgumentType.word())
                .suggests(MEMBERS)
                .executes(c -> revoke(c.getSource(), StringArgumentType.getString(c, "player")))));
        root.then(CommandManager.literal("ban").then(CommandManager.argument("player", StringArgumentType.word())
                .suggests(MEMBERS)
                .then(CommandManager.argument("item", StringArgumentType.word())
                        .executes(c -> ban(c.getSource(), StringArgumentType.getString(c, "player"),
                                StringArgumentType.getString(c, "item"))))));
        root.then(CommandManager.literal("unban").then(CommandManager.argument("player", StringArgumentType.word())
                .suggests(MEMBERS)
                .then(CommandManager.argument("item", StringArgumentType.word())
                        .executes(c -> unban(c.getSource(), StringArgumentType.getString(c, "player"),
                                StringArgumentType.getString(c, "item"))))));
        root.then(CommandManager.literal("bans").then(CommandManager.argument("player", StringArgumentType.word())
                .suggests(MEMBERS)
                .executes(c -> bans(c.getSource(), StringArgumentType.getString(c, "player")))));
        root.then(CommandManager.literal("trust").then(CommandManager.argument("player", StringArgumentType.word())
                .suggests(MEMBERS)
                .executes(c -> trust(c.getSource(), StringArgumentType.getString(c, "player")))));
        root.then(CommandManager.literal("import").executes(c -> importVanilla(c.getSource())));
        root.then(CommandManager.literal("restore")
                .executes(c -> restore(c.getSource(), false))
                .then(CommandManager.literal("force").executes(c -> restore(c.getSource(), true))));
        root.then(CommandManager.literal("backups").executes(c -> backups(c.getSource())));
        root.then(CommandManager.literal("manage").executes(c -> ui(c.getSource(), "uiManage")));
        root.then(CommandManager.literal("config")
                .executes(c -> configList(c.getSource()))
                .then(CommandManager.argument("key", StringArgumentType.word())
                        .suggests((ctx, b) -> {
                            for (String k : Config.ALL) {
                                b.suggest(k);
                            }
                            b.suggest("ui");
                            return b.buildFuture();
                        })
                        .executes(c -> configSet(c.getSource(), StringArgumentType.getString(c, "key")))));
        root.then(CommandManager.literal("id").executes(c -> identity(c.getSource())));

        com.mojang.brigadier.tree.LiteralCommandNode<ServerCommandSource> node = dispatcher.register(root);
        dispatcher.register(CommandManager.literal("el").redirect(node));
    }

    // ------------------------------------------------------------ 执行体

    private static int help(ServerCommandSource src) {
        src.sendFeedback(() -> Lang.accent("el.help.header"), false);
        for (String key : new String[]{"el.help.open", "el.help.list", "el.help.invite", "el.help.accept",
                "el.help.reject", "el.help.leave", "el.help.revoke", "el.help.ban", "el.help.unban",
                "el.help.bans", "el.help.trust", "el.help.import", "el.help.restore", "el.help.backups",
                "el.help.manage", "el.help.config", "el.help.id"}) {
            src.sendFeedback(() -> Lang.tip(key), false);
        }
        return 1;
    }

    private static int openOwn(ServerCommandSource src) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.openOwn(p);
        return 1;
    }

    private static int open(ServerCommandSource src, String ownerName) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        UUID owner = findOwner(p, ownerName);
        if (owner == null) {
            src.sendFeedback(() -> Lang.err("el.msg.notShared"), false);
            return 0;
        }
        SharedChests.open(p, owner);
        return 1;
    }

    private static int list(ServerCommandSource src) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        EnderLinkData.Chest chest = SharedChests.ownChest(p);
        src.sendFeedback(() -> Lang.accent("el.msg.listHead", chest.usedStacks(), 27), false);
        for (EnderLinkData.Share s : chest.shares.values()) {
            String name = s.name == null || s.name.isEmpty() ? "?" : s.name;
            src.sendFeedback(() -> Lang.tip("el.msg.listRow", name, s.accepted ? Lang.raw("el.word.accepted")
                    : Lang.raw("el.word.pending"), s.banned.size(), s.suspect ? "*" : ""), false);
        }
        return 1;
    }

    private static int invite(ServerCommandSource src, String name) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.invite(p, name);
        return 1;
    }

    private static int accept(ServerCommandSource src, String ownerName) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        UUID owner = findShared(p, ownerName);
        if (owner == null) {
            src.sendFeedback(() -> Lang.err("el.msg.noInvite"), false);
            return 0;
        }
        SharedChests.accept(p, owner, ownerName);
        return 1;
    }

    private static int reject(ServerCommandSource src, String ownerName) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        UUID owner = findShared(p, ownerName);
        if (owner == null) {
            src.sendFeedback(() -> Lang.err("el.msg.noInvite"), false);
            return 0;
        }
        SharedChests.reject(p, owner, ownerName);
        return 1;
    }

    private static int leave(ServerCommandSource src, String ownerName) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        UUID owner = findShared(p, ownerName);
        if (owner == null) {
            src.sendFeedback(() -> Lang.err("el.msg.notShared"), false);
            return 0;
        }
        SharedChests.leave(p, owner, ownerName);
        return 1;
    }

    private static int revoke(ServerCommandSource src, String name) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.revoke(p, name);
        return 1;
    }

    private static int ban(ServerCommandSource src, String name, String item) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        String id = item;
        if ("held".equalsIgnoreCase(item)) {
            ItemStack held = p.getMainHandStack();
            if (held.isEmpty()) {
                src.sendFeedback(() -> Lang.err("el.msg.holdItem"), false);
                return 0;
            }
            id = SharedChests.itemId(held);
        }
        SharedChests.ban(p, name, id);
        return 1;
    }

    private static int unban(ServerCommandSource src, String name, String item) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.unban(p, name, item);
        return 1;
    }

    private static int bans(ServerCommandSource src, String name) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        EnderLinkData.Chest chest = SharedChests.ownChest(p);
        for (EnderLinkData.Share s : chest.shares.values()) {
            if (s.name != null && s.name.equalsIgnoreCase(name)) {
                src.sendFeedback(() -> Lang.accent("el.msg.bansHead", name, s.banned.size()), false);
                for (String id : s.sortedBans()) {
                    src.sendFeedback(() -> Lang.tip("el.msg.bansRow", id), false);
                }
                return 1;
            }
        }
        src.sendFeedback(() -> Lang.err("el.msg.noMember", name), false);
        return 0;
    }

    private static int trust(ServerCommandSource src, String name) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.trust(p, name);
        return 1;
    }

    private static int importVanilla(ServerCommandSource src) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.importVanilla(p);
        return 1;
    }

    private static int restore(ServerCommandSource src, boolean force) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.restore(p, force);
        return 1;
    }

    private static int backups(ServerCommandSource src) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.listBackups(p);
        return 1;
    }

    private static int ui(ServerCommandSource src, String action) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        NbtCompound tag = new NbtCompound();
        tag.putString("screen", "uiConfig".equals(action) ? "config" : "manage");
        Net.send(p, Net.UI, tag);
        return 1;
    }

    private static int configList(ServerCommandSource src) {
        StringBuilder sb = new StringBuilder();
        for (String k : Config.ALL) {
            if (sb.length() > 0) {
                sb.append("  ");
            }
            sb.append(k).append('=').append(Config.get(k));
        }
        src.sendFeedback(() -> Lang.tip("el.msg.configList", sb.toString()), false);
        return 1;
    }

    private static int configSet(ServerCommandSource src, String key) {
        if ("ui".equalsIgnoreCase(key)) {
            return ui(src, "uiConfig");
        }
        if (!Config.valid(key)) {
            src.sendFeedback(() -> Lang.err("el.msg.configUnknown", key), false);
            return 0;
        }
        String value = Config.toggle(key);
        src.sendFeedback(() -> Lang.ok("el.msg.configSet", key, value), false);
        ServerPlayerEntity p = player(src);
        if (p != null) {
            SharedChests.syncTo(p);
        }
        return 1;
    }

    private static int identity(ServerCommandSource src) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        String token = Ids.token(p.getUuid());
        src.sendFeedback(() -> Lang.tip("el.msg.identityShort", Ids.shortToken(token).isEmpty() ? "-"
                : Ids.shortToken(token), p.getName().getString()), false);
        src.sendFeedback(() -> Lang.tip("el.msg.identityMachine", com.enderlink.identity.Machine.fingerprint()), false);
        return 1;
    }

    // ------------------------------------------------------------ 辅助

    private static ServerPlayerEntity player(ServerCommandSource src) {
        try {
            return src.getPlayer();
        } catch (Exception e) {
            src.sendFeedback(() -> Lang.err("el.msg.playerOnly"), false);
            return null;
        }
    }

    private static UUID findOwner(ServerPlayerEntity p, String name) {
        EnderLinkData all = EnderLinkData.get(p.getEntityWorld().getServer());
        for (java.util.Map.Entry<UUID, EnderLinkData.Chest> e : all.chests.entrySet()) {
            EnderLinkData.Share s = e.getValue().shares.get(p.getUuid());
            if (s != null && s.name != null && s.name.equalsIgnoreCase(name)) {
                return e.getKey();
            }
        }
        ServerPlayerEntity online = p.getEntityWorld().getServer().getPlayerManager().getPlayer(name);
        return online == null ? null : online.getUuid();
    }

    private static UUID findShared(ServerPlayerEntity p, String name) {
        EnderLinkData all = EnderLinkData.get(p.getEntityWorld().getServer());
        for (java.util.Map.Entry<UUID, EnderLinkData.Chest> e : all.chests.entrySet()) {
            EnderLinkData.Share s = e.getValue().shares.get(p.getUuid());
            if (s == null) {
                continue;
            }
            if (s.name != null && s.name.equalsIgnoreCase(name)) {
                return e.getKey();
            }
            ServerPlayerEntity online = p.getEntityWorld().getServer().getPlayerManager().getPlayer(e.getKey());
            if (online != null && online.getName().getString().equalsIgnoreCase(name)) {
                return e.getKey();
            }
        }
        return null;
    }

    private static SuggestionProvider<ServerCommandSource> openTargets() {
        return (ctx, builder) -> {
            ServerPlayerEntity p = player(ctx.getSource());
            if (p != null) {
                EnderLinkData all = EnderLinkData.get(p.getEntityWorld().getServer());
                for (java.util.Map.Entry<UUID, EnderLinkData.Chest> e : all.chests.entrySet()) {
                    EnderLinkData.Share s = e.getValue().shares.get(p.getUuid());
                    if (s != null && s.accepted && s.name != null && !s.name.isEmpty()) {
                        builder.suggest(s.name);
                    }
                }
            }
            return builder.buildFuture();
        };
    }
}
