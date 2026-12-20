package com.enderlink;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.enderlink.data.EnderLinkData;
import com.enderlink.identity.Ids;
import com.enderlink.identity.Machine;
import com.enderlink.net.Net;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.ListNBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.network.NetworkHooks;

/** 服务端共享逻辑：邀请、开箱、禁取、导入、同步。 */
public final class SharedChests {

    private SharedChests() {
    }

    private static EnderLinkData data(ServerPlayerEntity p) {
        return EnderLinkData.get(p.server);
    }

    private static void dirty(ServerPlayerEntity p) {
        data(p).setChanged();
    }

    // ---------------------------------------------------------------- 同步

    public static void syncTo(ServerPlayerEntity p) {
        EnderLinkData all = data(p);
        CompoundNBT root = new CompoundNBT();

        EnderLinkData.Chest own = all.find(p.getUUID());
        CompoundNBT ownTag = new CompoundNBT();
        ownTag.putInt("used", own == null ? 0 : own.usedStacks());
        ownTag.putInt("total", 27);
        ownTag.putString("name", p.getName().getString());
        ListNBT members = new ListNBT();
        if (own != null) {
            for (Map.Entry<UUID, EnderLinkData.Share> e : own.shares.entrySet()) {
                CompoundNBT m = memberTag(p, e.getKey(), e.getValue());
                members.add(m);
            }
        }
        ownTag.put("members", members);
        root.put("own", ownTag);

        ListNBT shared = new ListNBT();
        for (Map.Entry<UUID, EnderLinkData.Chest> e : all.chests.entrySet()) {
            UUID owner = e.getKey();
            if (owner.equals(p.getUUID())) {
                continue;
            }
            EnderLinkData.Share s = e.getValue().shares.get(p.getUUID());
            if (s == null || !s.accepted) {
                continue;
            }
            CompoundNBT tag = new CompoundNBT();
            tag.putString("owner", owner.toString());
            tag.putString("name", nameOf(p, owner));
            tag.putInt("used", e.getValue().usedStacks());
            tag.putBoolean("suspect", s.suspect);
            shared.add(tag);
        }
        root.put("shared", shared);

        CompoundNBT cfg = new CompoundNBT();
        for (String k : Config.ALL) {
            cfg.putString(k, Config.get(k));
        }
        root.put("config", cfg);

        Net.send(p, Net.S2C.SYNC, root);
    }

    private static CompoundNBT memberTag(ServerPlayerEntity viewer, UUID uuid, EnderLinkData.Share s) {
        CompoundNBT m = new CompoundNBT();
        m.putString("uuid", uuid.toString());
        m.putString("name", nameOf(viewer, uuid));
        m.putBoolean("accepted", s.accepted);
        m.putBoolean("suspect", s.suspect);
        m.putInt("bans", s.banned.size());
        ListNBT bans = new ListNBT();
        for (String id : s.sortedBans()) {
            CompoundNBT b = new CompoundNBT();
            b.putString("id", id);
            bans.add(b);
        }
        m.put("list", bans);
        return m;
    }

    private static String nameOf(ServerPlayerEntity viewer, UUID uuid) {
        ServerPlayerEntity online = viewer.server.getPlayerList().getPlayer(uuid);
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
        EnderLinkData.Chest chest = all.chest(p.getUUID());
        openFor(p, p.getUUID(), p.getName().getString(), true, chest);
    }

