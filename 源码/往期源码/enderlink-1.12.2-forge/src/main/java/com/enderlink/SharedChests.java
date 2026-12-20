package com.enderlink;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.enderlink.data.ChestData;
import com.enderlink.data.EnderLinkData;
import com.enderlink.data.ShareEntry;
import com.enderlink.identity.Ids;
import com.enderlink.net.MsgS2C;
import com.enderlink.net.Net;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;

/** 共享末影箱的全部服务端逻辑：邀请、接受、禁取、打开、导入、同步。 */
public final class SharedChests {

    /** 服务端：viewer -> 要打开的箱子主人，openGui 时读取。 */
    public static final Map<UUID, UUID> PENDING_OWNER = new HashMap<>();
    public static final Map<UUID, String> PENDING_NAME = new HashMap<>();

    private SharedChests() {
    }

    public static EnderLinkData data(EntityPlayerMP p) {
        return EnderLinkData.get(p.mcServer);
    }

    // ---------------- 邀请 / 接受 ----------------

    public static void invite(EntityPlayerMP owner, String targetName) {
        EntityPlayerMP target = owner.mcServer.getPlayerList().getPlayerByUsername(targetName);
        if (target == null) {
            owner.sendMessage(Lang.err("el.msg.playerOffline", targetName));
            return;
        }
        if (target.getUniqueID().equals(owner.getUniqueID())) {
            owner.sendMessage(Lang.err("el.msg.noSelfShare"));
            return;
        }
        ChestData c = data(owner).chest(owner.getUniqueID(), owner.getName());
        ShareEntry e = c.findShare(target.getUniqueID());
        if (e != null && e.accepted) {
            owner.sendMessage(Lang.err("el.msg.alreadyShared", target.getName()));
            return;
        }
        e = c.share(target.getUniqueID(), target.getName());
        e.accepted = false;
        e.invitedAt = System.currentTimeMillis();
        data(owner).markDirty();
        owner.sendMessage(Lang.ok("el.msg.invited", target.getName()));
        target.sendMessage(inviteMessage(owner));
        syncTo(target);
    }

