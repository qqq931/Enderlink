package com.enderlink.data;

import com.enderlink.EnderLink;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class EnderLinkStore {
	public static final int SLOT_COUNT = 27;

	private static final Map<UUID, Chest> CHESTS = new HashMap<>();
	private static MinecraftServer server;
	private static boolean dirty;
	private static int tickCounter;

	private EnderLinkStore() {
	}

	public static class Chest {
		public final UUID owner;
		public String ownerName;
		public final ItemStack[] items = new ItemStack[SLOT_COUNT];
		public final Map<UUID, Share> shares = new LinkedHashMap<>();

		Chest(UUID owner, String ownerName) {
			this.owner = owner;
			this.ownerName = ownerName == null ? "?" : ownerName;
			Arrays.fill(this.items, ItemStack.EMPTY);
		}
	}

	public static class Share {
		public final UUID target;
		public String name;
		public boolean accepted;
		/** 接受时记录的设备凭证（离线服用来防止同名顶号）；正版服不使用。 */
		public String token = "";
		/** 本次登录时设备凭证对不上，疑似被顶号。运行时状态，不写盘。 */
		public boolean suspect;
		/** 对方申请换机时提供的新凭证，等主人批准。 */
		public String pendingToken = "";
		public long pendingAt;
		public final Set<String> banned = new LinkedHashSet<>();

		public Share(UUID target, String name) {
			this.target = target;
			this.name = name == null ? "?" : name;
		}
	}

	public static void load(MinecraftServer srv) {
		server = srv;
		CHESTS.clear();
		dirty = false;
		Path path = file();
		if (!Files.exists(path)) {
			return;
		}
		try {
			NbtCompound root = NbtIo.readCompressed(path, NbtSizeTracker.ofUnlimitedBytes());
			RegistryOps<NbtElement> ops = RegistryOps.of(NbtOps.INSTANCE, srv.getRegistryManager());
			NbtCompound chestsNbt = root.getCompoundOrEmpty("chests");
			for (String key : chestsNbt.getKeys()) {
				UUID owner;
				try {
					owner = UUID.fromString(key);
				} catch (IllegalArgumentException ex) {
					continue;
				}
				NbtCompound cn = chestsNbt.getCompoundOrEmpty(key);
				Chest chest = new Chest(owner, cn.getString("name", "?"));
				NbtCompound items = cn.getCompoundOrEmpty("items");
				for (int i = 0; i < SLOT_COUNT; i++) {
					final int slot = i;
					items.get(Integer.toString(i), ItemStack.CODEC, ops).ifPresent(st -> chest.items[slot] = st);
				}
				NbtCompound sharesNbt = cn.getCompoundOrEmpty("shares");
				for (String shareKey : sharesNbt.getKeys()) {
					UUID target;
					try {
						target = UUID.fromString(shareKey);
					} catch (IllegalArgumentException ex) {
						continue;
					}
					NbtCompound sn = sharesNbt.getCompoundOrEmpty(shareKey);
					Share share = new Share(target, sn.getString("name", "?"));
					share.accepted = sn.getBoolean("accepted", false);
					share.token = sn.getString("token", "");
					share.pendingToken = sn.getString("pendingToken", "");
					share.pendingAt = sn.getLong("pendingAt", 0L);
					for (NbtElement e : sn.getListOrEmpty("banned")) {
						e.asString().ifPresent(id -> share.banned.add(id));
					}
					chest.shares.put(target, share);
				}
				CHESTS.put(owner, chest);
			}
			EnderLink.LOGGER.info("loaded {} ender chests", CHESTS.size());
		} catch (Exception e) {
			EnderLink.LOGGER.error("failed to load enderlink data", e);
		}
	}

	public static boolean save() {
		if (server == null) {
			return false;
		}
		try {
			RegistryOps<NbtElement> ops = RegistryOps.of(NbtOps.INSTANCE, server.getRegistryManager());
			NbtCompound chestsNbt = new NbtCompound();
			for (Chest chest : CHESTS.values()) {
				NbtCompound cn = new NbtCompound();
				cn.putString("name", chest.ownerName);
				NbtCompound items = new NbtCompound();
				for (int i = 0; i < SLOT_COUNT; i++) {
					if (!chest.items[i].isEmpty()) {
						items.put(Integer.toString(i), ItemStack.CODEC, ops, chest.items[i].copy());
					}
				}
				cn.put("items", items);
				NbtCompound sharesNbt = new NbtCompound();
				for (Share share : chest.shares.values()) {
					NbtCompound sn = new NbtCompound();
					sn.putString("name", share.name);
					sn.putBoolean("accepted", share.accepted);
					sn.putString("token", share.token == null ? "" : share.token);
					if (share.pendingToken != null && !share.pendingToken.isEmpty()) {
						sn.putString("pendingToken", share.pendingToken);
						sn.putLong("pendingAt", share.pendingAt);
					}
					NbtList banned = new NbtList();
					for (String id : share.banned) {
						banned.add(NbtString.of(id));
					}
					sn.put("banned", banned);
					sharesNbt.put(share.target.toString(), sn);
				}
				cn.put("shares", sharesNbt);
				chestsNbt.put(chest.owner.toString(), cn);
			}
			NbtCompound root = new NbtCompound();
			root.put("chests", chestsNbt);
			Path path = file();
			Files.createDirectories(path.getParent());
			NbtIo.writeCompressed(root, path);
			dirty = false;
			return true;
		} catch (Exception e) {
			EnderLink.LOGGER.error("failed to save enderlink data", e);
			return false;
		}
	}

	public static void tick(MinecraftServer srv) {
		server = srv;
		tickCounter++;
		if (dirty && tickCounter % 200 == 0) {
			save();
		}
	}

	public static void markDirty() {
		dirty = true;
	}

	private static Path file() {
		return server.getSavePath(WorldSavePath.ROOT).resolve("data/enderlink.dat");
	}

	public static Chest chest(UUID owner, String name) {
		return CHESTS.computeIfAbsent(owner, id -> new Chest(id, name));
	}

	public static Chest getChest(UUID owner) {
		return CHESTS.get(owner);
	}

	public static List<Chest> allChests() {
		return new ArrayList<>(CHESTS.values());
	}

	public static Share share(Chest chest, UUID target) {
		return chest.shares.get(target);
	}

	public static List<Chest> sharedWith(UUID player) {
		List<Chest> list = new ArrayList<>();
		for (Chest chest : CHESTS.values()) {
			Share share = chest.shares.get(player);
			if (share != null && share.accepted) {
				list.add(chest);
			}
		}
		return list;
	}

	public static List<Chest> pendingInvitesFor(UUID player) {
		List<Chest> list = new ArrayList<>();
		for (Chest chest : CHESTS.values()) {
			Share share = chest.shares.get(player);
			if (share != null && !share.accepted) {
				list.add(chest);
			}
		}
		return list;
	}

	public static Chest byOwnerName(String name) {
		if (name == null || name.isEmpty()) {
			return null;
		}
		for (Chest chest : CHESTS.values()) {
			if (name.equalsIgnoreCase(chest.ownerName)) {
				return chest;
			}
		}
		return null;
	}

	public static Chest sharedChestByName(UUID viewer, String name) {
		if (name == null || name.isEmpty()) {
			return null;
		}
		for (Chest chest : CHESTS.values()) {
			Share share = chest.shares.get(viewer);
			if (share != null && share.accepted && name.equalsIgnoreCase(chest.ownerName)) {
				return chest;
			}
		}
		return null;
	}
}