    public static void open(ServerPlayerEntity p, UUID owner) {
        if (owner == null || owner.equals(new UUID(0L, 0L))) {
            p.sendMessage(Lang.err("el.msg.noChest"), UUID.randomUUID());
            return;
        }
        if (owner.equals(p.getUUID())) {
            openOwn(p);
            return;
        }
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(owner);
        if (chest == null) {
            p.sendMessage(Lang.err("el.msg.noChest"), UUID.randomUUID());
            return;
        }
        EnderLinkData.Share s = chest.shares.get(p.getUUID());
        if (s == null || !s.accepted) {
            p.sendMessage(Lang.err("el.msg.notShared"), UUID.randomUUID());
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
        String token = Ids.token(p.getUUID());
        if (token == null || token.isEmpty()) {
            p.sendMessage(Lang.err("el.msg.identityMissing"), UUID.randomUUID());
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
        p.sendMessage(Lang.err("el.msg.identityMismatch"), UUID.randomUUID());
        ServerPlayerEntity owner = p.server.getPlayerList().getPlayer(ownerOf(chest, p));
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
        NetworkHooks.openGui(p, new net.minecraft.inventory.container.INamedContainerProvider() {
            @Override
            public ITextComponent getDisplayName() {
                return new StringTextComponent(ownerName);
            }

            @Override
            public net.minecraft.inventory.container.Container createMenu(int id, PlayerInventory pinv,
                                                                         net.minecraft.entity.player.PlayerEntity player) {
                return new ContainerEnderLink(id, pinv, owner, ownerName, own, inv, p);
            }
        }, buf -> {
            buf.writeUUID(owner);
            buf.writeUtf(ownerName == null ? "" : ownerName, 64);
            buf.writeBoolean(own);
        });
    }

    // ---------------------------------------------------------------- 成员

    public static void invite(ServerPlayerEntity p, String targetName) {
        if (!Config.bool("shareEnabled")) {
            p.sendMessage(Lang.err("el.msg.shareDisabled"), UUID.randomUUID());
            return;
        }
        ServerPlayerEntity target = p.server.getPlayerList().getPlayerByName(targetName);
        if (target == null) {
            p.sendMessage(Lang.err("el.msg.playerOffline", targetName), UUID.randomUUID());
            return;
        }
        if (target.getUUID().equals(p.getUUID())) {
            p.sendMessage(Lang.err("el.msg.selfInvite"), UUID.randomUUID());
            return;
        }
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUUID());
        EnderLinkData.Share s = chest.share(target.getUUID());
        s.name = target.getName().getString();
        if (s.accepted) {
            p.sendMessage(Lang.warn("el.msg.alreadyMember", s.name), UUID.randomUUID());
            return;
        }
        dirty(p);
        p.sendMessage(Lang.ok("el.msg.inviteSent", s.name), UUID.randomUUID());
        CompoundNBT tag = new CompoundNBT();
        tag.putString("owner", p.getUUID().toString());
        tag.putString("name", p.getName().getString());
        target.sendMessage(Lang.accent("el.msg.inviteReceived", p.getName().getString()), UUID.randomUUID());
        syncTo(target);
    }

    public static void accept(ServerPlayerEntity p, UUID owner, String ownerName) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(owner);
        if (chest == null) {
            p.sendMessage(Lang.err("el.msg.noChest"), UUID.randomUUID());
            return;
        }
        EnderLinkData.Share s = chest.shares.get(p.getUUID());
        if (s == null) {
            p.sendMessage(Lang.err("el.msg.noInvite"), UUID.randomUUID());
            return;
        }
        s.accepted = true;
        s.name = p.getName().getString();
        if (s.boundToken == null || s.boundToken.isEmpty()) {
            s.boundToken = Ids.token(p.getUUID());
        }
        dirty(p);
        p.sendMessage(Lang.ok("el.msg.accepted", ownerName), UUID.randomUUID());
        ServerPlayerEntity ownerPlayer = p.server.getPlayerList().getPlayer(owner);
        if (ownerPlayer != null) {
            ownerPlayer.sendMessage(Lang.tip("el.msg.memberJoined", p.getName().getString()), UUID.randomUUID());
            syncTo(ownerPlayer);
        }
        syncTo(p);
    }