    private static ITextComponent inviteMessage(EntityPlayerMP owner) {
        ITextComponent head = new TextComponentTranslation("el.msg.inviteReceived", owner.getName());
        head.getStyle().setColor(TextFormatting.AQUA);

        ITextComponent accept = new TextComponentString("[ " + tr(owner, "el.btn.accept") + " ]");
        accept.getStyle().setColor(TextFormatting.GREEN);
        accept.getStyle().setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/enderlink accept " + owner.getName()));
        accept.getStyle().setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TextComponentString("/enderlink accept " + owner.getName())));

        ITextComponent reject = new TextComponentString("[ " + tr(owner, "el.btn.reject") + " ]");
        reject.getStyle().setColor(TextFormatting.RED);
        reject.getStyle().setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/enderlink reject " + owner.getName()));

        return head.appendText("  ").appendSibling(accept).appendText(" ").appendSibling(reject);
    }

    /** 服务端拿不到客户端语言，用中文兜底；客户端会用翻译键重绘。 */
    private static String tr(EntityPlayerMP p, String key) {
        if ("el.btn.accept".equals(key)) {
            return "接受";
        }
        return "拒绝";
    }

    public static void accept(EntityPlayerMP viewer, UUID owner, String ownerName) {
        ChestData c = data(viewer).find(owner);
        if (c == null) {
            viewer.sendMessage(Lang.err("el.msg.notInvited", ownerName));
            return;
        }
        ShareEntry e = c.findShare(viewer.getUniqueID());
        if (e == null) {
            viewer.sendMessage(Lang.err("el.msg.notInvited", ownerName));
            return;
        }
        e.accepted = true;
        e.name = viewer.getName();
        e.boundToken = Ids.token(viewer.getUniqueID());
        e.suspect = false;
        e.pendingToken = null;
        data(viewer).markDirty();
        viewer.sendMessage(Lang.ok("el.msg.accepted", ownerName));
        EntityPlayerMP o = viewer.mcServer.getPlayerList().getPlayerByUUID(owner);
        if (o != null) {
            o.sendMessage(Lang.ok("el.msg.acceptedOwner", viewer.getName()));
            syncTo(o);
        }
        syncTo(viewer);
    }

    public static void reject(EntityPlayerMP viewer, UUID owner, String ownerName) {
        ChestData c = data(viewer).find(owner);
        if (c == null) {
            viewer.sendMessage(Lang.err("el.msg.notInvited", ownerName));
            return;
        }
        ShareEntry e = c.findShare(viewer.getUniqueID());
        if (e == null || e.accepted) {
            viewer.sendMessage(Lang.err("el.msg.notInvited", ownerName));
            return;
        }
        c.removeShare(viewer.getUniqueID());
        data(viewer).markDirty();
        viewer.sendMessage(Lang.ok("el.msg.rejected", ownerName));
        EntityPlayerMP o = viewer.mcServer.getPlayerList().getPlayerByUUID(owner);
        if (o != null) {
            o.sendMessage(Lang.tip("el.msg.rejectedOwner", viewer.getName()));
            syncTo(o);
        }
        syncTo(viewer);
    }

    public static void revoke(EntityPlayerMP owner, String targetName) {
        ChestData c = data(owner).chest(owner.getUniqueID(), owner.getName());
        ShareEntry found = null;
        for (ShareEntry e : c.shares.values()) {
            if (e.name != null && e.name.equalsIgnoreCase(targetName)) {
                found = e;
                break;
            }
        }
        if (found == null) {
            owner.sendMessage(Lang.err("el.msg.notShared", targetName));
            return;
        }
        c.removeShare(found.viewer);
        data(owner).markDirty();
        owner.sendMessage(Lang.ok("el.msg.revoked", targetName));
        EntityPlayerMP t = owner.mcServer.getPlayerList().getPlayerByUUID(found.viewer);
        if (t != null) {
            t.sendMessage(Lang.tip("el.msg.revokedViewer", owner.getName()));
            syncTo(t);
        }
        syncTo(owner);
    }

    public static void leave(EntityPlayerMP viewer, UUID owner, String ownerName) {
        ChestData c = data(viewer).find(owner);
        if (c == null) {
            viewer.sendMessage(Lang.err("el.msg.notShared", ownerName));
            return;
        }
        c.removeShare(viewer.getUniqueID());
        data(viewer).markDirty();
        viewer.sendMessage(Lang.ok("el.msg.left", ownerName));
        EntityPlayerMP o = viewer.mcServer.getPlayerList().getPlayerByUUID(owner);
        if (o != null) {
            o.sendMessage(Lang.tip("el.msg.leftOwner", viewer.getName()));
            syncTo(o);
        }
        syncTo(viewer);
    }

    // ---------------- 禁取 ----------------

    public static void ban(EntityPlayerMP owner, String targetName, String itemKey) {
        ChestData c = data(owner).chest(owner.getUniqueID(), owner.getName());
        ShareEntry e = byName(c, targetName);
        if (e == null) {
            owner.sendMessage(Lang.err("el.msg.notShared", targetName));
            return;
        }
        if (itemKey == null || itemKey.isEmpty()) {
            return;
        }
        if (e.banned.add(itemKey)) {
            data(owner).markDirty();
        }
        owner.sendMessage(Lang.ok("el.msg.banned", itemDisplay(itemKey), targetName));
        EntityPlayerMP t = owner.mcServer.getPlayerList().getPlayerByUUID(e.viewer);
        if (t != null) {
            syncTo(t);
        }
        syncTo(owner);
    }

    public static void unban(EntityPlayerMP owner, String targetName, String itemKey) {
        ChestData c = data(owner).chest(owner.getUniqueID(), owner.getName());
        ShareEntry e = byName(c, targetName);
        if (e == null) {
            owner.sendMessage(Lang.err("el.msg.notShared", targetName));
            return;
        }
        if (e.banned.remove(itemKey)) {
            data(owner).markDirty();
        }
        owner.sendMessage(Lang.ok("el.msg.unbanned", itemDisplay(itemKey), targetName));
        syncTo(owner);
    }

    private static ShareEntry byName(ChestData c, String name) {
        if (name == null) {
            return null;
        }
        for (ShareEntry e : c.shares.values()) {
            if (e.name != null && e.name.equalsIgnoreCase(name)) {
                return e;
            }
        }
        return null;
    }

    public static String itemKey(ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.getItem() == Items.AIR) {
            return "";
        }
        return stack.getItem().getRegistryName().toString();
    }

    public static String itemDisplay(String key) {
        net.minecraft.item.Item item = net.minecraft.item.Item.getByNameOrId(key);
        if (item == null) {
            return key;
        }
        return new ItemStack(item).getDisplayName();
    }

    // ---------------- 打箱 ----------------

    public static void openOwn(EntityPlayerMP p) {
        open(p, p.getUniqueID(), p.getName());
    }

    /** 第一阶段：校验并发 OPEN 包，客户端收到后回 openConfirm 才真正开窗口。 */
    public static void open(EntityPlayerMP p, UUID owner, String ownerName) {
        EnderLinkData data = data(p);
        boolean own = owner.equals(p.getUniqueID());
        ChestData c = data.find(owner);
        if (!own) {
            if (c == null) {
                p.sendMessage(Lang.err("el.msg.notShared", ownerName));
                return;
            }
            ShareEntry e = c.findShare(p.getUniqueID());
            if (e == null || !e.accepted) {
                p.sendMessage(Lang.err("el.msg.notShared", ownerName));
                return;
            }
            String tok = Ids.token(p.getUniqueID());
            if (e.boundToken == null) {
                e.boundToken = tok;
                data.markDirty();
            } else if (tok != null && !tok.equals(e.boundToken)) {
                e.suspect = true;
                e.pendingToken = tok;
                e.pendingAt = System.currentTimeMillis();
                data.markDirty();
                p.sendMessage(Lang.err("el.msg.suspectDenied"));
                EntityPlayerMP o = p.mcServer.getPlayerList().getPlayerByUUID(owner);
                if (o != null) {
                    o.sendMessage(Lang.err("el.msg.rebindRequest", p.getName()));
                    syncTo(o);
                }
                return;
            }
        }
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("owner", owner.toString());
        tag.setString("name", ownerName == null ? "" : ownerName);
        tag.setBoolean("own", own);
        tag.setBoolean("canPut", own || Config.allowViewerPut);
        if (!own && c != null) {
            ShareEntry e = c.findShare(p.getUniqueID());
            if (e != null) {
                NBTTagList banned = new NBTTagList();
                for (String key : e.banned) {
                    banned.appendTag(new NBTTagString(key));
                }
                tag.setTag("banned", banned);
            }
        }
        Net.send(p, MsgS2C.OPEN, tag);
    }

    public static void openConfirm(EntityPlayerMP p, UUID owner) {
        PENDING_OWNER.put(p.getUniqueID(), owner);
        PENDING_NAME.put(p.getUniqueID(), p.getName());
        p.openGui(EnderLink.instance, GuiHandler.CHEST, p.world, 0, 0, 0);
    }

    // ---------------- 换机批准 ----------------

    public static void trust(EntityPlayerMP owner, String targetName) {
        ChestData c = data(owner).chest(owner.getUniqueID(), owner.getName());
        ShareEntry e = byName(c, targetName);
        if (e == null) {
            owner.sendMessage(Lang.err("el.msg.notShared", targetName));
            return;
        }
        if (e.pendingToken == null) {
            owner.sendMessage(Lang.tip("el.msg.noPending", targetName));
            return;
        }
        e.boundToken = e.pendingToken;
        e.pendingToken = null;
        e.suspect = false;
        data(owner).markDirty();
        owner.sendMessage(Lang.ok("el.msg.rebindApproved", targetName));
        EntityPlayerMP t = owner.mcServer.getPlayerList().getPlayerByUUID(e.viewer);
        if (t != null) {
            t.sendMessage(Lang.ok("el.msg.rebindApprovedViewer", owner.getName()));
            syncTo(t);
        }
        syncTo(owner);
    }

    // ---------------- 导入原版箱 ----------------

    public static void importVanilla(EntityPlayerMP p) {
        IInventory vanilla = p.getInventoryEnderChest();
        ChestData c = data(p).chest(p.getUniqueID(), p.getName());
        // 1) 备份
        try {
            File dir = new File(p.mcServer.getDataDirectory(), "enderlink-backup");
            dir.mkdirs();
            NBTTagCompound backup = new NBTTagCompound();
            NBTTagList items = new NBTTagList();
            for (int i = 0; i < vanilla.getSizeInventory(); i++) {
                ItemStack s = vanilla.getStackInSlot(i);
                if (s != null && !s.isEmpty()) {
                    NBTTagCompound t = new NBTTagCompound();
                    t.setByte("Slot", (byte) i);
                    s.writeToNBT(t);
                    items.appendTag(t);
                }
            }
            backup.setTag("Items", items);
            File out = new File(dir, "backup-" + p.getName() + "-" + System.currentTimeMillis() + ".dat");
            net.minecraft.nbt.CompressedStreamTools.write(backup, out);
        } catch (Exception e) {
            p.sendMessage(Lang.err("el.msg.importFail", String.valueOf(e.getMessage())));
            return;
        }

        int moved = 0;
        int left = 0;
        for (int i = 0; i < vanilla.getSizeInventory(); i++) {
            ItemStack stack = vanilla.getStackInSlot(i);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            ItemStack rest = insertInto(c, stack);
            if (rest.isEmpty()) {
                moved += stack.getCount();
                vanilla.setInventorySlotContents(i, ItemStack.EMPTY);
            } else {
                int delta = stack.getCount() - rest.getCount();
                moved += delta;
                left += rest.getCount();
                vanilla.setInventorySlotContents(i, rest);
            }
        }
        vanilla.markDirty();
        p.inventoryContainer.detectAndSendChanges();
        data(p).markDirty();

        // 2) 复查：已搬走的槽位必须真的空了
        int remain = 0;
        for (int i = 0; i < vanilla.getSizeInventory(); i++) {
            ItemStack s = vanilla.getStackInSlot(i);
            if (s != null && !s.isEmpty()) {
                remain += s.getCount();
            }
        }
        if (remain != left) {
            p.sendMessage(Lang.err("el.msg.importFail", "verify " + remain + "/" + left));
            return;
        }
        if (moved == 0 && left == 0) {
            p.sendMessage(Lang.tip("el.msg.importNone"));
        } else {
            p.sendMessage(Lang.ok("el.msg.importDone", moved, left));
        }
        syncTo(p);
    }

    private static ItemStack insertInto(ChestData c, ItemStack stack) {
        ItemStack rest = stack.copy();
        // 先堆叠
        for (int i = 0; i < ChestData.SIZE && !rest.isEmpty(); i++) {
            ItemStack slot = c.slots[i];
            if (!slot.isEmpty() && ItemStack.areItemsEqual(slot, rest)
                    && ItemStack.areItemStackTagsEqual(slot, rest)) {
                int room = slot.getMaxStackSize() - slot.getCount();
                if (room > 0) {
                    int n = Math.min(room, rest.getCount());
                    slot.grow(n);
                    rest.shrink(n);
                }
            }
        }
        // 再放空位
        for (int i = 0; i < ChestData.SIZE && !rest.isEmpty(); i++) {
            if (c.slots[i].isEmpty()) {
                c.slots[i] = rest.copy();
                rest = ItemStack.EMPTY;
            }
        }
        return rest;
    }

    // ---------------- 同步 ----------------

    public static void syncTo(EntityPlayerMP p) {
        NBTTagCompound tag = new NBTTagCompound();
        EnderLinkData data = data(p);

        ChestData own = data.chest(p.getUniqueID(), p.getName());
        NBTTagCompound ownTag = new NBTTagCompound();
        ownTag.setString("name", p.getName());
        ownTag.setInteger("used", used(own));
        tag.setTag("own", ownTag);

        NBTTagList received = new NBTTagList();
        NBTTagList invites = new NBTTagList();
        for (ChestData c : data.chests.values()) {
            if (c.owner.equals(p.getUniqueID())) {
                continue;
            }
            ShareEntry e = c.findShare(p.getUniqueID());
            if (e == null) {
                continue;
            }
            NBTTagCompound t = new NBTTagCompound();
            t.setString("owner", c.owner.toString());
            t.setString("name", c.ownerName);
            t.setInteger("banned", e.banned.size());
            t.setBoolean("suspect", e.suspect);
            t.setBoolean("pending", e.pendingToken != null);
            if (e.accepted) {
                received.appendTag(t);
            } else {
                invites.appendTag(t);
            }
        }
        tag.setTag("received", received);
        tag.setTag("invites", invites);

        NBTTagList mine = new NBTTagList();
        for (ShareEntry e : own.shares.values()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("viewer", e.viewer.toString());
            t.setString("name", e.name == null ? "" : e.name);
            t.setBoolean("accepted", e.accepted);
            t.setInteger("banned", e.banned.size());
            t.setBoolean("bound", e.boundToken != null);
            t.setBoolean("pending", e.pendingToken != null);
            t.setBoolean("online", p.mcServer.getPlayerList().getPlayerByUUID(e.viewer) != null);
            NBTTagList bannedKeys = new NBTTagList();
            for (String key : e.banned) {
                bannedKeys.appendTag(new NBTTagString(key));
            }
            t.setTag("bannedKeys", bannedKeys);
            mine.appendTag(t);
        }
        tag.setTag("mine", mine);

        NBTTagCompound cfg = new NBTTagCompound();
        cfg.setBoolean("notifyOwnerOnTake", Config.notifyOwnerOnTake);
        cfg.setBoolean("notifyOwnerOnPut", Config.notifyOwnerOnPut);
        cfg.setBoolean("notifyViewerOnTake", Config.notifyViewerOnTake);
        cfg.setBoolean("notifyViewerOnPut", Config.notifyViewerOnPut);
        cfg.setBoolean("showBlockedBanner", Config.showBlockedBanner);
        cfg.setBoolean("allowViewerPut", Config.allowViewerPut);
        tag.setTag("config", cfg);

        tag.setString("token", Ids.shortToken(Ids.token(p.getUniqueID())));
        Net.send(p, MsgS2C.SYNC, tag);
    }

    public static int used(ChestData c) {
        int n = 0;
        for (ItemStack s : c.slots) {
            if (!s.isEmpty()) {
                n++;
            }
        }
        return n;
    }

    public static List<ShareEntry> bansOf(ChestData c, UUID viewer) {
        List<ShareEntry> out = new ArrayList<>();
        ShareEntry e = c.findShare(viewer);
        if (e != null) {
            out.add(e);
        }
        return out;
    }
}
