package com.enderlink.screen;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

import java.util.Set;

public class EnderLinkSlot extends Slot {
	private final Set<String> banned;
	private final boolean enforce;
	private final boolean allowInsert;

	public EnderLinkSlot(Inventory inventory, int index, int x, int y, Set<String> banned, boolean enforce, boolean allowInsert) {
		super(inventory, index, x, y);
		this.banned = banned;
		this.enforce = enforce;
		this.allowInsert = allowInsert;
	}

	public boolean isBanned(ItemStack stack) {
		return enforce && !stack.isEmpty() && banned.contains(EnderLinkInventory.itemId(stack));
	}

	@Override
	public boolean canTakeItems(PlayerEntity player) {
		return !isBanned(getStack());
	}

	@Override
	public boolean canInsert(ItemStack stack) {
		return this.allowInsert && !isBanned(stack);
	}
}