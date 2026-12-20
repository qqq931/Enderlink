package com.enderlink;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import com.enderlink.data.EnderLinkData;
import com.enderlink.identity.Ids;
import com.enderlink.net.Net;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/** /enderlink（别名 /el）—— 不打开界面也能把功能用完。 */
public final class ElCommand {

    private ElCommand() {
    }

    private static final SuggestionProvider<CommandSourceStack> MEMBERS = (ctx, builder) -> {
        ServerPlayer p = player(ctx.getSource());
        if (p != null) {
            for (String name : SharedChests.memberNames(p)) {
                builder.suggest(name);
            }
        }
        return builder.buildFuture();
    };

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("enderlink").then(
                Commands.literal("help").executes(c -> help(c.getSource())));

        root.then(Commands.literal("open").executes(c -> openOwn(c.getSource()))
                .then(Commands.argument("owner", StringArgumentType.word())
                        .suggests(openTargets())
                        .executes(c -> open(c.getSource(), StringArgumentType.getString(c, "owner")))));
        root.then(Commands.literal("list").executes(c -> list(c.getSource())));
        root.then(Commands.literal("invite").then(Commands.argument("player", StringArgumentType.word())
                .executes(c -> invite(c.getSource(), StringArgumentType.getString(c, "player")))));
        root.then(Commands.literal("accept").then(Commands.argument("owner", StringArgumentType.word())
                .suggests(sharedTargets())
                .executes(c -> accept(c.getSource(), StringArgumentType.getString(c, "owner")))));
        root.then(Commands.literal("reject").then(Commands.argument("owner", StringArgumentType.word())
                .executes(c -> reject(c.getSource(), StringArgumentType.getString(c, "owner")))));
        root.then(Commands.literal("leave").then(Commands.argument("owner", StringArgumentType.word())
                .suggests(sharedTargets())
                .executes(c -> leave(c.getSource(), StringArgumentType.getString(c, "owner")))));
        root.then(Commands.literal("revoke").then(Commands.argument("player", StringArgumentType.word())
                .suggests(MEMBERS)
                .executes(c -> revoke(c.getSource(), StringArgumentType.getString(c, "player")))));
        root.then(Commands.literal("ban").then(Commands.argument("player", StringArgumentType.word())
                .suggests(MEMBERS)
                .then(Commands.argument("item", StringArgumentType.word())
                        .executes(c -> ban(c.getSource(), StringArgumentType.getString(c, "player"),
                                StringArgumentType.getString(c, "item"))))));
        root.then(Commands.literal("unban").then(Commands.argument("player", StringArgumentType.word())
                .suggests(MEMBERS)
                .then(Commands.argument("item", StringArgumentType.word())
                        .executes(c -> unban(c.getSource(), StringArgumentType.getString(c, "player"),
                                StringArgumentType.getString(c, "item"))))));
        root.then(Commands.literal("bans").then(Commands.argument("player", StringArgumentType.word())
                .suggests(MEMBERS)
                .executes(c -> bans(c.getSource(), StringArgumentType.getString(c, "player")))));
        root.then(Commands.literal("trust").then(Commands.argument("player", StringArgumentType.word())
                .suggests(MEMBERS)
                .executes(c -> trust(c.getSource(), StringArgumentType.getString(c, "player")))));
        root.then(Commands.literal("import").executes(c -> importVanilla(c.getSource())));
        root.then(Commands.literal("restore")
                .executes(c -> restore(c.getSource(), false))
                .then(Commands.literal("force").executes(c -> restore(c.getSource(), true))));
        root.then(Commands.literal("backups").executes(c -> backups(c.getSource())));
        root.then(Commands.literal("manage").executes(c -> ui(c.getSource(), "uiManage")));
        root.then(Commands.literal("config")
                .executes(c -> configList(c.getSource()))
                .then(Commands.argument("key", StringArgumentType.word())
                        .suggests((ctx, b) -> {
                            for (String k : Config.ALL) {
                                b.suggest(k);
                            }
                            b.suggest("ui");
                            return b.buildFuture();
                        })
                        .executes(c -> configSet(c.getSource(), StringArgumentType.getString(c, "key")))));
        root.then(Commands.literal("id").executes(c -> identity(c.getSource())));

