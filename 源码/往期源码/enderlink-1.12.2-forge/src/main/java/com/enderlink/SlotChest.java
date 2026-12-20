package com.enderlink;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/** 箱子槽位：取/放都走容器的权限判定，服务端同样生效。 */
public class SlotChest extends Slot {

    private final ContainerEnderLink container;
    private final int index;

    public SlotChest(IInventory inventory, int index, int x, int y, ContainerEnderLink container) {
        super(inventory, index, x, y);
        this.container = container;
        this.index = index;
    }

    @Override
    public boolean isItemValid(ItemStack stack) {
        return container.canInsertAt(index, stack);
    }

    @Override
    public boolean canTakeStack(EntityPlayer player) {
        return container.canExtractFrom(index);
    }

    @Override
    public void onSlotChanged() {
        super.onSlotChanged();
        container.slotChanged(index);
    }

    @Override
    public ItemStack onTake(EntityPlayer player, ItemStack stack) {
        container.afterTake(index, stack);
        return super.onTake(player, stack);
    }
}
