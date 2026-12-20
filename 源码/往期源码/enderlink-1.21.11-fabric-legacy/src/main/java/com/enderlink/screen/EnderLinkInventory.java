package com.enderlink.screen;

import com.enderlink.data.EnderLinkStore;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

import java.util.Arrays;

public class EnderLinkInventory implements Inventory {
	private final ItemStack[] items;

	public EnderLinkInventory(ItemStack[] items) {
		this.items = items;
		for (int i = 0; i < items.length; i++) {
			if (items[i] == null) {
				items[i] = ItemStack.EMPTY;
			}
		}
	}

	public static String itemId(ItemStack stack) {
		return stack == null || stack.isEmpty() ? "" : Registries.ITEM.getId(stack.getItem()).toString();
	}

	@Override
	public int size() {
		return items.length;
	}

	@Override
	public boolean isEmpty() {
		for (ItemStack stack : items) {
			if (!stack.isEmpty()) {
				return false;
			}
		}
		return true;
	}

	@Override
	public ItemStack getStack(int slot) {
		ItemStack stack = items[slot];
		return stack == null ? ItemStack.EMPTY : stack;
	}

	@Override
	public ItemStack removeStack(int slot, int amount) {
		ItemStack stack = getStack(slot);
		if (stack.isEmpty() || amount <= 0) {
			return ItemStack.EMPTY;
		}
		ItemStack split = stack.split(amount);
		if (stack.isEmpty()) {
			items[slot] = ItemStack.EMPTY;
		}
		markDirty();
		return split;
	}

	@Override
	public ItemStack removeStack(int slot) {
		ItemStack stack = getStack(slot);
		items[slot] = ItemStack.EMPTY;
		markDirty();
		return stack;
	}

	@Override
	public void setStack(int slot, ItemStack stack) {
		items[slot] = stack;
		markDirty();
	}

	@Override
	public void markDirty() {
		EnderLinkStore.markDirty();
	}

	@Override
	public boolean canPlayerUse(PlayerEntity player) {
		return true;
	}

	@Override
	public void clear() {
		Arrays.fill(items, ItemStack.EMPTY);
		markDirty();
	}
}