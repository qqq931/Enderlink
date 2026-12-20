package com.enderlink;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/** 共享箱界面容器。禁取/可放权限都在服务端这里拦截。 */
public class ContainerEnderLink extends Container {

    private final IInventory chest;
    private final boolean own;
    private final boolean canPut;
    private final Set<String> banned;
    private final UUID ownerId;
    private final String ownerName;
    private final EntityPlayer viewer;

    public ContainerEnderLink(EntityPlayer viewer, IInventory chest, boolean own, boolean canPut,
                              Set<String> banned, UUID ownerId, String ownerName) {
        this.viewer = viewer;
        this.chest = chest;
        this.own = own;
        this.canPut = canPut;
        this.banned = banned == null ? new HashSet<String>() : banned;
        this.ownerId = ownerId;
        this.ownerName = ownerName;

        chest.openInventory(viewer);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new SlotChest(chest, col + row * 9, 29 + col * 18, 48 + row * 18, this));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(viewer.inventory, col + row * 9 + 9, 29 + col * 18, 124 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(viewer.inventory, col, 29 + col * 18, 186));
        }
    }

    public static ContainerEnderLink clientSide(EntityPlayer viewer, UUID ownerId, String ownerName,
                                                boolean own, boolean canPut, Set<String> banned) {
        InventoryBasic dummy = new InventoryBasic(ownerName, false, 27);
        return new ContainerEnderLink(viewer, dummy, own, canPut, banned, ownerId, ownerName);
    }

    public boolean isOwn() {
        return own;
    }

    public boolean isPutAllowed() {
        return own || canPut;
    }

    public String ownerName() {
        return ownerName == null ? "" : ownerName;
    }

    public boolean canExtractFrom(int index) {
        if (own) {
            return true;
        }
        ItemStack s = chest.getStackInSlot(index);
        if (s.isEmpty()) {
            return false;
        }
        return !banned.contains(SharedChests.itemKey(s));
    }

    public boolean canInsertAt(int index, ItemStack stack) {
        if (own) {
            return true;
        }
        if (!canPut) {
            return false;
        }
        return !banned.contains(SharedChests.itemKey(stack));
    }

    public void slotChanged(int index) {
        chest.markDirty();
    }

    public void afterTake(int index, ItemStack taken) {
        if (own || viewer == null || viewer.world == null || viewer.world.isRemote) {
            return;
        }
        String key = SharedChests.itemKey(taken);
        if (banned.contains(key)) {
            // 理论上不会走到这里；若走到说明有人绕过，直接塞回去
            chest.setInventorySlotContents(index, taken.copy());
            viewer.sendMessage(Lang.err("el.msg.blocked", taken.getDisplayName()));
            return;
        }
        if (!(viewer instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP mp = (EntityPlayerMP) viewer;
        EntityPlayerMP owner = mp.mcServer.getPlayerList().getPlayerByUUID(ownerId);
        if (Config.notifyOwnerOnTake && owner != null) {
            owner.sendMessage(Lang.tip("el.msg.takeNotice", viewer.getName(), ownerName,
                    taken.getDisplayName(), taken.getCount()));
        }
        if (Config.notifyViewerOnTake) {
            viewer.sendMessage(Lang.tip("el.msg.takeSelfNotice", ownerName,
                    taken.getDisplayName(), taken.getCount()));
        }
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return result;
        }
        ItemStack stack = slot.getStack();
        result = stack.copy();

        if (index < 27) {
            // 箱子 -> 背包：受禁取限制
            if (!canExtractFrom(index)) {
                if (!player.world.isRemote) {
                    player.sendMessage(Lang.err("el.msg.blocked", stack.getDisplayName()));
                    if (Config.showBlockedBanner && player instanceof EntityPlayerMP) {
                        ClientNotices.blocked((EntityPlayerMP) player, stack);
                    }
                }
                return ItemStack.EMPTY;
            }
            if (!mergeItemStack(stack, 27, inventorySlots.size(), true)) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        } else {
            // 背包 -> 箱子：受可放限制
            if (!own && !canPut) {
                if (!player.world.isRemote) {
                    player.sendMessage(Lang.err("el.msg.putDenied"));
                }
                return ItemStack.EMPTY;
            }
            if (!own && banned.contains(SharedChests.itemKey(stack))) {
                if (!player.world.isRemote) {
                    player.sendMessage(Lang.err("el.msg.blocked", stack.getDisplayName()));
                }
                return ItemStack.EMPTY;
            }
            if (!mergeItemStack(stack, 0, 27, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        return result;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return true;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        chest.closeInventory(player);
        if (!player.world.isRemote && player instanceof EntityPlayerMP) {
            SharedChests.syncTo((EntityPlayerMP) player);
        }
    }
}