    public static void reject(ServerPlayerEntity p, UUID owner, String ownerName) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(owner);
        if (chest != null) {
            EnderLinkData.Share s = chest.shares.get(p.getUUID());
            if (s != null && !s.accepted) {
                chest.shares.remove(p.getUUID());
                dirty(p);
            }
        }
        p.sendMessage(Lang.tip("el.msg.rejected", ownerName), UUID.randomUUID());
        syncTo(p);
    }

    public static void revoke(ServerPlayerEntity p, String targetName) {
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
            p.sendMessage(Lang.err("el.msg.noMember", targetName), UUID.randomUUID());
            return;
        }
        chest.shares.remove(found);
        dirty(p);
        p.sendMessage(Lang.ok("el.msg.revoked", targetName), UUID.randomUUID());
        ServerPlayerEntity other = p.server.getPlayerList().getPlayer(found);
        if (other != null) {
            other.sendMessage(Lang.warn("el.msg.removed", p.getName().getString()), UUID.randomUUID());
            syncTo(other);
        }
        syncTo(p);
    }

    public static void leave(ServerPlayerEntity p, UUID owner, String ownerName) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(owner);
        if (chest != null) {
            chest.shares.remove(p.getUUID());
            dirty(p);
        }
        p.sendMessage(Lang.tip("el.msg.left", ownerName), UUID.randomUUID());
        syncTo(p);
    }

    public static void trust(ServerPlayerEntity p, String targetName) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.find(p.getUUID());
        if (chest == null) {
            return;
        }
        for (Map.Entry<UUID, EnderLinkData.Share> e : chest.shares.entrySet()) {
            EnderLinkData.Share s = e.getValue();
            if (s.name != null && s.name.equalsIgnoreCase(targetName)) {
                if (s.pendingToken == null || s.pendingToken.isEmpty()) {
                    p.sendMessage(Lang.warn("el.msg.noPending", targetName), UUID.randomUUID());
                    return;
                }
                s.boundToken = s.pendingToken;
                s.pendingToken = "";
                s.pendingAccount = "";
                s.suspect = false;
                dirty(p);
                p.sendMessage(Lang.ok("el.msg.trusted", targetName), UUID.randomUUID());
                ServerPlayerEntity other = p.server.getPlayerList().getPlayer(e.getKey());
                if (other != null) {
                    syncTo(other);
                }
                syncTo(p);
                return;
            }
        }
        p.sendMessage(Lang.err("el.msg.noMember", targetName), UUID.randomUUID());
    }

    public static void ban(ServerPlayerEntity p, String targetName, String itemId) {
        if (!Config.bool("banEnabled")) {
            p.sendMessage(Lang.err("el.msg.banDisabled"), UUID.randomUUID());
            return;
        }
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUUID());
        for (Map.Entry<UUID, EnderLinkData.Share> e : chest.shares.entrySet()) {
            if (e.getValue().name != null && e.getValue().name.equalsIgnoreCase(targetName)) {
                e.getValue().ban(itemId);
                dirty(p);
                p.sendMessage(Lang.ok("el.msg.banned", targetName, itemId), UUID.randomUUID());
                ServerPlayerEntity other = p.server.getPlayerList().getPlayer(e.getKey());
                if (other != null) {
                    syncTo(other);
                }
                syncTo(p);
                return;
            }
        }
        p.sendMessage(Lang.err("el.msg.noMember", targetName), UUID.randomUUID());
    }

    public static void unban(ServerPlayerEntity p, String targetName, String itemId) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUUID());
        for (Map.Entry<UUID, EnderLinkData.Share> e : chest.shares.entrySet()) {
            if (e.getValue().name != null && e.getValue().name.equalsIgnoreCase(targetName)) {
                e.getValue().unban(itemId);
                dirty(p);
                p.sendMessage(Lang.ok("el.msg.unbanned", targetName, itemId), UUID.randomUUID());
                ServerPlayerEntity other = p.server.getPlayerList().getPlayer(e.getKey());
                if (other != null) {
                    syncTo(other);
                }
                syncTo(p);
                return;
            }
        }
        p.sendMessage(Lang.err("el.msg.noMember", targetName), UUID.randomUUID());
    }

    // ---------------------------------------------------------------- 导入

    /** 把原版末影箱搬进共享箱：先备份，搬完复查数量，对不上就整体回滚。 */
    public static void importVanilla(ServerPlayerEntity p) {
        EnderLinkData all = data(p);
        EnderLinkData.Chest chest = all.chest(p.getUUID());
        IInventory vanilla = p.getEnderChestInventory();

        CompoundNBT backup = new CompoundNBT();
        ListNBT list = new ListNBT();
        int expected = 0;
        for (int i = 0; i < vanilla.getContainerSize(); i++) {
            ItemStack stack = vanilla.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            expected += stack.getCount();
            CompoundNBT tag = new CompoundNBT();
            tag.putByte("slot", (byte) i);
            stack.save(tag);
            list.add(tag);
        }
        backup.put("items", list);
        backup.putString("player", p.getName().getString());
        backup.putLong("time", System.currentTimeMillis());
        writeBackup(p, backup);

        if (expected == 0) {
            p.sendMessage(Lang.warn("el.msg.importEmpty"), UUID.randomUUID());
            return;
        }
        if (chest.freeSlots() == 0) {
            p.sendMessage(Lang.err("el.msg.importFull"), UUID.randomUUID());
            return;
        }

        ItemStack[] before = new ItemStack[27];
        for (int i = 0; i < 27; i++) {
            before[i] = chest.slots[i].copy();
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
            p.sendMessage(Lang.err("el.msg.importFail"), UUID.randomUUID());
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
                    p.sendMessage(Lang.err("el.msg.importFail"), UUID.randomUUID());
                    return;
                }
            }
        }
        dirty(p);
        p.sendMessage(Lang.ok("el.msg.importDone", moved), UUID.randomUUID());
        syncTo(p);
    }

    private static void writeBackup(ServerPlayerEntity p, CompoundNBT tag) {
        try {
            File dir = new File(FMLPaths.GAMEDIR.get().toFile(), "enderlink-backup");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String name = p.getName().getString().replaceAll("[^a-zA-Z0-9_-]", "_");
            File out = new File(dir, "backup-" + name + "-" + System.currentTimeMillis() + ".dat");
            CompressedStreamTools.write(tag, out);
        } catch (Exception e) {
            EnderLink.LOG.warn("备份写入失败: " + e);
        }
    }

    // ---------------------------------------------------------------- 工具

    public static List<String> memberNames(ServerPlayerEntity p) {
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

    public static EnderLinkData.Chest ownChest(ServerPlayerEntity p) {
        return data(p).chest(p.getUUID());
    }

    public static void ensureName(ServerPlayerEntity p) {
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
        return stack.isEmpty() ? "" : String.valueOf(net.minecraft.util.registry.Registry.ITEM.getKey(stack.getItem()));
    }
}
