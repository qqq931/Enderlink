package com.enderlink;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.enderlink.data.ChestBackup;
import com.enderlink.data.EnderLinkData;

import net.minecraft.core.HolderLookup;
import com.enderlink.identity.Ids;
import com.enderlink.identity.Machine;
import com.enderlink.net.Net;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.Tag;
import net.minecraftforge.fml.loading.FMLPaths;

/** 服务端共享逻辑：邀请、开箱、禁取、导入、同步。 */
public final class SharedChests {

    private SharedChests() {
    }

    private static EnderLinkData data(ServerPlayer p) {
        return EnderLinkData.get(p.level().getServer());
    }

    private static void dirty(ServerPlayer p) {
        data(p).setChanged();
    }

    // ---------------------------------------------------------------- 同步

    public static void syncTo(ServerPlayer p) {
        EnderLinkData all = data(p);
        CompoundTag root = new CompoundTag();

        EnderLinkData.Chest own = all.find(p.getUUID());
        CompoundTag ownTag = new CompoundTag();
        ownTag.putInt("used", own == null ? 0 : own.usedStacks());
        ownTag.putInt("total", 27);
        ownTag.putString("name", p.getName().getString());
        ListTag members = new ListTag();
        if (own != null) {
            for (Map.Entry<UUID, EnderLinkData.Share> e : own.shares.entrySet()) {
                CompoundTag m = memberTag(p, e.getKey(), e.getValue());
                members.add(m);
            }
        }
        ownTag.put("members", members);
        root.put("own", ownTag);

        ListTag shared = new ListTag();
        for (Map.Entry<UUID, EnderLinkData.Chest> e : all.chests.entrySet()) {
            UUID owner = e.getKey();
            if (owner.equals(p.getUUID())) {
                continue;
            }
            EnderLinkData.Share s = e.getValue().shares.get(p.getUUID());
            if (s == null || !s.accepted) {
                continue;
            }
            CompoundTag tag = new CompoundTag();
            tag.putString("owner", owner.toString());
            tag.putString("name", nameOf(p, owner));
            tag.putInt("used", e.getValue().usedStacks());
            tag.putBoolean("suspect", s.suspect);
            shared.add(tag);
        }
        root.put("shared", shared);

        CompoundTag cfg = new CompoundTag();
        for (String k : Config.ALL) {
            cfg.putString(k, Config.get(k));
        }
        root.put("config", cfg);

        Net.send(p, Net.S2C.SYNC, root);
    }

    private static CompoundTag memberTag(ServerPlayer viewer, UUID uuid, EnderLinkData.Share s) {
        CompoundTag m = new CompoundTag();
        m.putString("uuid", uuid.toString());
        m.putString("name", nameOf(viewer, uuid));
        m.putBoolean("accepted", s.accepted);
        m.putBoolean("suspect", s.suspect);
        m.putInt("bans", s.banned.size());
        ListTag bans = new ListTag();
        for (String id : s.sortedBans()) {
            CompoundTag b = new CompoundTag();
            b.putString("id", id);
            bans.add(b);
        }
        m.put("list", bans);
        return m;
    }

