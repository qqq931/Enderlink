package com.enderlink;

import com.enderlink.data.ChestData;
import com.enderlink.data.EnderLinkData;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;

/** 直接把 ChestData 的 27 格包装成 IInventory，改动即时落到存档。 */
public class InventoryChest implements IInventory {

    private final ChestData chest;
    private final EnderLinkData data;
    private final String title;

    public InventoryChest(ChestData chest, EnderLinkData data) {
        this.chest = chest;
        this.data = data;
        this.title = chest.ownerName == null ? "EnderLink" : chest.ownerName;
    }

    @Override
    public int getSizeInventory() {
        return ChestData.SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack s : chest.slots) {
            if (!s.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        return index >= 0 && index < ChestData.SIZE ? chest.slots[index] : ItemStack.EMPTY;
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        ItemStack s = getStackInSlot(index);
        if (s.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack out;
        if (s.getCount() <= count) {
            out = s;
            chest.slots[index] = ItemStack.EMPTY;
        } else {
            out = s.splitStack(count);
        }
        markDirty();
        return out;
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        ItemStack s = getStackInSlot(index);
        chest.slots[index] = ItemStack.EMPTY;
        markDirty();
        return s;
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        chest.slots[index] = stack == null ? ItemStack.EMPTY : stack;
        markDirty();
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public void markDirty() {
        data.markDirty();
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        return true;
    }

    @Override
    public void openInventory(EntityPlayer player) {
    }

    @Override
    public void closeInventory(EntityPlayer player) {
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        return true;
    }

    @Override
    public int getField(int id) {
        return 0;
    }

    @Override
    public void setField(int id, int value) {
    }

    @Override
    public int getFieldCount() {
        return 0;
    }

    @Override
    public void clear() {
        for (int i = 0; i < ChestData.SIZE; i++) {
            chest.slots[i] = ItemStack.EMPTY;
        }
        markDirty();
    }

    @Override
    public String getName() {
        return title;
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TextComponentString(title);
    }
}
