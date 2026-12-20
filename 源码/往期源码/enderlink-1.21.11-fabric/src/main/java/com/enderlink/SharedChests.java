package com.enderlink;


import net.minecraft.registry.Registries;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.enderlink.data.ChestBackup;
import com.enderlink.data.EnderLinkData;
import com.enderlink.identity.Ids;
import com.enderlink.identity.Machine;
import com.enderlink.net.Net;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.text.Text;
import net.minecraft.text.Text;
import net.minecraft.nbt.NbtElement;
import net.minecraft.registry.RegistryWrapper;
import net.fabricmc.loader.api.FabricLoader;


/** 服务端共享逻辑：邀请、开箱、禁取、导入、同步。 */
public final class SharedChests {

    private SharedChests() {
    }

    private static EnderLinkData data(ServerPlayerEntity p) {
        return EnderLinkData.get(p.getEntityWorld().getServer());
    }

    private static void dirty(ServerPlayerEntity p) {
        data(p).setChanged();
    }

    // ---------------------------------------------------------------- 同步

    public static void syncTo(ServerPlayerEntity p) {
        EnderLinkData all = data(p);
        NbtCompound root = new NbtCompound();

        EnderLinkData.Chest own = all.find(p.getUuid());
        NbtCompound ownTag = new NbtCompound();
        ownTag.putInt("used", own == null ? 0 : own.usedStacks());
        ownTag.putInt("total", 27);
        ownTag.putString("name", p.getName().getString());
        NbtList members = new NbtList();
        if (own != null) {
            for (Map.Entry<UUID, EnderLinkData.Share> e : own.shares.entrySet()) {
                NbtCompound m = memberTag(p, e.getKey(), e.getValue());
                members.add(m);
            }
        }
        ownTag.put("members", members);
        root.put("own", ownTag);

        NbtList shared = new NbtList();
        for (Map.Entry<UUID, EnderLinkData.Chest> e : all.chests.entrySet()) {
            UUID owner = e.getKey();
            if (owner.equals(p.getUuid())) {
                continue;
            }
            EnderLinkData.Share s = e.getValue().shares.get(p.getUuid());
            if (s == null || !s.accepted) {
                continue;
            }
            NbtCompound tag = new NbtCompound();
            tag.putString("owner", owner.toString());
            tag.putString("name", nameOf(p, owner));
            tag.putInt("used", e.getValue().usedStacks());
            tag.putBoolean("suspect", s.suspect);
            shared.add(tag);
        }
        root.put("shared", shared);

        NbtCompound cfg = new NbtCompound();
        for (String k : Config.ALL) {
            cfg.putString(k, Config.get(k));
        }
        root.put("config", cfg);

        Net.send(p, Net.SYNC, root);
    }

    private static NbtCompound memberTag(ServerPlayerEntity viewer, UUID uuid, EnderLinkData.Share s) {
        NbtCompound m = new NbtCompound();
        m.putString("uuid", uuid.toString());
        m.putString("name", nameOf(viewer, uuid));
        m.putBoolean("accepted", s.accepted);
        m.putBoolean("suspect", s.suspect);
        m.putInt("bans", s.banned.size());
        NbtList bans = new NbtList();
        for (String id : s.sortedBans()) {
            NbtCompound b = new NbtCompound();
            b.putString("id", id);
            bans.add(b);
        }
        m.put("list", bans);
        return m;
    }

    private static String nameOf(ServerPlayerEntity viewer, UUID uuid) {
        ServerPlayerEntity online = viewer.getEntityWorld().getServer().getPlayerManager().getPlayer(uuid);
        if (online != null) {
            return online.getName().getString();
        }
        EnderLinkData all = data(viewer);
        for (EnderLinkData.Chest c : all.chests.values()) {
            EnderLinkData.Share s = c.shares.get(uuid);
            if (s != null && s.name != null && !s.name.isEmpty()) {
                return s.name;
            }
        }
        String raw = uuid.toString();
        return raw.length() > 8 ? raw.substring(0, 8) : raw;
    }