    private static String nameOf(ServerPlayer viewer, UUID uuid) {
        ServerPlayer online = viewer.level().getServer().getPlayerList().getPlayer(uuid);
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

    public static void openOwn(ServerPlayer p) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUUID());
        openFor(p, p.getUUID(), p.getName().getString(), true, chest);
    }

    public static void open(ServerPlayer p, UUID owner) {
        if (owner == null || owner.equals(new UUID(0L, 0L))) {
            p.sendSystemMessage(Lang.err("el.msg.noChest"));
            return;
        }
        if (owner.equals(p.getUUID())) {
            openOwn(p);
            return;
        }
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(owner);
        if (chest == null) {
            p.sendSystemMessage(Lang.err("el.msg.noChest"));
            return;
        }
        EnderLinkData.Share s = chest.shares.get(p.getUUID());
        if (s == null || !s.accepted) {
            p.sendSystemMessage(Lang.err("el.msg.notShared"));
            return;
        }
        if (!identityOk(p, chest, s)) {
            return;
        }
        openFor(p, owner, nameOf(p, owner), false, chest);
    }

    /** 身份校验：凭证不符就拦下并登记换机申请，主人可在对方离线时批准。 */
    private static boolean identityOk(ServerPlayer p, EnderLinkData.Chest chest, EnderLinkData.Share s) {
        if (!Config.bool("requireIdentity")) {
            return true;
        }
        String token = Ids.token(p.getUUID());
        if (token == null || token.isEmpty()) {
            p.sendSystemMessage(Lang.err("el.msg.identityMissing"));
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
        p.sendSystemMessage(Lang.err("el.msg.identityMismatch"));
        ServerPlayer owner = p.level().getServer().getPlayerList().getPlayer(ownerOf(chest, p));
        return false;
    }

    private static UUID ownerOf(EnderLinkData.Chest chest, ServerPlayer viewer) {
        EnderLinkData all = data(viewer);
        for (Map.Entry<UUID, EnderLinkData.Chest> e : all.chests.entrySet()) {
            if (e.getValue() == chest) {
                return e.getKey();
            }
        }
        return new UUID(0L, 0L);
    }

    private static void openFor(ServerPlayer p, UUID owner, String ownerName, boolean own,
                                final EnderLinkData.Chest chest) {
        final ModContainers.ServerInv inv = new ModContainers.ServerInv(chest);
        p.openMenu( new net.minecraft.world.MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.literal(ownerName);
            }

            @Override
            public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id, Inventory pinv,
                                                                         net.minecraft.world.entity.player.Player player) {
                return new ContainerEnderLink(id, pinv, owner, ownerName, own, inv, p);
            }
        }, buf -> {
            buf.writeUUID(owner);
            buf.writeUtf(ownerName == null ? "" : ownerName, 64);
            buf.writeBoolean(own);
        });
    }

    /** 客户端打开界面后主动要一次内容，绕开原版容器同步（26.x 首次同步不可靠）。 */
    public static void pushChest(ServerPlayer p) {
        if (!(p.containerMenu instanceof ContainerEnderLink)) {
            return;
        }
        ContainerEnderLink cel = (ContainerEnderLink) p.containerMenu;
        HolderLookup.Provider provider = p.level().registryAccess();
        ItemStack[] slots = new ItemStack[27];
        int n = 0;
        for (int i = 0; i < 27; i++) {
            slots[i] = cel.chest.getItem(i).copy();
            if (!slots[i].isEmpty()) {
                n++;
            }
        }
        CompoundTag tag = new CompoundTag();
        tag.put("items", ChestBackup.itemsOf(slots, provider));
        Net.send(p, Net.S2C.CHEST, tag);
    }

    // ---------------------------------------------------------------- 成员

    public static void invite(ServerPlayer p, String targetName) {
        if (!Config.bool("shareEnabled")) {
            p.sendSystemMessage(Lang.err("el.msg.shareDisabled"));
            return;
        }
        ServerPlayer target = p.level().getServer().getPlayerList().getPlayerByName(targetName);
        if (target == null) {
            p.sendSystemMessage(Lang.err("el.msg.playerOffline", targetName));
            return;
        }
        if (target.getUUID().equals(p.getUUID())) {
            p.sendSystemMessage(Lang.err("el.msg.selfInvite"));
            return;
        }
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUUID());
        EnderLinkData.Share s = chest.share(target.getUUID());
        s.name = target.getName().getString();
        if (s.accepted) {
            p.sendSystemMessage(Lang.warn("el.msg.alreadyMember", s.name));
            return;
        }
        dirty(p);
        p.sendSystemMessage(Lang.ok("el.msg.inviteSent", s.name));
        CompoundTag tag = new CompoundTag();
        tag.putString("owner", p.getUUID().toString());
        tag.putString("name", p.getName().getString());
        target.sendSystemMessage(Lang.accent("el.msg.inviteReceived", p.getName().getString()));
        syncTo(target);
    }

    public static void accept(ServerPlayer p, UUID owner, String ownerName) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(owner);
        if (chest == null) {
            p.sendSystemMessage(Lang.err("el.msg.noChest"));
            return;
        }
        EnderLinkData.Share s = chest.shares.get(p.getUUID());
        if (s == null) {
            p.sendSystemMessage(Lang.err("el.msg.noInvite"));
            return;
        }
        s.accepted = true;
        s.name = p.getName().getString();
        if (s.boundToken == null || s.boundToken.isEmpty()) {
            s.boundToken = Ids.token(p.getUUID());
        }
        dirty(p);
        p.sendSystemMessage(Lang.ok("el.msg.accepted", ownerName));
        ServerPlayer ownerPlayer = p.level().getServer().getPlayerList().getPlayer(owner);
        if (ownerPlayer != null) {
            ownerPlayer.sendSystemMessage(Lang.tip("el.msg.memberJoined", p.getName().getString()));
            syncTo(ownerPlayer);
        }
        syncTo(p);
    }

    public static void reject(ServerPlayer p, UUID owner, String ownerName) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(owner);
        if (chest != null) {
            EnderLinkData.Share s = chest.shares.get(p.getUUID());
            if (s != null && !s.accepted) {
                chest.shares.remove(p.getUUID());
                dirty(p);
            }
        }
        p.sendSystemMessage(Lang.tip("el.msg.rejected", ownerName));
        syncTo(p);
    }

    public static void revoke(ServerPlayer p, String targetName) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(p.getUUID());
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
            p.sendSystemMessage(Lang.err("el.msg.noMember", targetName));
            return;
        }
        chest.shares.remove(found);
        dirty(p);
        p.sendSystemMessage(Lang.ok("el.msg.revoked", targetName));
        ServerPlayer other = p.level().getServer().getPlayerList().getPlayer(found);
        if (other != null) {
            other.sendSystemMessage(Lang.warn("el.msg.removed", p.getName().getString()));
            syncTo(other);
        }
        syncTo(p);
    }

    public static void leave(ServerPlayer p, UUID owner, String ownerName) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(owner);
        if (chest != null) {
            chest.shares.remove(p.getUUID());
            dirty(p);
        }
        p.sendSystemMessage(Lang.tip("el.msg.left", ownerName));
        syncTo(p);
    }

    public static void trust(ServerPlayer p, String targetName) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(p.getUUID());
        if (chest == null) {
            return;
        }
        for (Map.Entry<UUID, EnderLinkData.Share> e : chest.shares.entrySet()) {
            EnderLinkData.Share s = e.getValue();
            if (s.name != null && s.name.equalsIgnoreCase(targetName)) {
                if (s.pendingToken == null || s.pendingToken.isEmpty()) {
                    p.sendSystemMessage(Lang.warn("el.msg.noPending", targetName));
                    return;
                }
                s.boundToken = s.pendingToken;
                s.pendingToken = "";
                s.pendingAccount = "";
                s.suspect = false;
                dirty(p);
                p.sendSystemMessage(Lang.ok("el.msg.trusted", targetName));
                ServerPlayer other = p.level().getServer().getPlayerList().getPlayer(e.getKey());
                if (other != null) {
                    syncTo(other);
                }
                syncTo(p);
                return;
            }
        }
        p.sendSystemMessage(Lang.err("el.msg.noMember", targetName));
    }

    public static void ban(ServerPlayer p, String targetName, String itemId) {
        if (!Config.bool("banEnabled")) {
            p.sendSystemMessage(Lang.err("el.msg.banDisabled"));
            return;
        }
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUUID());
        for (Map.Entry<UUID, EnderLinkData.Share> e : chest.shares.entrySet()) {
            if (e.getValue().name != null && e.getValue().name.equalsIgnoreCase(targetName)) {
                e.getValue().ban(itemId);
                dirty(p);
                p.sendSystemMessage(Lang.ok("el.msg.banned", targetName, itemId));
                ServerPlayer other = p.level().getServer().getPlayerList().getPlayer(e.getKey());
                if (other != null) {
                    syncTo(other);
                }
                syncTo(p);
                return;
            }
        }
        p.sendSystemMessage(Lang.err("el.msg.noMember", targetName));
    }

    public static void unban(ServerPlayer p, String targetName, String itemId) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUUID());
        for (Map.Entry<UUID, EnderLinkData.Share> e : chest.shares.entrySet()) {
            if (e.getValue().name != null && e.getValue().name.equalsIgnoreCase(targetName)) {
                e.getValue().unban(itemId);
                dirty(p);
                p.sendSystemMessage(Lang.ok("el.msg.unbanned", targetName, itemId));
                ServerPlayer other = p.level().getServer().getPlayerList().getPlayer(e.getKey());
                if (other != null) {
                    syncTo(other);
                }
                syncTo(p);
                return;
            }
        }
        p.sendSystemMessage(Lang.err("el.msg.noMember", targetName));
    }

    // ---------------------------------------------------------------- 导入 / 还原

    /**
     * 把原版末影箱搬进共享箱。
     * <p>顺序是死的：完整快照 → 回读校验 → 才搬；备份任何一步不通过就直接中止，原版物品一件不动。</p>
     */
    public static void importVanilla(ServerPlayer p) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUUID());
        Container vanilla = p.getEnderChestInventory();
        HolderLookup.Provider provider = p.level().registryAccess();

        int expected = 0;
        ItemStack[] original = new ItemStack[vanilla.getContainerSize()];
        for (int i = 0; i < vanilla.getContainerSize(); i++) {
            original[i] = vanilla.getItem(i).copy();
            expected += original[i].getCount();
        }
        if (expected == 0) {
            p.sendSystemMessage(Lang.warn("el.msg.importEmpty"));
            return;
        }
        if (chest.freeSlots() == 0) {
            p.sendSystemMessage(Lang.err("el.msg.importFull"));
            return;
        }

        ItemStack[] before = new ItemStack[27];
        for (int i = 0; i < 27; i++) {
            before[i] = chest.slots[i].copy();
        }

        ListTag srcItems = ChestBackup.itemsOf(original, provider);
        int snapCount = ChestBackup.total(srcItems, provider);
        if (snapCount != expected) {
            p.sendSystemMessage(Lang.err("el.msg.importBackupFail"));
            EnderLink.LOG.warn("导入中止：快照件数 " + snapCount + " 与源箱 " + expected + " 不一致，原版末影箱未改动");
            return;
        }

        CompoundTag backup = new CompoundTag();
        backup.putInt("version", ChestBackup.VERSION);
        backup.putString("reason", "import");
        backup.putString("player", p.getName().getString());
        backup.putString("uuid", p.getUUID().toString());
        backup.putLong("time", System.currentTimeMillis());
        backup.putInt("expected", expected);
        backup.put("before", srcItems);
        backup.put("keep", ChestBackup.itemsOf(before, provider));

        File file = ChestBackup.write(p, backup);
        if (file == null) {
            p.sendSystemMessage(Lang.err("el.msg.importBackupFail"));
            EnderLink.LOG.warn("导入中止：备份未通过回读校验，原版末影箱未改动");
            return;
        }

        int moved = 0;
        for (int i = 0; i < vanilla.getContainerSize(); i++) {
            ItemStack stack = vanilla.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            int left = chest.insert(stack);
            moved += stack.getCount() - left;
            if (left <= 0) {
                vanilla.setItem(i, ItemStack.EMPTY);
            } else {
                ItemStack rest = stack.copy();
                rest.setCount(left);
                vanilla.setItem(i, rest);
            }
        }
        vanilla.setChanged();
        p.containerMenu.broadcastChanges();

        int remain = 0;
        int slotsLeft = 0;
        for (int i = 0; i < vanilla.getContainerSize(); i++) {
            ItemStack stack = vanilla.getItem(i);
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
            p.sendSystemMessage(Lang.err("el.msg.importFail"));
            EnderLink.LOG.warn("导入数量不符: 期望 " + expected + " 搬走 " + moved + " 剩余 " + remain);
            return;
        }
        if (slotsLeft > 0) {
            for (int i = 0; i < vanilla.getContainerSize(); i++) {
                ItemStack stack = vanilla.getItem(i);
                if (!stack.isEmpty()) {
                    vanilla.setItem(i, ItemStack.EMPTY);
                }
            }
            vanilla.setChanged();
            p.containerMenu.broadcastChanges();
            for (int i = 0; i < vanilla.getContainerSize(); i++) {
                if (!vanilla.getItem(i).isEmpty()) {
                    for (int j = 0; j < 27; j++) {
                        chest.slots[j] = before[j];
                    }
                    dirty(p);
                    p.sendSystemMessage(Lang.err("el.msg.importFail"));
                    return;
                }
            }
        }
        // 搬完把结果补进快照：还原时靠它判断"共享箱有没有被动过"。
        backup.put("after", ChestBackup.itemsOf(chest.slots, provider));
        if (!ChestBackup.rewrite(file, backup)) {
            EnderLink.LOG.warn("导入成功但 after 补写失败，本次无法一键还原: " + file.getName());
        }
        ChestBackup.audit(p, "import moved=" + moved + " remain=" + remain + " backup=" + file.getName());

        dirty(p);
        p.sendSystemMessage(Lang.ok("el.msg.importDone", moved, remain));
        p.sendSystemMessage(Lang.tip("el.msg.importBackedUp"));
        syncTo(p);
    }

    /**
     * 还原最近一次导入：共享箱清空、物品按原位回到原版末影箱。
     * <p>防刷靠两道闸：共享箱必须仍是导入后的样子、原版末影箱必须是空的；任一不符直接拒绝，
     * 只有显式 force 才继续，且会把现有物品先退回玩家。</p>
     */
    public static void restore(ServerPlayer p, boolean force) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUUID());
        Container vanilla = p.getEnderChestInventory();
        HolderLookup.Provider provider = p.level().registryAccess();

        File file = ChestBackup.latestRestorable(p);
        if (file == null) {
            p.sendSystemMessage(Lang.err("el.msg.restoreNone"));
            return;
        }
        CompoundTag tag = ChestBackup.read(file);
        if (tag == null) {
            p.sendSystemMessage(Lang.err("el.msg.restoreBroken"));
            return;
        }
        ItemStack[] original = ChestBackup.readItems(tag, "before", provider, 27);
        ItemStack[] after = ChestBackup.readItems(tag, "after", provider, 27);
        ItemStack[] keep = ChestBackup.readItems(tag, "keep", provider, 27);

        boolean chestSame = ChestBackup.same(chest.slots, after);
        boolean vanillaEmpty = true;
        for (int i = 0; i < vanilla.getContainerSize(); i++) {
            if (!vanilla.getItem(i).isEmpty()) {
                vanillaEmpty = false;
                break;
            }
        }

        if ((!chestSame || !vanillaEmpty) && !force) {
            if (!chestSame) {
                p.sendSystemMessage(Lang.warn("el.msg.restoreChestChanged"));
            }
            if (!vanillaEmpty) {
                p.sendSystemMessage(Lang.warn("el.msg.restoreEnderNotEmpty"));
            }
            p.sendSystemMessage(Lang.tip("el.msg.restoreForceHint"));
            return;
        }

        if (force) {
            // 共享箱会退回导入前的样子，所以只把原版末影箱现有的东西还给玩家，避免凭空多一份。
            ItemStack[] now = new ItemStack[vanilla.getContainerSize()];
            for (int i = 0; i < now.length; i++) {
                now[i] = vanilla.getItem(i).copy();
            }
            ChestBackup.giveBack(p, now);
            p.sendSystemMessage(Lang.warn("el.msg.restoreForceGiveBack"));
        }

        for (int i = 0; i < 27; i++) {
            chest.slots[i] = i < keep.length ? keep[i].copy() : ItemStack.EMPTY;
        }
        chest.markChanged();
        for (int i = 0; i < vanilla.getContainerSize(); i++) {
            vanilla.setItem(i, i < original.length ? original[i].copy() : ItemStack.EMPTY);
        }
        vanilla.setChanged();
        p.containerMenu.broadcastChanges();

        int count = ChestBackup.countItems(tag, "before", provider);
        ChestBackup.markUsed(file, tag);
        ChestBackup.audit(p, "restore items=" + count + (force ? " force" : "") + " backup=" + file.getName());

        dirty(p);
        p.sendSystemMessage(Lang.ok("el.msg.restoreDone", count));
        syncTo(p);
    }

    /** 列出该玩家的导入备份。 */
    public static void listBackups(ServerPlayer p) {
        HolderLookup.Provider provider = p.level().registryAccess();
        List<File> files = ChestBackup.list(p);
        if (files.isEmpty()) {
            p.sendSystemMessage(Lang.tip("el.msg.backupsNone"));
            return;
        }
        p.sendSystemMessage(Lang.accent("el.msg.backupsHead"));
        for (File f : files) {
            CompoundTag t = ChestBackup.read(f);
            if (t == null) {
                continue;
            }
            String when = new SimpleDateFormat("MM-dd HH:mm").format(new Date(t.getLongOr("time", 0L)));
            int items = ChestBackup.countItems(t, "before", provider);
            boolean used = f.getName().endsWith(".used") || t.getBooleanOr("restored", false);
            p.sendSystemMessage(Lang.tip("el.msg.backupsRow", when, items,
                    used ? Lang.raw("el.word.used") : Lang.raw("el.word.available")));
        }
    }

    // ---------------------------------------------------------------- 工具

    public static List<String> memberNames(ServerPlayer p) {
        List<String> names = new ArrayList<String>();
        EnderLinkData.Chest chest = data(p).find(p.getUUID());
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

    public static EnderLinkData.Chest ownChest(ServerPlayer p) {
        return data(p).chest(p.getUUID());
    }

    public static void ensureName(ServerPlayer p) {
        EnderLinkData.Chest chest = data(p).find(p.getUUID());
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
        return stack.isEmpty() ? "" : String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }
}