        com.mojang.brigadier.tree.LiteralCommandNode<CommandSourceStack> node = dispatcher.register(root);
        dispatcher.register(Commands.literal("el").redirect(node));
    }

    // ------------------------------------------------------------ 执行体

    private static int help(CommandSourceStack src) {
        src.sendSuccess(() -> Lang.accent("el.help.header"), false);
        for (String key : new String[]{"el.help.open", "el.help.list", "el.help.invite", "el.help.accept",
                "el.help.reject", "el.help.leave", "el.help.revoke", "el.help.ban", "el.help.unban",
                "el.help.bans", "el.help.trust", "el.help.import", "el.help.restore", "el.help.backups",
                "el.help.manage", "el.help.config", "el.help.id"}) {
            src.sendSuccess(() -> Lang.tip(key), false);
        }
        return 1;
    }

    private static int openOwn(CommandSourceStack src) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        CompoundTag d = new CompoundTag();
        Net.action("openOwn", d);
        return 1;
    }

    private static int open(CommandSourceStack src, String ownerName) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        UUID owner = findOwner(p, ownerName);
        if (owner == null) {
            src.sendSuccess(() -> Lang.err("el.msg.notShared"), false);
            return 0;
        }
        CompoundTag d = new CompoundTag();
        d.putString("owner", owner.toString());
        Net.action("open", d);
        return 1;
    }

    private static int list(CommandSourceStack src) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        EnderLinkData.Chest chest = SharedChests.ownChest(p);
        src.sendSuccess(() -> Lang.accent("el.msg.listHead", chest.usedStacks(), 27), false);
        for (EnderLinkData.Share s : chest.shares.values()) {
            String name = s.name == null || s.name.isEmpty() ? "?" : s.name;
            src.sendSuccess(() -> Lang.tip("el.msg.listRow", name, s.accepted ? Lang.raw("el.word.accepted")
                    : Lang.raw("el.word.pending"), s.banned.size(), s.suspect ? "*" : ""), false);
        }
        return 1;
    }

    private static int invite(CommandSourceStack src, String name) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.invite(p, name);
        return 1;
    }

    private static int accept(CommandSourceStack src, String ownerName) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        UUID owner = findShared(p, ownerName);
        if (owner == null) {
            src.sendSuccess(() -> Lang.err("el.msg.noInvite"), false);
            return 0;
        }
        SharedChests.accept(p, owner, ownerName);
        return 1;
    }

    private static int reject(CommandSourceStack src, String ownerName) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        UUID owner = findShared(p, ownerName);
        if (owner == null) {
            src.sendSuccess(() -> Lang.err("el.msg.noInvite"), false);
            return 0;
        }
        SharedChests.reject(p, owner, ownerName);
        return 1;
    }

    private static int leave(CommandSourceStack src, String ownerName) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        UUID owner = findShared(p, ownerName);
        if (owner == null) {
            src.sendSuccess(() -> Lang.err("el.msg.notShared"), false);
            return 0;
        }
        SharedChests.leave(p, owner, ownerName);
        return 1;
    }

    private static int revoke(CommandSourceStack src, String name) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.revoke(p, name);
        return 1;
    }

    private static int ban(CommandSourceStack src, String name, String item) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        String id = item;
        if ("held".equalsIgnoreCase(item)) {
            ItemStack held = p.getMainHandItem();
            if (held.isEmpty()) {
                src.sendSuccess(() -> Lang.err("el.msg.holdItem"), false);
                return 0;
            }
            id = SharedChests.itemId(held);
        }
        SharedChests.ban(p, name, id);
        return 1;
    }

    private static int unban(CommandSourceStack src, String name, String item) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.unban(p, name, item);
        return 1;
    }

    private static int bans(CommandSourceStack src, String name) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        EnderLinkData.Chest chest = SharedChests.ownChest(p);
        for (EnderLinkData.Share s : chest.shares.values()) {
            if (s.name != null && s.name.equalsIgnoreCase(name)) {
                src.sendSuccess(() -> Lang.accent("el.msg.bansHead", name, s.banned.size()), false);
                for (String id : s.sortedBans()) {
                    src.sendSuccess(() -> Lang.tip("el.msg.bansRow", id), false);
                }
                return 1;
            }
        }
        src.sendSuccess(() -> Lang.err("el.msg.noMember", name), false);
        return 0;
    }

    private static int trust(CommandSourceStack src, String name) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.trust(p, name);
        return 1;
    }

    private static int importVanilla(CommandSourceStack src) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.importVanilla(p);
        return 1;
    }

    private static int restore(CommandSourceStack src, boolean force) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.restore(p, force);
        return 1;
    }

    private static int backups(CommandSourceStack src) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.listBackups(p);
        return 1;
    }

    private static int ui(CommandSourceStack src, String action) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        Net.action(action, new CompoundTag());
        return 1;
    }

    private static int configList(CommandSourceStack src) {
        StringBuilder sb = new StringBuilder();
        for (String k : Config.ALL) {
            if (sb.length() > 0) {
                sb.append("  ");
            }
            sb.append(k).append('=').append(Config.get(k));
        }
        src.sendSuccess(() -> Lang.tip("el.msg.configList", sb.toString()), false);
        return 1;
    }

    private static int configSet(CommandSourceStack src, String key) {
        if ("ui".equalsIgnoreCase(key)) {
            return ui(src, "uiConfig");
        }
        if (!Config.valid(key)) {
            src.sendSuccess(() -> Lang.err("el.msg.configUnknown", key), false);
            return 0;
        }
        String value = Config.toggle(key);
        src.sendSuccess(() -> Lang.ok("el.msg.configSet", key, value), false);
        ServerPlayer p = player(src);
        if (p != null) {
            SharedChests.syncTo(p);
        }
        return 1;
    }

    private static int identity(CommandSourceStack src) {
        ServerPlayer p = player(src);
        if (p == null) {
            return 0;
        }
        String token = Ids.token(p.getUUID());
        src.sendSuccess(() -> Lang.tip("el.msg.identityShort", Ids.shortToken(token).isEmpty() ? "-"
                : Ids.shortToken(token), p.getName().getString()), false);
        src.sendSuccess(() -> Lang.tip("el.msg.identityMachine", com.enderlink.identity.Machine.fingerprint()), false);
        return 1;
    }

    // ------------------------------------------------------------ 辅助

    private static ServerPlayer player(CommandSourceStack src) {
        Entity e;
        try {
            e = src.getEntityOrException();
        } catch (CommandSyntaxException ex) {
            src.sendSuccess(() -> Lang.err("el.msg.playerOnly"), false);
            return null;
        }
        if (e instanceof ServerPlayer) {
            return (ServerPlayer) e;
        }
        return null;
    }

    private static UUID findOwner(ServerPlayer p, String name) {
        EnderLinkData all = EnderLinkData.get(p.level().getServer());
        for (java.util.Map.Entry<UUID, EnderLinkData.Chest> e : all.chests.entrySet()) {
            EnderLinkData.Share s = e.getValue().shares.get(p.getUUID());
            if (s != null && s.name != null && s.name.equalsIgnoreCase(name)) {
                return e.getKey();
            }
        }
        ServerPlayer online = p.level().getServer().getPlayerList().getPlayerByName(name);
        return online == null ? null : online.getUUID();
    }

    private static UUID findShared(ServerPlayer p, String name) {
        EnderLinkData all = EnderLinkData.get(p.level().getServer());
        for (java.util.Map.Entry<UUID, EnderLinkData.Chest> e : all.chests.entrySet()) {
            EnderLinkData.Share s = e.getValue().shares.get(p.getUUID());
            if (s == null) {
                continue;
            }
            if (s.name != null && s.name.equalsIgnoreCase(name)) {
                return e.getKey();
            }
            ServerPlayer online = p.level().getServer().getPlayerList().getPlayer(e.getKey());
            if (online != null && online.getName().getString().equalsIgnoreCase(name)) {
                return e.getKey();
            }
        }
        return null;
    }

    private static SuggestionProvider<CommandSourceStack> openTargets() {
        return (ctx, builder) -> {
            ServerPlayer p = player(ctx.getSource());
            if (p != null) {
                EnderLinkData all = EnderLinkData.get(p.level().getServer());
                for (java.util.Map.Entry<UUID, EnderLinkData.Chest> e : all.chests.entrySet()) {
                    EnderLinkData.Share s = e.getValue().shares.get(p.getUUID());
                    if (s != null && s.accepted && s.name != null && !s.name.isEmpty()) {
                        builder.suggest(s.name);
                    }
                }
            }
            return builder.buildFuture();
        };
    }

    private static SuggestionProvider<CommandSourceStack> sharedTargets() {
        return openTargets();
    }

    static Collection<String> names(List<String> list) {
        return list;
    }
}