    // ---------------------------------------------------------------- 开箱

    public static void openOwn(ServerPlayerEntity p) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUuid());
        openFor(p, p.getUuid(), p.getName().getString(), true, chest);
    }

    public static void open(ServerPlayerEntity p, UUID owner) {
        if (owner == null || owner.equals(new UUID(0L, 0L))) {
            p.sendMessage(Lang.err("el.msg.noChest"));
            return;
        }
        if (owner.equals(p.getUuid())) {
            openOwn(p);
            return;
        }
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(owner);
        if (chest == null) {
            p.sendMessage(Lang.err("el.msg.noChest"));
            return;
        }
        EnderLinkData.Share s = chest.shares.get(p.getUuid());
        if (s == null || !s.accepted) {
            p.sendMessage(Lang.err("el.msg.notShared"));
            return;
        }
        if (!identityOk(p, chest, s)) {
            return;
        }
        openFor(p, owner, nameOf(p, owner), false, chest);
    }

    /** 身份校验：凭证不符就拦下并登记换机申请，主人可在对方离线时批准。 */
    private static boolean identityOk(ServerPlayerEntity p, EnderLinkData.Chest chest, EnderLinkData.Share s) {
        if (!Config.bool("requireIdentity")) {
            return true;
        }
        String token = Ids.token(p.getUuid());
        if (token == null || token.isEmpty()) {
            p.sendMessage(Lang.err("el.msg.identityMissing"));
            return false;
        }
        if (s.boundToken == null || s.boundToken.isEmpty()) {
            s.boundToken = token;
            s.suspect = false;
            dirty(p);
            return true;
        }
        if (s.boundToken.equals(token)) {
            s.suspect = false;
            return true;
        }
        s.pendingToken = token;
        s.pendingAccount = p.getName().getString();
        s.suspect = true;
        dirty(p);
        p.sendMessage(Lang.err("el.msg.identityMismatch"));
        ServerPlayerEntity owner = p.getEntityWorld().getServer().getPlayerManager().getPlayer(ownerOf(chest, p));
        return false;
    }

    private static UUID ownerOf(EnderLinkData.Chest chest, ServerPlayerEntity viewer) {
        EnderLinkData all = data(viewer);
        for (Map.Entry<UUID, EnderLinkData.Chest> e : all.chests.entrySet()) {
            if (e.getValue() == chest) {
                return e.getKey();
            }
        }
        return new UUID(0L, 0L);
    }

    private static void openFor(ServerPlayerEntity p, UUID owner, String ownerName, boolean own,
                                final EnderLinkData.Chest chest) {
        final ModContainers.ServerInv inv = new ModContainers.ServerInv(chest);
        net.minecraft.screen.NamedScreenHandlerFactory factory = new net.minecraft.screen.NamedScreenHandlerFactory() {
            @Override
            public Text getDisplayName() {
                return Text.literal(ownerName);
            }

            @Override
            public net.minecraft.screen.ScreenHandler createMenu(int id, PlayerInventory pinv,
                                                                 net.minecraft.entity.player.PlayerEntity player) {
                return new ContainerEnderLink(id, pinv, owner, ownerName, own, inv, p);
            }
        };
        // 先把“这次开的是谁的箱子”发给客户端，客户端据它构造同名界面
        NbtCompound tag = new NbtCompound();
        tag.putString("owner", owner.toString());
        tag.putString("name", ownerName == null ? "" : ownerName);
        tag.putBoolean("own", own);
        Net.send(p, Net.OPEN, tag);
        p.openHandledScreen(factory);
    }

    // ---------------------------------------------------------------- 成员

    public static void invite(ServerPlayerEntity p, String targetName) {
        if (!Config.bool("shareEnabled")) {
            p.sendMessage(Lang.err("el.msg.shareDisabled"));
            return;
        }
        ServerPlayerEntity target = p.getEntityWorld().getServer().getPlayerManager().getPlayer(targetName);
        if (target == null) {
            p.sendMessage(Lang.err("el.msg.playerOffline", targetName));
            return;
        }
        if (target.getUuid().equals(p.getUuid())) {
            p.sendMessage(Lang.err("el.msg.selfInvite"));
            return;
        }
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUuid());
        EnderLinkData.Share s = chest.share(target.getUuid());
        s.name = target.getName().getString();
        if (s.accepted) {
            p.sendMessage(Lang.warn("el.msg.alreadyMember", s.name));
            return;
        }
        dirty(p);
        p.sendMessage(Lang.ok("el.msg.inviteSent", s.name));
        NbtCompound tag = new NbtCompound();
        tag.putString("owner", p.getUuid().toString());
        tag.putString("name", p.getName().getString());
        target.sendMessage(Lang.accent("el.msg.inviteReceived", p.getName().getString()));
        syncTo(target);
    }

    public static void accept(ServerPlayerEntity p, UUID owner, String ownerName) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(owner);
        if (chest == null) {
            p.sendMessage(Lang.err("el.msg.noChest"));
            return;
        }
        EnderLinkData.Share s = chest.shares.get(p.getUuid());
        if (s == null) {
            p.sendMessage(Lang.err("el.msg.noInvite"));
            return;
        }
        s.accepted = true;
        s.name = p.getName().getString();
        if (s.boundToken == null || s.boundToken.isEmpty()) {
            s.boundToken = Ids.token(p.getUuid());
        }
        dirty(p);
        p.sendMessage(Lang.ok("el.msg.accepted", ownerName));
        ServerPlayerEntity ownerPlayer = p.getEntityWorld().getServer().getPlayerManager().getPlayer(owner);
        if (ownerPlayer != null) {
            ownerPlayer.sendMessage(Lang.tip("el.msg.memberJoined", p.getName().getString()));
            syncTo(ownerPlayer);
        }
        syncTo(p);
    }

    public static void reject(ServerPlayerEntity p, UUID owner, String ownerName) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(owner);
        if (chest != null) {
            EnderLinkData.Share s = chest.shares.get(p.getUuid());
            if (s != null && !s.accepted) {
                chest.shares.remove(p.getUuid());
                dirty(p);
            }
        }
        p.sendMessage(Lang.tip("el.msg.rejected", ownerName));
        syncTo(p);
    }

    public static void revoke(ServerPlayerEntity p, String targetName) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(p.getUuid());
        if (chest == null) {
            return;
        }
        UUID found = null;
        for (Map.Entry<UUID, EnderLinkData.Share> e : chest.shares.entrySet()) {
            if (e.getValue().name != null && e.getValue().name.equalsIgnoreCase(targetName)) {
                found = e.getKey();
                break;
            }
        }
        if (found == null) {
            p.sendMessage(Lang.err("el.msg.noMember", targetName));
            return;
        }
        chest.shares.remove(found);
        dirty(p);
        p.sendMessage(Lang.ok("el.msg.revoked", targetName));
        ServerPlayerEntity other = p.getEntityWorld().getServer().getPlayerManager().getPlayer(found);
        if (other != null) {
            other.sendMessage(Lang.warn("el.msg.removed", p.getName().getString()));
            syncTo(other);
        }
        syncTo(p);
    }

    public static void leave(ServerPlayerEntity p, UUID owner, String ownerName) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(owner);
        if (chest != null) {
            chest.shares.remove(p.getUuid());
            dirty(p);
        }
        p.sendMessage(Lang.tip("el.msg.left", ownerName));
        syncTo(p);
    }

    public static void trust(ServerPlayerEntity p, String targetName) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(p.getUuid());
        if (chest == null) {
            return;
        }
        for (Map.Entry<UUID, EnderLinkData.Share> e : chest.shares.entrySet()) {
            EnderLinkData.Share s = e.getValue();
            if (s.name != null && s.name.equalsIgnoreCase(targetName)) {
                if (s.pendingToken == null || s.pendingToken.isEmpty()) {
                    p.sendMessage(Lang.warn("el.msg.noPending", targetName));
                    return;
                }
                s.boundToken = s.pendingToken;
                s.pendingToken = "";
                s.pendingAccount = "";
                s.suspect = false;
                dirty(p);
                p.sendMessage(Lang.ok("el.msg.trusted", targetName));
                ServerPlayerEntity other = p.getEntityWorld().getServer().getPlayerManager().getPlayer(e.getKey());
                if (other != null) {
                    syncTo(other);
                }
                syncTo(p);
                return;
            }
        }
        p.sendMessage(Lang.err("el.msg.noMember", targetName));
    }

    public static void ban(ServerPlayerEntity p, String targetName, String itemId) {
        if (!Config.bool("banEnabled")) {
            p.sendMessage(Lang.err("el.msg.banDisabled"));
            return;
        }
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUuid());
        for (Map.Entry<UUID, EnderLinkData.Share> e : chest.shares.entrySet()) {
            if (e.getValue().name != null && e.getValue().name.equalsIgnoreCase(targetName)) {
                e.getValue().ban(itemId);
                dirty(p);
                p.sendMessage(Lang.ok("el.msg.banned", targetName, itemId));
                ServerPlayerEntity other = p.getEntityWorld().getServer().getPlayerManager().getPlayer(e.getKey());
                if (other != null) {
                    syncTo(other);
                }
                syncTo(p);
                return;
            }
        }
        p.sendMessage(Lang.err("el.msg.noMember", targetName));
    }

    public static void unban(ServerPlayerEntity p, String targetName, String itemId) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUuid());
        for (Map.Entry<UUID, EnderLinkData.Share> e : chest.shares.entrySet()) {
            if (e.getValue().name != null && e.getValue().name.equalsIgnoreCase(targetName)) {
                e.getValue().unban(itemId);
                dirty(p);
                p.sendMessage(Lang.ok("el.msg.unbanned", targetName, itemId));
                ServerPlayerEntity other = p.getEntityWorld().getServer().getPlayerManager().getPlayer(e.getKey());
                if (other != null) {
                    syncTo(other);
                }
                syncTo(p);
                return;
            }
        }
        p.sendMessage(Lang.err("el.msg.noMember", targetName));
    }

    // ---------------------------------------------------------------- 导入

    /** 把原版末影箱搬进共享箱：先备份，搬完复查数量，对不上就整体回滚。 */
    public static void importVanilla(ServerPlayerEntity p) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUuid());
        Inventory vanilla = p.getEnderChestInventory();

        RegistryWrapper.WrapperLookup lookup = p.getEntityWorld().getServer().getRegistryManager();

        int expected = 0;
        ItemStack[] original = new ItemStack[vanilla.size()];
        for (int i = 0; i < vanilla.size(); i++) {
            original[i] = vanilla.getStack(i).copy();
            expected += original[i].getCount();
        }
        if (expected == 0) {
            p.sendMessage(Lang.warn("el.msg.importEmpty"));
            return;
        }
        if (chest.freeSlots() == 0) {
            p.sendMessage(Lang.err("el.msg.importFull"));
            return;
        }

        ItemStack[] before = new ItemStack[27];
        for (int i = 0; i < 27; i++) {
            before[i] = chest.slots[i].copy();
        }

        NbtList srcItems = ChestBackup.itemsOf(original, lookup);
        if (ChestBackup.total(srcItems, lookup) != expected) {
            p.sendMessage(Lang.err("el.msg.importBackupFail"));
            EnderLink.LOG.warn("导入中止：快照件数与源箱不符（" + expected + "）");
            return;
        }

        NbtCompound backup = new NbtCompound();
        backup.putInt("version", ChestBackup.VERSION);
        backup.putString("reason", "import");
        backup.putString("player", p.getName().getString());
        backup.putString("uuid", p.getUuidAsString());
        backup.putLong("time", System.currentTimeMillis());
        backup.putInt("expected", expected);
        backup.put("before", srcItems);
        backup.put("keep", ChestBackup.itemsOf(before, lookup));

        File file = ChestBackup.write(p, backup);
        if (file == null) {
            p.sendMessage(Lang.err("el.msg.importBackupFail"));
            EnderLink.LOG.warn("导入中止：备份未通过回读校验，原版末影箱未改动");
            return;
        }

        int moved = 0;
        for (int i = 0; i < vanilla.size(); i++) {
            ItemStack stack = vanilla.getStack(i);
            if (stack.isEmpty()) {
                continue;
            }
            int left = chest.insert(stack);
            moved += stack.getCount() - left;
            if (left <= 0) {
                vanilla.setStack(i, ItemStack.EMPTY);
            } else {
                ItemStack rest = stack.copy();
                rest.setCount(left);
                vanilla.setStack(i, rest);
            }
        }
        vanilla.markDirty();
        p.currentScreenHandler.sendContentUpdates();

        int remain = 0;
        int slotsLeft = 0;
        for (int i = 0; i < vanilla.size(); i++) {
            ItemStack stack = vanilla.getStack(i);
            if (!stack.isEmpty()) {
                remain += stack.getCount();
                slotsLeft++;
            }
        }
        if (remain + moved != expected) {
            for (int i = 0; i < 27; i++) {
                chest.slots[i] = before[i];
            }
            dirty(p);
            p.sendMessage(Lang.err("el.msg.importFail"));
            EnderLink.LOG.warn("导入数量不符: 期望 " + expected + " 搬走 " + moved + " 剩余 " + remain);
            return;
        }
        if (slotsLeft > 0) {
            for (int i = 0; i < vanilla.size(); i++) {
                ItemStack stack = vanilla.getStack(i);
                if (!stack.isEmpty()) {
                    vanilla.setStack(i, ItemStack.EMPTY);
                }
            }
            vanilla.markDirty();
            p.currentScreenHandler.sendContentUpdates();
            for (int i = 0; i < vanilla.size(); i++) {
                if (!vanilla.getStack(i).isEmpty()) {
                    for (int j = 0; j < 27; j++) {
                        chest.slots[j] = before[j];
                    }
                    dirty(p);
                    p.sendMessage(Lang.err("el.msg.importFail"));
                    return;
                }
            }
        }
        // 搬完把结果补进快照：还原时靠它判断"共享箱有没有被动过"。
        backup.put("after", ChestBackup.itemsOf(chest.slots, lookup));
        if (!ChestBackup.rewrite(file, backup)) {
            EnderLink.LOG.warn("导入成功但 after 补写失败，本次无法一键还原: " + file.getName());
        }
        ChestBackup.audit(p, "import moved=" + moved + " remain=" + remain + " backup=" + file.getName());

        dirty(p);
        p.sendMessage(Lang.ok("el.msg.importDone", moved, remain));
        p.sendMessage(Lang.tip("el.msg.importBackedUp"));
        syncTo(p);
    }

    /**
     * 还原最近一次导入：共享箱退回导入前的样子，物品按原位回到原版末影箱。
     * <p>防刷靠两道闸：共享箱必须仍是导入后的样子、原版末影箱必须是空的；任一不符直接拒绝，
     * 只有显式 force 才继续，且会把末影箱里现有的东西先退回玩家。</p>
     */
    public static void restore(ServerPlayerEntity p, boolean force) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUuid());
        Inventory vanilla = p.getEnderChestInventory();
        RegistryWrapper.WrapperLookup lookup = p.getEntityWorld().getServer().getRegistryManager();

        File file = ChestBackup.latestRestorable(p);
        if (file == null) {
            p.sendMessage(Lang.err("el.msg.restoreNone"));
            return;
        }
        NbtCompound tag = ChestBackup.read(file);
        if (tag == null) {
            p.sendMessage(Lang.err("el.msg.restoreBroken"));
            return;
        }
        ItemStack[] original = ChestBackup.readItems(tag, "before", lookup, 27);
        ItemStack[] after = ChestBackup.readItems(tag, "after", lookup, 27);
        ItemStack[] keep = ChestBackup.readItems(tag, "keep", lookup, 27);

        boolean chestSame = ChestBackup.same(chest.slots, after);
        boolean vanillaEmpty = true;
        for (int i = 0; i < vanilla.size(); i++) {
            if (!vanilla.getStack(i).isEmpty()) {
                vanillaEmpty = false;
                break;
            }
        }

        if ((!chestSame || !vanillaEmpty) && !force) {
            if (!chestSame) {
                p.sendMessage(Lang.warn("el.msg.restoreChestChanged"));
            }
            if (!vanillaEmpty) {
                p.sendMessage(Lang.warn("el.msg.restoreEnderNotEmpty"));
            }
            p.sendMessage(Lang.tip("el.msg.restoreForceHint"));
            return;
        }

        if (force) {
            // 共享箱会退回导入前的样子，所以只把原版末影箱现有的东西还给玩家，避免凭空多一份。
            ItemStack[] now = new ItemStack[vanilla.size()];
            for (int i = 0; i < now.length; i++) {
                now[i] = vanilla.getStack(i).copy();
            }
            ChestBackup.giveBack(p, now);
            p.sendMessage(Lang.warn("el.msg.restoreForceGiveBack"));
        }

        for (int i = 0; i < 27; i++) {
            chest.slots[i] = i < keep.length ? keep[i].copy() : ItemStack.EMPTY;
        }
        chest.markChanged();
        for (int i = 0; i < vanilla.size(); i++) {
            vanilla.setStack(i, i < original.length ? original[i].copy() : ItemStack.EMPTY);
        }
        vanilla.markDirty();
        p.currentScreenHandler.sendContentUpdates();

        int count = ChestBackup.countItems(tag, "before", lookup);
        ChestBackup.markUsed(file, tag);
        ChestBackup.audit(p, "restore items=" + count + (force ? " force" : "") + " backup=" + file.getName());

        dirty(p);
        p.sendMessage(Lang.ok("el.msg.restoreDone", count));
        syncTo(p);
    }

    /** 列出该玩家的导入备份。 */
    public static void listBackups(ServerPlayerEntity p) {
        RegistryWrapper.WrapperLookup lookup = p.getEntityWorld().getServer().getRegistryManager();
        List<File> files = ChestBackup.list(p);
        if (files.isEmpty()) {
            p.sendMessage(Lang.tip("el.msg.backupsNone"));
            return;
        }
        p.sendMessage(Lang.accent("el.msg.backupsHead"));
        for (File f : files) {
            NbtCompound t = ChestBackup.read(f);
            if (t == null) {
                continue;
            }
            String when = new SimpleDateFormat("MM-dd HH:mm").format(new Date(t.getLong("time", 0L)));
            int items = ChestBackup.countItems(t, "before", lookup);
            boolean used = f.getName().endsWith(".used") || t.getBoolean("restored", false);
            p.sendMessage(Lang.tip("el.msg.backupsRow", when, items,
                    used ? Lang.raw("el.word.used") : Lang.raw("el.word.available")));
        }
    }

    // ---------------------------------------------------------------- 工具

    public static List<String> memberNames(ServerPlayerEntity p) {
        List<String> names = new ArrayList<String>();
        EnderLinkData.Chest chest = data(p).find(p.getUuid());
        if (chest == null) {
            return names;
        }
        for (EnderLinkData.Share s : chest.shares.values()) {
            if (s.name != null && !s.name.isEmpty()) {
                names.add(s.name);
            }
        }
        return names;
    }

    public static EnderLinkData.Chest ownChest(ServerPlayerEntity p) {
        return data(p).chest(p.getUuid());
    }

    public static void ensureName(ServerPlayerEntity p) {
        EnderLinkData.Chest chest = data(p).find(p.getUuid());
        if (chest == null) {
            return;
        }
        for (EnderLinkData.Share s : chest.shares.values()) {
            if (s.name == null || s.name.isEmpty()) {
                continue;
            }
        }
    }

    public static String itemId(ItemStack stack) {
        return stack.isEmpty() ? "" : String.valueOf(net.minecraft.registry.Registries.ITEM.getKey(stack.getItem()));
    }
}
