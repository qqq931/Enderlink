package com.enderlink;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import com.enderlink.data.ChestData;
import com.enderlink.data.EnderLinkData;
import com.enderlink.data.ShareEntry;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;

/** /enderlink —— 尽量让所有功能都能脱离界面使用。 */
public class CommandEnderLink extends CommandBase {

    @Override
    public String getName() {
        return "enderlink";
    }

    @Override
    public List<String> getAliases() {
        return Arrays.asList("el");
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/enderlink help";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (!(sender instanceof EntityPlayerMP)) {
            sender.sendMessage(new TextComponentString("[EnderLink] 仅玩家可用"));
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) sender;
        String sub = args.length == 0 ? "ui" : args[0].toLowerCase();

        switch (sub) {
            case "help":
                help(p);
                break;
            case "ui":
            case "menu": {
                String screen = args.length >= 2 ? args[1].toLowerCase() : "list";
                if ("manage".equals(screen)) {
                    com.enderlink.net.Net.action("uiManage", new net.minecraft.nbt.NBTTagCompound());
                } else if ("config".equals(screen)) {
                    com.enderlink.net.Net.action("uiConfig", new net.minecraft.nbt.NBTTagCompound());
                } else if ("help".equals(screen)) {
                    com.enderlink.net.Net.action("uiHelp", new net.minecraft.nbt.NBTTagCompound());
                } else {
                    com.enderlink.net.Net.action("uiList", new net.minecraft.nbt.NBTTagCompound());
                }
                break;
            }
            case "open": {
                if (args.length >= 2) {
                    UUID owner = ownerByName(p, args[1]);
                    if (owner == null) {
                        p.sendMessage(Lang.err("el.msg.notShared", args[1]));
                        return;
                    }
                    SharedChests.open(p, owner, args[1]);
                } else {
                    SharedChests.openOwn(p);
                }
                break;
            }
            case "list": {
                SharedChests.syncTo(p);
                listShares(p);
                break;
            }
            case "invite":
                need(p, args, 2, "/enderlink invite <玩家>");
                SharedChests.invite(p, args[1]);
                break;
            case "accept": {
                need(p, args, 2, "/enderlink accept <玩家>");
                UUID owner = ownerByName(p, args[1]);
                if (owner == null) {
                    p.sendMessage(Lang.err("el.msg.notInvited", args[1]));
                    return;
                }
                SharedChests.accept(p, owner, args[1]);
                break;
            }
            case "reject": {
                need(p, args, 2, "/enderlink reject <玩家>");
                UUID owner = ownerByName(p, args[1]);
                if (owner == null) {
                    p.sendMessage(Lang.err("el.msg.notInvited", args[1]));
                    return;
                }
                SharedChests.reject(p, owner, args[1]);
                break;
            }
            case "leave": {
                need(p, args, 2, "/enderlink leave <玩家>");
                UUID owner = ownerByName(p, args[1]);
                if (owner == null) {
                    p.sendMessage(Lang.err("el.msg.notShared", args[1]));
                    return;
                }
                SharedChests.leave(p, owner, args[1]);
                break;
            }
            case "revoke":
                need(p, args, 2, "/enderlink revoke <玩家>");
                SharedChests.revoke(p, args[1]);
                break;
            case "ban": {
                need(p, args, 2, "/enderlink ban <玩家> [物品|hand]");
                String item;
                if (args.length >= 3) {
                    item = args[2].equalsIgnoreCase("hand") ? SharedChests.itemKey(p.getHeldItemMainhand())
                            : (args[2].contains(":") ? args[2] : "minecraft:" + args[2]);
                } else {
                    item = SharedChests.itemKey(p.getHeldItemMainhand());
                }
                if (item == null || item.isEmpty() || "minecraft:air".equals(item)) {
                    p.sendMessage(Lang.err("el.msg.needItem"));
                    return;
                }
                SharedChests.ban(p, args[1], item);
                break;
            }
            case "unban": {
                need(p, args, 3, "/enderlink unban <玩家> <物品>");
                String item = args[2].equalsIgnoreCase("hand") ? SharedChests.itemKey(p.getHeldItemMainhand())
                        : (args[2].contains(":") ? args[2] : "minecraft:" + args[2]);
                SharedChests.unban(p, args[1], item);
                break;
            }
            case "bans": {
                need(p, args, 2, "/enderlink bans <玩家>");
                showBans(p, args[1]);
                break;
            }
            case "trust":
                need(p, args, 2, "/enderlink trust <玩家>");
                SharedChests.trust(p, args[1]);
                break;
            case "import":
                SharedChests.importVanilla(p);
                break;
            case "manage":
                com.enderlink.net.Net.action("uiManage", new net.minecraft.nbt.NBTTagCompound());
                break;
            case "config": {
                if (args.length >= 2 && "ui".equalsIgnoreCase(args[1])) {
                    com.enderlink.net.Net.action("uiConfig", new net.minecraft.nbt.NBTTagCompound());
                } else if (args.length >= 2) {
                    Config.toggle(args[1]);
                    p.sendMessage(Lang.ok("el.msg.configSet", args[1], String.valueOf(Config.get(args[1]))));
                    SharedChests.syncTo(p);
                } else {
                    StringBuilder sb = new StringBuilder();
                    for (String k : ConfigKeys.ALL) {
                        sb.append(k).append('=').append(Config.get(k)).append(' ');
                    }
                    p.sendMessage(Lang.tip("el.msg.configList", sb.toString().trim()));
                }
                break;
            }
            case "id": {
                String tok = com.enderlink.identity.Ids.shortToken(com.enderlink.identity.Ids.token(p.getUniqueID()));
                p.sendMessage(Lang.tip("el.msg.identityShort", tok.isEmpty() ? "-" : tok, p.getName()));
                break;
            }
            default:
                help(p);
        }
    }

    private void help(EntityPlayerMP p) {
        p.sendMessage(Lang.color(Lang.t("el.help.header"), TextFormatting.AQUA));
        for (String key : new String[]{"el.help.open", "el.help.list", "el.help.invite", "el.help.accept",
                "el.help.leave", "el.help.revoke", "el.help.ban", "el.help.unban", "el.help.import",
                "el.help.trust", "el.help.config", "el.help.id"}) {
            p.sendMessage(Lang.tip(key));
        }
    }

    private void listShares(EntityPlayerMP p) {
        EnderLinkData data = SharedChests.data(p);
        p.sendMessage(Lang.color(Lang.t("el.msg.listHeader"), TextFormatting.AQUA));
        for (ChestData c : data.chests.values()) {
            ShareEntry e = c.findShare(p.getUniqueID());
            if (e != null) {
                p.sendMessage(Lang.tip("el.msg.listLine", c.ownerName,
                        e.accepted ? "OK" : "PENDING", e.banned.size()));
            }
        }
        ChestData own = data.chest(p.getUniqueID(), p.getName());
        for (ShareEntry e : own.shares.values()) {
            p.sendMessage(Lang.tip("el.msg.listOwnerLine", e.name,
                    e.accepted ? "OK" : "PENDING", e.banned.size()));
        }
    }

    private void showBans(EntityPlayerMP p, String name) {
        ChestData c = SharedChests.data(p).chest(p.getUniqueID(), p.getName());
        ShareEntry target = null;
        for (ShareEntry e : c.shares.values()) {
            if (e.name != null && e.name.equalsIgnoreCase(name)) {
                target = e;
                break;
            }
        }
        if (target == null) {
            p.sendMessage(Lang.err("el.msg.notShared", name));
            return;
        }
        if (target.banned.isEmpty()) {
            p.sendMessage(Lang.tip("el.msg.bansEmpty", name));
            return;
        }
        for (String key : target.banned) {
            p.sendMessage(Lang.tip("el.msg.banLine", SharedChests.itemDisplay(key), key));
        }
    }

    private void need(ICommandSender p, String[] args, int n, String usage) throws CommandException {
        if (args.length < n) {
            throw new CommandException(usage);
        }
    }

    private UUID ownerByName(EntityPlayerMP p, String name) {
        for (ChestData c : SharedChests.data(p).chests.values()) {
            if (c.ownerName != null && c.ownerName.equalsIgnoreCase(name)) {
                return c.owner;
            }
        }
        EntityPlayerMP online = p.mcServer.getPlayerList().getPlayerByUsername(name);
        return online == null ? null : online.getUniqueID();
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, "help", "open", "list", "invite", "accept", "reject",
                    "leave", "revoke", "ban", "unban", "bans", "trust", "import", "manage", "config", "id");
        }
        if (args.length == 2 && !"config".equalsIgnoreCase(args[0])) {
            List<String> names = new ArrayList<>();
            for (EntityPlayerMP p : server.getPlayerList().getPlayers()) {
                names.add(p.getName());
            }
            return getListOfStringsMatchingLastWord(args, names);
        }
        if (args.length == 2 && "config".equalsIgnoreCase(args[0])) {
            return getListOfStringsMatchingLastWord(args, ConfigKeys.ALL);
        }
        return new ArrayList<>();
    }
}
