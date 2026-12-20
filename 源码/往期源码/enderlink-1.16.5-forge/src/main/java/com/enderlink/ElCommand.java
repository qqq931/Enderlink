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

import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.ITextComponent;

/** /enderlink（别名 /el）—— 不打开界面也能把功能用完。 */
public final class ElCommand {

    private ElCommand() {
    }

    private static final SuggestionProvider<CommandSource> MEMBERS = (ctx, builder) -> {
        ServerPlayerEntity p = player(ctx.getSource());
        if (p != null) {
            for (String name : SharedChests.memberNames(p)) {
                builder.suggest(name);
            }
        }
        return builder.buildFuture();
    };

    public static void register(CommandDispatcher<CommandSource> dispatcher) {
        LiteralArgumentBuilder<CommandSource> root = Commands.literal("enderlink").then(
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

        com.mojang.brigadier.tree.LiteralCommandNode<CommandSource> node = dispatcher.register(root);
        dispatcher.register(Commands.literal("el").redirect(node));
    }

    // ------------------------------------------------------------ 执行体

    private static int help(CommandSource src) {
        src.sendSuccess(Lang.accent("el.help.header"), false);
        for (String key : new String[]{"el.help.open", "el.help.list", "el.help.invite", "el.help.accept",
                "el.help.reject", "el.help.leave", "el.help.revoke", "el.help.ban", "el.help.unban",
                "el.help.bans", "el.help.trust", "el.help.import", "el.help.manage", "el.help.config",
                "el.help.id"}) {
            src.sendSuccess(Lang.tip(key), false);
        }
        return 1;
    }

    private static int openOwn(CommandSource src) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        CompoundNBT d = new CompoundNBT();
        Net.action("openOwn", d);
        return 1;
    }

