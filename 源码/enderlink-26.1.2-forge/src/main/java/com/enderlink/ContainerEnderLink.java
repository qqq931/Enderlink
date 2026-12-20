package com.enderlink;

import java.util.UUID;

import com.enderlink.data.EnderLinkData;
import com.enderlink.net.Net;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;

/** 共享箱容器：27 格 + 玩家背包，禁取在槽位层强制。 */
public class ContainerEnderLink extends AbstractContainerMenu {

    public final UUID owner;
    public final String ownerName;
    public final boolean own;
    public final Container chest;
    public final ServerPlayer viewer;

    /** 服务端构造：绑定存档里的真实数据。 */
    public ContainerEnderLink(int id, Inventory pinv, UUID owner, String ownerName, boolean own,
                              Container chest, ServerPlayer viewer) {
        super(ModContainers.CHEST.get(), id);
        this.owner = owner;
        this.ownerName = ownerName == null ? "" : ownerName;
        this.own = own;
        this.chest = chest == null ? new SimpleContainer(27) : chest;
        this.viewer = viewer;

        for (int i = 0; i < 27; i++) {
            this.addSlot(new SlotChest(this.chest, i, 29 + (i % 9) * 18, 48 + (i / 9) * 18, this));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(pinv, col + row * 9 + 9, 29 + col * 18, 124 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(pinv, col, 29 + col * 18, 186));
        }
    }

    /** 客户端构造：只用于显示。 */
    public static ContainerEnderLink clientSide(int id, Inventory pinv, UUID owner, String ownerName, boolean own) {
        return new ContainerEnderLink(id, pinv, owner, ownerName, own, new SimpleContainer(27), null);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    /** 访客是否可以往箱子里放东西：能放，只有被禁取的物品拿不走。 */
    public boolean canPut() {
        return true;
    }

    public boolean isBanned(ItemStack stack) {
        if (own || stack.isEmpty() || viewer == null) {
            return false;
        }
        EnderLinkData data = EnderLinkData.get(viewer.level().getServer());
        EnderLinkData.Chest c = data.find(owner);
        if (c == null) {
            return false;
        }
        EnderLinkData.Share s = c.shares.get(viewer.getUUID());
        if (s == null) {
            return false;
        }
        String id = String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        return s.banned(id);
    }

    public void notifyBlocked(ItemStack stack, boolean hand) {
        if (viewer == null || stack.isEmpty()) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("item", stack.getDisplayName().getString());
        tag.putString("id", String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem())));
        tag.putBoolean("hand", hand);
        Net.send(viewer, Net.S2C.BLOCKED, tag);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack moved = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return moved;
        }
        ItemStack stack = slot.getItem();
        moved = stack.copy();
        if (index < 27) {
            if (isBanned(stack)) {
                notifyBlocked(stack, false);
                return ItemStack.EMPTY;
            }
            if (!this.moveItemStackTo(stack, 27, 63, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!this.moveItemStackTo(stack, 0, 27, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return moved;
    }

    /** 共享箱槽位：禁取在这里拦下，服务端说了算。 */
    public static class SlotChest extends Slot {

        private final ContainerEnderLink container;
        private long lastNotice;

        public SlotChest(Container inventory, int index, int x, int y, ContainerEnderLink container) {
            super(inventory, index, x, y);
            this.container = container;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !container.isBanned(stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            ItemStack stack = getItem();
            if (container.isBanned(stack)) {
                long now = System.currentTimeMillis();
                if (now - lastNotice > 700L) {
                    lastNotice = now;
                    container.notifyBlocked(stack, true);
                }
                return false;
            }
            return true;
        }
    }
}
