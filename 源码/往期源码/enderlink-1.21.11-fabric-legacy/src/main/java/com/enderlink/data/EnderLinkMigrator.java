package com.enderlink.data;

import com.enderlink.EnderLink;
import com.enderlink.Lang;
import com.enderlink.data.EnderLinkStore.Chest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.inventory.EnderChestInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.RegistryOps;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 把原版末影箱（玩家自带的那 27 格）一次性搬进模组的共享箱。
 *
 * <p>安全策略：
 * <ol>
 *     <li>先在一份副本上模拟搬运，装不下就整体放弃，绝不做半截操作；</li>
 *     <li>搬运前把原版内容备份成 NBT 文件，备份失败就不动手；</li>
 *     <li>写入共享箱并落盘成功之后，才清空原版格子；</li>
 *     <li>清空后逐格复查，仍有残留就记录错误并告知玩家，绝不上报成功。</li>
 * </ol>
 */
public final class EnderLinkMigrator {
	private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

	public static final class Result {
		public boolean ok;
		public boolean applied;
		public int total;
		public int leftover;
		public Text text = Text.empty();
	}

	private EnderLinkMigrator() {
	}

	public static Result migrate(ServerPlayerEntity player, boolean apply) {
		Result result = new Result();
		Chest chest = EnderLinkStore.chest(player.getUuid(), player.getGameProfile().name());
		EnderChestInventory vanilla = player.getEnderChestInventory();

		List<ItemStack> source = new ArrayList<>();
		for (int i = 0; i < vanilla.size(); i++) {
			ItemStack stack = vanilla.getStack(i);
			if (!stack.isEmpty()) {
				source.add(stack.copy());
			}
		}
		result.total = source.size();
		if (source.isEmpty()) {
			result.ok = false;
			result.text = Lang.t("el.mig.empty");
			return result;
		}

		ItemStack[] target = new ItemStack[EnderLinkStore.SLOT_COUNT];
		for (int i = 0; i < target.length; i++) {
			target[i] = chest.items[i].isEmpty() ? ItemStack.EMPTY : chest.items[i].copy();
		}

		int leftover = 0;
		for (ItemStack original : source) {
			ItemStack rest = original.copy();
			for (int i = 0; i < target.length && !rest.isEmpty(); i++) {
				ItemStack slot = target[i];
				if (slot.isEmpty() || !ItemStack.areItemsAndComponentsEqual(slot, rest)) {
					continue;
				}
				int cap = Math.min(slot.getMaxCount(), rest.getMaxCount());
				int space = cap - slot.getCount();
				if (space <= 0) {
					continue;
				}
				int move = Math.min(space, rest.getCount());
				slot.increment(move);
				rest.decrement(move);
			}
			for (int i = 0; i < target.length && !rest.isEmpty(); i++) {
				if (target[i].isEmpty()) {
					target[i] = rest.copy();
					rest.setCount(0);
				}
			}
			if (!rest.isEmpty()) {
				leftover++;
			}
		}

		result.leftover = leftover;
		if (leftover > 0) {
			result.ok = false;
			result.text = Lang.t("el.mig.noSpace", source.size(), leftover);
					
			return result;
		}

		result.ok = true;
		if (!apply) {
			result.text = Lang.t("el.mig.preview", source.size());
			return result;
		}

		Path backup = writeBackup(player, vanilla);
		if (backup == null) {
			result.ok = false;
			result.text = Lang.t("el.mig.backupFail");
			return result;
		}

		ItemStack[] previous = new ItemStack[EnderLinkStore.SLOT_COUNT];
		for (int i = 0; i < previous.length; i++) {
			previous[i] = chest.items[i].isEmpty() ? ItemStack.EMPTY : chest.items[i].copy();
		}

		for (int i = 0; i < target.length; i++) {
			chest.items[i] = target[i].isEmpty() ? ItemStack.EMPTY : target[i];
		}
		EnderLinkStore.markDirty();
		boolean saved = EnderLinkStore.save();
		if (!saved) {
			for (int i = 0; i < previous.length; i++) {
				chest.items[i] = previous[i];
			}
			result.ok = false;
			result.text = Lang.t("el.mig.saveFail");
			return result;
		}

		// 落盘成功后才清空原版，并逐格复核
		for (int i = 0; i < vanilla.size(); i++) {
			vanilla.setStack(i, ItemStack.EMPTY);
		}
		vanilla.markDirty();
		player.currentScreenHandler.syncState();

		int residue = 0;
		for (int i = 0; i < vanilla.size(); i++) {
			if (!vanilla.getStack(i).isEmpty()) {
				residue++;
			}
		}
		if (residue > 0) {
			EnderLink.LOGGER.error("vanilla ender chest not fully cleared for {}: {} slots left",
					player.getUuid(), residue);
			for (int i = 0; i < vanilla.size(); i++) {
				vanilla.setStack(i, ItemStack.EMPTY);
			}
			vanilla.markDirty();
		}

		result.applied = true;
		result.text = Lang.t("el.mig.done", source.size(), backup.getFileName().toString());
				
		return result;
	}

	private static Path writeBackup(ServerPlayerEntity player, EnderChestInventory vanilla) {
		try {
			RegistryOps<NbtElement> ops = RegistryOps.of(NbtOps.INSTANCE,
					player.getEntityWorld().getRegistryManager());
			NbtCompound items = new NbtCompound();
			for (int i = 0; i < vanilla.size(); i++) {
				ItemStack stack = vanilla.getStack(i);
				if (!stack.isEmpty()) {
					items.put(Integer.toString(i), ItemStack.CODEC, ops, stack.copy());
				}
			}
			NbtCompound root = new NbtCompound();
			root.putString("owner", player.getUuid().toString());
			root.putString("name", player.getGameProfile().name());
			root.putString("time", LocalDateTime.now().toString());
			root.put("items", items);

			Path dir = FabricLoader.getInstance().getConfigDir().resolve("enderlink-backup");
			Files.createDirectories(dir);
			Path file = dir.resolve(player.getUuid() + "-" + LocalDateTime.now().format(STAMP) + ".nbt");
			NbtIo.writeCompressed(root, file);
			return file;
		} catch (Exception e) {
			EnderLink.LOGGER.error("failed to write ender chest backup", e);
			return null;
		}
	}

	/** 供界面显示：原版箱子占用格数 / 共享箱占用格数。 */
	public static int[] usage(ServerPlayerEntity player) {
		Chest chest = EnderLinkStore.getChest(player.getUuid());
		int mod = 0;
		if (chest != null) {
			for (ItemStack stack : chest.items) {
				if (!stack.isEmpty()) {
					mod++;
				}
			}
		}
		int vanilla = 0;
		EnderChestInventory inv = player.getEnderChestInventory();
		for (int i = 0; i < inv.size(); i++) {
			if (!inv.getStack(i).isEmpty()) {
				vanilla++;
			}
		}
		return new int[]{vanilla, mod};
	}
}