    private static int open(CommandSource src, String ownerName) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        UUID owner = findOwner(p, ownerName);
        if (owner == null) {
            src.sendSuccess(Lang.err("el.msg.notShared"), false);
            return 0;
        }
        CompoundNBT d = new CompoundNBT();
        d.putString("owner", owner.toString());
        Net.action("open", d);
        return 1;
    }

    private static int list(CommandSource src) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        EnderLinkData.Chest chest = SharedChests.ownChest(p);
        src.sendSuccess(Lang.accent("el.msg.listHead", chest.usedStacks(), 27), false);
        for (EnderLinkData.Share s : chest.shares.values()) {
            String name = s.name == null || s.name.isEmpty() ? "?" : s.name;
            src.sendSuccess(Lang.tip("el.msg.listRow", name, s.accepted ? Lang.raw("el.word.accepted")
                    : Lang.raw("el.word.pending"), s.banned.size(), s.suspect ? "*" : ""), false);
        }
        return 1;
    }

    private static int invite(CommandSource src, String name) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.invite(p, name);
        return 1;
    }

    private static int accept(CommandSource src, String ownerName) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        UUID owner = findShared(p, ownerName);
        if (owner == null) {
            src.sendSuccess(Lang.err("el.msg.noInvite"), false);
            return 0;
        }
        SharedChests.accept(p, owner, ownerName);
        return 1;
    }

    private static int reject(CommandSource src, String ownerName) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        UUID owner = findShared(p, ownerName);
        if (owner == null) {
            src.sendSuccess(Lang.err("el.msg.noInvite"), false);
            return 0;
        }
        SharedChests.reject(p, owner, ownerName);
        return 1;
    }

    private static int leave(CommandSource src, String ownerName) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        UUID owner = findShared(p, ownerName);
        if (owner == null) {
            src.sendSuccess(Lang.err("el.msg.notShared"), false);
            return 0;
        }
        SharedChests.leave(p, owner, ownerName);
        return 1;
    }

    private static int revoke(CommandSource src, String name) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.revoke(p, name);
        return 1;
    }

    private static int ban(CommandSource src, String name, String item) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        String id = item;
        if ("held".equalsIgnoreCase(item)) {
            ItemStack held = p.getMainHandItem();
            if (held.isEmpty()) {
                src.sendSuccess(Lang.err("el.msg.holdItem"), false);
                return 0;
            }
            id = SharedChests.itemId(held);
        }
        SharedChests.ban(p, name, id);
        return 1;
    }

    private static int unban(CommandSource src, String name, String item) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.unban(p, name, item);
        return 1;
    }

    private static int bans(CommandSource src, String name) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        EnderLinkData.Chest chest = SharedChests.ownChest(p);
        for (EnderLinkData.Share s : chest.shares.values()) {
            if (s.name != null && s.name.equalsIgnoreCase(name)) {
                src.sendSuccess(Lang.accent("el.msg.bansHead", name, s.banned.size()), false);
                for (String id : s.sortedBans()) {
                    src.sendSuccess(Lang.tip("el.msg.bansRow", id), false);
                }
                return 1;
            }
        }
        src.sendSuccess(Lang.err("el.msg.noMember", name), false);
        return 0;
    }

    private static int trust(CommandSource src, String name) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.trust(p, name);
        return 1;
    }

    private static int importVanilla(CommandSource src) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        SharedChests.importVanilla(p);
        return 1;
    }

    private static int ui(CommandSource src, String action) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        Net.action(action, new CompoundNBT());
        return 1;
    }

    private static int configList(CommandSource src) {
        StringBuilder sb = new StringBuilder();
        for (String k : Config.ALL) {
            if (sb.length() > 0) {
                sb.append("  ");
            }
            sb.append(k).append('=').append(Config.get(k));
        }
        src.sendSuccess(Lang.tip("el.msg.configList", sb.toString()), false);
        return 1;
    }

    private static int configSet(CommandSource src, String key) {
        if ("ui".equalsIgnoreCase(key)) {
            return ui(src, "uiConfig");
        }
        if (!Config.valid(key)) {
            src.sendSuccess(Lang.err("el.msg.configUnknown", key), false);
            return 0;
        }
        String value = Config.toggle(key);
        src.sendSuccess(Lang.ok("el.msg.configSet", key, value), false);
        ServerPlayerEntity p = player(src);
        if (p != null) {
            SharedChests.syncTo(p);
        }
        return 1;
    }

    private static int identity(CommandSource src) {
        ServerPlayerEntity p = player(src);
        if (p == null) {
            return 0;
        }
        String token = Ids.token(p.getUUID());
        src.sendSuccess(Lang.tip("el.msg.identityShort", Ids.shortToken(token).isEmpty() ? "-"
                : Ids.shortToken(token), p.getName().getString()), false);
        src.sendSuccess(Lang.tip("el.msg.identityMachine", com.enderlink.identity.Machine.fingerprint()), false);
        return 1;
    }

    // ------------------------------------------------------------ 辅助

    private static ServerPlayerEntity player(CommandSource src) {
        Entity e;
        try {
            e = src.getEntityOrException();
        } catch (CommandSyntaxException ex) {
            src.sendSuccess(Lang.err("el.msg.playerOnly"), false);
            return null;
        }
        if (e instanceof ServerPlayerEntity) {
            return (ServerPlayerEntity) e;
        }
        return null;
    }

    private static UUID findOwner(ServerPlayerEntity p, String name) {
        EnderLinkData all = EnderLinkData.get(p.server);
        for (java.util.Map.Entry<UUID, EnderLinkData.Chest> e : all.chests.entrySet()) {
            EnderLinkData.Share s = e.getValue().shares.get(p.getUUID());
            if (s != null && s.name != null && s.name.equalsIgnoreCase(name)) {
                return e.getKey();
            }
        }
        ServerPlayerEntity online = p.server.getPlayerList().getPlayerByName(name);
        return online == null ? null : online.getUUID();
    }

    private static UUID findShared(ServerPlayerEntity p, String name) {
        EnderLinkData all = EnderLinkData.get(p.server);
        for (java.util.Map.Entry<UUID, EnderLinkData.Chest> e : all.chests.entrySet()) {
            EnderLinkData.Share s = e.getValue().shares.get(p.getUUID());
            if (s == null) {
                continue;
            }
            if (s.name != null && s.name.equalsIgnoreCase(name)) {
                return e.getKey();
            }
            ServerPlayerEntity online = p.server.getPlayerList().getPlayer(e.getKey());
            if (online != null && online.getName().getString().equalsIgnoreCase(name)) {
                return e.getKey();
            }
        }
        return null;
    }

    private static SuggestionProvider<CommandSource> openTargets() {
        return (ctx, builder) -> {
            ServerPlayerEntity p = player(ctx.getSource());
            if (p != null) {
                EnderLinkData all = EnderLinkData.get(p.server);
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

    private static SuggestionProvider<CommandSource> sharedTargets() {
        return openTargets();
    }

    static Collection<String> names(List<String> list) {
        return list;
    }
}
