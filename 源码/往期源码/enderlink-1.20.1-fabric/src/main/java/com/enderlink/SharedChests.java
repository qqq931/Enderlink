package com.enderlink;


import net.minecraft.registry.Registries;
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
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.text.Text;
import net.minecraft.text.Text;
import net.minecraft.nbt.NbtElement;
import net.fabricmc.loader.api.FabricLoader;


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
        ServerPlayerEntity online = viewer.server.getPlayerManager().getPlayer(uuid);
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
        ServerPlayerEntity owner = p.server.getPlayerManager().getPlayer(ownerOf(chest, p));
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
        ServerPlayerEntity target = p.server.getPlayerManager().getPlayer(targetName);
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
        ServerPlayerEntity ownerPlayer = p.server.getPlayerManager().getPlayer(owner);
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
        ServerPlayerEntity other = p.server.getPlayerManager().getPlayer(found);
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
                ServerPlayerEntity other = p.server.getPlayerManager().getPlayer(e.getKey());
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
                ServerPlayerEntity other = p.server.getPlayerManager().getPlayer(e.getKey());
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
                ServerPlayerEntity other = p.server.getPlayerManager().getPlayer(e.getKey());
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

        NbtCompound backup = new NbtCompound();
        NbtList list = new NbtList();
        int expected = 0;
        for (int i = 0; i < vanilla.size(); i++) {
            ItemStack stack = vanilla.getStack(i);
            if (stack.isEmpty()) {
                continue;
            }
            expected += stack.getCount();
            NbtCompound tag = new NbtCompound();
            tag.putByte("slot", (byte) i);
            stack.writeNbt(tag);
            list.add(tag);
        }
        backup.put("items", list);
        backup.putString("player", p.getName().getString());
        backup.putLong("time", System.currentTimeMillis());
        writeBackup(p, backup);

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
        dirty(p);
        p.sendMessage(Lang.ok("el.msg.importDone", moved));
        syncTo(p);
    }

    private static void writeBackup(ServerPlayerEntity p, NbtCompound tag) {
        try {
            File dir = new File(FabricLoader.getInstance().getGameDir().toFile(), "enderlink-backup");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String name = p.getName().getString().replaceAll("[^a-zA-Z0-9_-]", "_");
            File out = new File(dir, "backup-" + name + "-" + System.currentTimeMillis() + ".dat");
            NbtIo.write(tag, out);
        } catch (Exception e) {
            EnderLink.LOG.warn("备份写入失败: " + e);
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
