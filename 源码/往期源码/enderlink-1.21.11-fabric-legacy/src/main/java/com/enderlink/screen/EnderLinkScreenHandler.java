package com.enderlink.screen;

import com.enderlink.data.EnderLinkStore;
import com.enderlink.data.EnderLinkStore.Chest;
import com.enderlink.data.EnderLinkStore.Share;
import com.enderlink.net.EnderLinkNet;
import com.enderlink.net.OpenData;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class EnderLinkScreenHandler extends ScreenHandler {
	public static final int SLOT_COUNT = EnderLinkStore.SLOT_COUNT;

	public final UUID owner;
	public final String ownerName;
	public final boolean own;

	private final Chest chest;
	private final Inventory chestInventory;
	private final Set<String> banned;
	private Map<String, Integer> bannedBaseline = new HashMap<>();

	public EnderLinkScreenHandler(int syncId, PlayerInventory playerInventory, OpenData data) {
		this(syncId, playerInventory, data.owner(), data.ownerName(), data.own());
	}

	public EnderLinkScreenHandler(int syncId, PlayerInventory playerInventory, UUID owner, String ownerName, boolean own) {
		super(ModScreenHandlers.ENDER_LINK, syncId);
		this.owner = owner;
		this.ownerName = ownerName;
		this.own = own;

		if (playerInventory.player instanceof ServerPlayerEntity) {
			this.chest = EnderLinkStore.chest(owner, ownerName);
			this.chestInventory = new EnderLinkInventory(this.chest.items);
			Share share = this.chest.shares.get(playerInventory.player.getUuid());
			this.banned = (own || share == null) ? Set.of() : share.banned;
		} else {
			this.chest = null;
			this.chestInventory = new SimpleInventory(SLOT_COUNT);
			this.banned = Set.of();
		}

		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				int index = col + row * 9;
				this.addSlot(new EnderLinkSlot(this.chestInventory, index, 10 + col * 18, 26 + row * 18, this.banned, !own,
						own || com.enderlink.EnderLinkConfig.allowViewerPut));
			}
		}
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 10 + col * 18, 100 + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			this.addSlot(new Slot(playerInventory, col, 10 + col * 18, 158));
		}
		this.bannedBaseline = this.bannedCounts();
	}

	public Inventory getChestInventory() {
		return this.chestInventory;
	}

	@Override
	public boolean canUse(PlayerEntity player) {
		return true;
	}

	@Override
	public ItemStack quickMove(PlayerEntity player, int index) {
		ItemStack result = ItemStack.EMPTY;
		Slot slot = this.slots.get(index);
		if (slot == null || !slot.hasStack()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getStack();
		result = stack.copy();
		if (index < SLOT_COUNT) {
			if (slot instanceof EnderLinkSlot enderSlot && enderSlot.isBanned(stack)) {
				this.warnBanned(player, stack);
				return ItemStack.EMPTY;
			}
			if (!this.insertItem(stack, SLOT_COUNT, this.slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else {
			if (!this.insertItem(stack, 0, SLOT_COUNT, false)) {
				return ItemStack.EMPTY;
			}
		}
		if (stack.isEmpty()) {
			slot.setStack(ItemStack.EMPTY);
		} else {
			slot.markDirty();
		}
		return result;
	}

	@Override
	public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
		if (!this.own && slotIndex >= 0 && slotIndex < SLOT_COUNT) {
			Slot slot = this.slots.get(slotIndex);
			if (slot instanceof EnderLinkSlot enderSlot && enderSlot.isBanned(slot.getStack())) {
				this.warnBanned(player, slot.getStack());
				return;
			}
		}
		Map<String, Integer> before = this.snapshot();
		this.bannedBaseline = this.bannedCounts();
		super.onSlotClick(slotIndex, button, actionType, player);
		if (this.chest != null && player instanceof ServerPlayerEntity serverPlayer) {
			this.restoreBanned(serverPlayer);
			this.diff(before, serverPlayer);
		}
	}

	/** 被禁物品的整数快照，用于事后回滚（连点、双击收拢都可能绕过 canTakeItems）。 */
	private Map<String, Integer> bannedCounts() {
		Map<String, Integer> map = new HashMap<>();
		if (this.own || this.banned.isEmpty()) {
			return map;
		}
		for (int i = 0; i < this.chestInventory.size(); i++) {
			ItemStack stack = this.chestInventory.getStack(i);
			if (stack.isEmpty()) {
				continue;
			}
			String id = EnderLinkInventory.itemId(stack);
			if (this.banned.contains(id)) {
				map.merge(id, stack.getCount(), Integer::sum);
			}
		}
		return map;
	}

	/** 任何绕过前置拦截的取走动作，都在这里把物品从访客身上抓回箱子。 */
	private void restoreBanned(ServerPlayerEntity player) {
		if (this.own || this.banned.isEmpty()) {
			return;
		}
		Map<String, Integer> before = this.bannedBaseline;
		Map<String, Integer> after = this.bannedCounts();
		String caughtId = null;
		for (String id : this.banned) {
			int b = before.getOrDefault(id, 0);
			int a = after.getOrDefault(id, 0);
			if (a >= b) {
				continue;
			}
			int need = b - a;
			ItemStack stack = this.stackById(id, need);
			if (stack.isEmpty()) {
				continue;
			}
			int remaining = this.takeBack(player, id, stack.getCount());
			stack.setCount(stack.getCount() - remaining);
			boolean all = this.insertItem(stack, 0, SLOT_COUNT, false);
			ItemStack torn = stack;
			if (!all && !torn.isEmpty()) {
				player.dropItem(torn, false);
			}
			if (caughtId == null) {
				caughtId = id;
			}
		}
		if (caughtId != null) {
			this.warnBanned(player, this.stackById(caughtId, 1));
		}
		this.bannedBaseline = this.bannedCounts();
	}

	private int takeBack(ServerPlayerEntity player, String id, int amount) {
		int need = amount;
		PlayerInventory inventory = player.getInventory();
		for (int i = 0; i < inventory.size() && need > 0; i++) {
			ItemStack stack = inventory.getStack(i);
			if (stack.isEmpty() || !EnderLinkInventory.itemId(stack).equals(id)) {
				continue;
			}
			int take = Math.min(need, stack.getCount());
			stack.decrement(take);
			need -= take;
			if (stack.isEmpty()) {
				inventory.setStack(i, ItemStack.EMPTY);
			}
		}
		ItemStack cursor = this.getCursorStack();
		if (need > 0 && !cursor.isEmpty() && EnderLinkInventory.itemId(cursor).equals(id)) {
			int take = Math.min(need, cursor.getCount());
			cursor.decrement(take);
			need -= take;
			this.setCursorStack(cursor.isEmpty() ? ItemStack.EMPTY : cursor);
		}
		return need;
	}

	private ItemStack stackById(String id, int count) {
		net.minecraft.util.Identifier identifier = net.minecraft.util.Identifier.tryParse(id);
		if (identifier == null) {
			return ItemStack.EMPTY;
		}
		net.minecraft.item.Item item = net.minecraft.registry.Registries.ITEM.get(identifier);
		if (item == null) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = new ItemStack(item, Math.max(1, count));
		return stack;
	}

	private void warnBanned(PlayerEntity player, ItemStack stack) {
		if (player instanceof ServerPlayerEntity serverPlayer) {
			EnderLinkNet.notifyBlocked(serverPlayer, stack);
		}
	}

	private Map<String, Integer> snapshot() {
		Map<String, Integer> map = new HashMap<>();
		for (int i = 0; i < this.chestInventory.size(); i++) {
			ItemStack stack = this.chestInventory.getStack(i);
			if (!stack.isEmpty()) {
				String id = EnderLinkInventory.itemId(stack);
				map.merge(id, stack.getCount(), Integer::sum);
			}
		}
		return map;
	}

	private void diff(Map<String, Integer> before, ServerPlayerEntity player) {
		Map<String, Integer> after = this.snapshot();
		for (String id : after.keySet()) {
			int oldCount = before.getOrDefault(id, 0);
			int newCount = after.get(id);
			if (newCount > oldCount) {
				ItemStack sample = this.sample(id, newCount - oldCount);
				if (!sample.isEmpty()) {
					EnderLinkNet.notifyPut(player, this.chest, sample);
				}
			}
		}
		for (String id : before.keySet()) {
			int oldCount = before.get(id);
			int newCount = after.getOrDefault(id, 0);
			if (newCount < oldCount) {
				ItemStack sample = this.sample(id, oldCount - newCount);
				if (!sample.isEmpty()) {
					EnderLinkNet.notifyTake(player, this.chest, sample);
				}
			}
		}
	}

	private ItemStack sample(String id, int count) {
		for (int i = 0; i < this.chestInventory.size(); i++) {
			ItemStack stack = this.chestInventory.getStack(i);
			if (!stack.isEmpty() && EnderLinkInventory.itemId(stack).equals(id)) {
				ItemStack copy = stack.copy();
				copy.setCount(count);
				return copy;
			}
		}
		return ItemStack.EMPTY;
	}
}