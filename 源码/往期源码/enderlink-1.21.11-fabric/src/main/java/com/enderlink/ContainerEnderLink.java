package com.enderlink;

import java.util.UUID;

import com.enderlink.data.EnderLinkData;
import com.enderlink.net.Net;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/** 共享箱容器：27 格 + 玩家背包，禁取在槽位层强制。 */
public class ContainerEnderLink extends ScreenHandler {

    public final UUID owner;
    public final String ownerName;
    public final boolean own;
    public final Inventory chest;
    public final ServerPlayerEntity viewer;

    /** 服务端构造：绑定存档里的真实箱子。 */
    public ContainerEnderLink(int id, PlayerInventory pinv, UUID owner, String ownerName, boolean own,
                              Inventory chest, ServerPlayerEntity viewer) {
        super(ModContainers.CHEST, id);
        this.owner = owner;
        this.ownerName = ownerName == null ? "" : ownerName;
        this.own = own;
        this.chest = chest == null ? new SimpleInventory(27) : chest;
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

    /** 客户端构造：显示用，真实数据在服务端。 */
    public static ContainerEnderLink client(int id, PlayerInventory pinv) {
        com.enderlink.client.ClientState.Pending p = com.enderlink.client.ClientState.pending;
        UUID owner = p == null ? new UUID(0L, 0L) : p.owner;
        String name = p == null ? "" : p.name;
        boolean own = p != null && p.own;
        return new ContainerEnderLink(id, pinv, owner, name, own, new SimpleInventory(27), null);
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return true;
    }

    /** 访客是否可以往箱子里放东西。 */
    public boolean canPut() {
        return true;
    }

    public boolean isBanned(ItemStack stack) {
        if (own || stack.isEmpty() || viewer == null) {
            return false;
        }
        EnderLinkData data = EnderLinkData.get(viewer.getEntityWorld().getServer());
        EnderLinkData.Chest c = data.find(owner);
        if (c == null) {
            return false;
        }
        EnderLinkData.Share s = c.shares.get(viewer.getUuid());
        if (s == null) {
            return false;
        }
        String id = String.valueOf(Registries.ITEM.getId(stack.getItem()));
        return s.banned(id);
    }

    public void notifyBlocked(ItemStack stack, boolean hand) {
        if (viewer == null || stack.isEmpty()) {
            return;
        }
        NbtCompound tag = new NbtCompound();
        tag.putString("item", stack.getName().getString());
        tag.putString("id", String.valueOf(Registries.ITEM.getId(stack.getItem())));
        tag.putBoolean("hand", hand);
        Net.send(viewer, Net.BLOCKED, tag);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        ItemStack moved = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasStack()) {
            return moved;
        }
        ItemStack stack = slot.getStack();
        moved = stack.copy();
        if (index < 27) {
            if (isBanned(stack)) {
                notifyBlocked(stack, false);
                return ItemStack.EMPTY;
            }
            if (!this.insertItem(stack, 27, 63, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!this.insertItem(stack, 0, 27, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        return moved;
    }

    /** 共享箱槽位：禁取在这里拦下，服务端说了算。 */
    public static class SlotChest extends Slot {

        private final ContainerEnderLink container;
        private long lastNotice;

        public SlotChest(Inventory inventory, int index, int x, int y, ContainerEnderLink container) {
            super(inventory, index, x, y);
            this.container = container;
        }

        @Override
        public boolean canInsert(ItemStack stack) {
            return !container.isBanned(stack);
        }

        @Override
        public boolean canTakeItems(PlayerEntity player) {
            ItemStack stack = getStack();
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
