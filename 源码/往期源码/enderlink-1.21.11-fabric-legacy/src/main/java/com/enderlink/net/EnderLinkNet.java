package com.enderlink.net;

import com.enderlink.EnderLink;
import com.enderlink.EnderLinkConfig;
import com.enderlink.Lang;
import com.enderlink.data.EnderLinkIdentity;
import com.enderlink.data.EnderLinkStore;
import com.enderlink.data.EnderLinkStore.Chest;
import com.enderlink.data.EnderLinkStore.Share;
import com.enderlink.screen.EnderLinkScreenHandler;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;
import java.util.UUID;

public final class EnderLinkNet {
	private EnderLinkNet() {
	}

	public static void registerCommon() {
		PayloadTypeRegistry.playC2S().register(ActionPayload.ID, ActionPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(HelloPayload.ID, HelloPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(SyncPayload.ID, SyncPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(InvitePayload.ID, InvitePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ConfigPayload.ID, ConfigPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(BlockedPayload.ID, BlockedPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(UiPayload.ID, UiPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(ActionPayload.ID, (payload, context) -> {
			ServerPlayerEntity player = context.player();
			player.getEntityWorld().getServer().execute(() -> handle(player, payload));
		});

		ServerPlayNetworking.registerGlobalReceiver(HelloPayload.ID, (payload, context) -> {
			ServerPlayerEntity player = context.player();
			player.getEntityWorld().getServer().execute(() -> EnderLinkIdentity.hello(player, payload.token()));
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
				EnderLinkIdentity.logout(handler.player.getUuid()));

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> {
			ServerPlayerEntity player = handler.player;
			sendConfig(player);
			sendSync(player);
			for (Chest chest : EnderLinkStore.pendingInvitesFor(player.getUuid())) {
				ServerPlayNetworking.send(player, new InvitePayload(chest.owner.toString(), chest.ownerName));
				sendInviteNotice(player, chest);
			}
			notifyPendingRebind(player);
		}));
	}

	/** 上线时提醒：有几条"换机申请"等着批。 */
	private static void notifyPendingRebind(ServerPlayerEntity player) {
		Chest mine = EnderLinkStore.getChest(player.getUuid());
		if (mine == null) {
			return;
		}
		for (Share share : mine.shares.values()) {
			if (!EnderLinkIdentity.hasPending(share)) {
				continue;
			}
			player.sendMessage(Lang.t("el.msg.rebindRequest", share.name,
					EnderLinkIdentity.shortId(share.pendingToken)), false);
			MutableText line = Text.literal("  ");
			line.append(clickable(Lang.t("el.btn.approve"), Formatting.GREEN, "/enderlink trust " + share.name,
					Lang.t("el.hover.approve")));
			line.append(Text.literal("    "));
			line.append(clickable(Lang.t("el.btn.deny"), Formatting.RED, "/enderlink revoke " + share.name,
					Lang.t("el.hover.deny")));
			player.sendMessage(line, false);
		}
	}

	public static void sendConfig(ServerPlayerEntity player) {
		ServerPlayNetworking.send(player, new ConfigPayload(EnderLinkConfig.toJson()));
	}

	public static void requestUi(ServerPlayerEntity player, String screen) {
		ServerPlayNetworking.send(player, new UiPayload(screen));
	}

	/** 看看原版末影箱能不能整体搬进来（不动数据）。 */
	public static void importPreview(ServerPlayerEntity player) {
		com.enderlink.data.EnderLinkMigrator.Result result =
				com.enderlink.data.EnderLinkMigrator.migrate(player, false);
		player.sendMessage(Lang.t("el.msg.importResult", result.text), false);
		int[] usage = com.enderlink.data.EnderLinkMigrator.usage(player);
		player.sendMessage(Lang.t("el.msg.importUsage", usage[0], usage[1]), false);
		if (!result.ok) {
			return;
		}
		MutableText line = Text.literal("  ");
		line.append(clickable(Lang.t("el.btn.importOk"), Formatting.GREEN, "/enderlink import confirm",
				Lang.t("el.hover.importOk")));
		line.append(Text.literal("    "));
		line.append(clickable(Lang.t("el.btn.cancel"), Formatting.GRAY, "/enderlink help",
				Lang.t("el.hover.cancel")));
		player.sendMessage(line, false);
	}

	/** 真正执行搬运。 */
	public static void importApply(ServerPlayerEntity player) {
		com.enderlink.data.EnderLinkMigrator.Result result =
				com.enderlink.data.EnderLinkMigrator.migrate(player, true);
		if (result.applied) {
			player.sendMessage(Lang.t("el.msg.importDone", result.text), false);
			sendSync(player);
		} else {
			player.sendMessage(Lang.t("el.msg.importFail", result.text), false);
		}
	}

	public static void broadcastConfig() {
		if (EnderLink.SERVER == null) {
			return;
		}
		for (ServerPlayerEntity player : EnderLink.SERVER.getPlayerManager().getPlayerList()) {
			sendConfig(player);
		}
	}

	public static void notifyBlocked(ServerPlayerEntity player, ItemStack stack) {
		if (!EnderLinkConfig.showBlockedBanner) {
			return;
		}
		String name = stack.isEmpty() ? "" : stack.getName().getString();
		ServerPlayNetworking.send(player, new BlockedPayload(name));
	}

	/** 聊天栏里可直接点击的接受/拒绝入口，另附指令兜底。 */
	public static void sendInviteNotice(ServerPlayerEntity target, Chest chest) {
		target.sendMessage(Lang.t("el.msg.inviteNotice", chest.ownerName), false);
		MutableText line = Text.literal("  ");
		line.append(clickable(Lang.t("el.btn.accept"), Formatting.GREEN, "/enderlink accept " + chest.ownerName,
				Lang.t("el.hover.accept")));
		line.append(Text.literal("    "));
		line.append(clickable(Lang.t("el.btn.reject"), Formatting.RED, "/enderlink reject " + chest.ownerName,
				Lang.t("el.hover.reject")));
		line.append(Lang.t("el.msg.inviteCmdHint", chest.ownerName));
		target.sendMessage(line, false);
	}

	private static Text clickable(Text label, Formatting color, String command, Text hover) {
		return label.copy().styled(style -> style
				.withColor(color)
				.withClickEvent(new ClickEvent.RunCommand(command))
				.withHoverEvent(new HoverEvent.ShowText(hover)));
	}

	public static Chest pendingInviteByName(ServerPlayerEntity player, String name) {
		for (Chest chest : EnderLinkStore.pendingInvitesFor(player.getUuid())) {
			if (name.equalsIgnoreCase(chest.ownerName) || name.equalsIgnoreCase(chest.owner.toString())) {
				return chest;
			}
		}
		return null;
	}

	public static Chest acceptedChestByName(ServerPlayerEntity player, String name) {
		return EnderLinkStore.sharedChestByName(player.getUuid(), name);
	}

	public static void openOwn(ServerPlayerEntity player) {
		Chest chest = EnderLinkStore.chest(player.getUuid(), player.getGameProfile().name());
		chest.ownerName = player.getGameProfile().name();
		EnderLinkStore.markDirty();
		open(player, chest.owner, chest.ownerName, true);
	}

	public static void openShared(ServerPlayerEntity player, UUID owner) {
		Chest chest = EnderLinkStore.getChest(owner);
		if (chest == null) {
			player.sendMessage(Lang.t("el.msg.noChest"), false);
			return;
		}
		Share share = chest.shares.get(player.getUuid());
		if (share == null || !share.accepted) {
			player.sendMessage(Lang.t("el.msg.noAccess"), false);
			return;
		}
		Text deny = EnderLinkIdentity.checkOpen(share, player);
		if (deny != null) {
			EnderLinkIdentity.requestRebind(share, player);
			player.sendMessage(Lang.t("el.msg.openDenied", deny), false);
			ServerPlayerEntity chestOwner = player.getEntityWorld().getServer().getPlayerManager().getPlayer(chest.owner);
			if (chestOwner != null) {
				chestOwner.sendMessage(Lang.t("el.msg.openDeniedOwner", player.getGameProfile().name(),
						EnderLinkIdentity.shortId(share.pendingToken), player.getGameProfile().name()), false);
			}
			sendSync(player);
			return;
		}
		open(player, chest.owner, chest.ownerName, false);
	}

	private static void open(ServerPlayerEntity player, UUID owner, String ownerName, boolean own) {
		player.closeHandledScreen();
		player.openHandledScreen(new ExtendedScreenHandlerFactory<OpenData>() {
			@Override
			public OpenData getScreenOpeningData(ServerPlayerEntity p) {
				return new OpenData(owner, ownerName, own);
			}

			@Override
			public Text getDisplayName() {
				return own ? Lang.t("el.gui.ownChest") : Lang.t("el.gui.chestOf", ownerName);
			}

			@Override
			public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity p) {
				return new EnderLinkScreenHandler(syncId, playerInventory, owner, ownerName, own);
			}
		});
		sendSync(player);
	}

	private static void handle(ServerPlayerEntity player, ActionPayload payload) {
		String arg = payload.arg() == null ? "" : payload.arg();
		String extra = payload.extra() == null ? "" : payload.extra();
		try {
			switch (payload.action()) {
				case "open" -> {
					if (!arg.isEmpty()) {
						openShared(player, UUID.fromString(arg));
					}
				}
				case "invite" -> invitePlayer(player, arg);
				case "revoke" -> {
					if (!arg.isEmpty()) {
						revoke(player, UUID.fromString(arg));
					}
				}
				case "leave" -> {
					if (!arg.isEmpty()) {
						leaveShared(player, UUID.fromString(arg));
					}
				}
				case "respond" -> {
					if (!arg.isEmpty()) {
						respondTo(player, UUID.fromString(arg), payload.value() == 1);
					}
				}
				case "ban" -> {
					if (!arg.isEmpty() && !extra.isEmpty()) {
						toggleBan(player, UUID.fromString(arg), extra);
					}
				}
				case "banhand" -> {
					if (!arg.isEmpty()) {
						ItemStack hand = player.getMainHandStack();
						if (!hand.isEmpty()) {
							toggleBan(player, UUID.fromString(arg), Registries.ITEM.getId(hand.getItem()).toString());
						}
					}
				}
				case "openown" -> openOwn(player);
				case "config" -> {
					if (!arg.isEmpty()) {
						boolean value = payload.value() == 1;
						if (EnderLinkConfig.set(arg, value)) {
							broadcastConfig();
						}
					}
				}
				case "configui" -> ServerPlayNetworking.send(player, new UiPayload("config"));
				case "trust" -> {
					if (!arg.isEmpty()) {
						trustShare(player, UUID.fromString(arg));
					}
				}
				case "import" -> {
					if (payload.value() == 1) {
						importApply(player);
					} else {
						importPreview(player);
					}
				}
				case "sync" -> sendSync(player);
				default -> {
				}
			}
		} catch (IllegalArgumentException e) {
			EnderLink.LOGGER.warn("bad action payload {}", payload, e);
		}
	}

	public static void invitePlayer(ServerPlayerEntity owner, String rawName) {
		String name = rawName == null ? "" : rawName.trim();
		if (name.isEmpty()) {
			return;
		}
		ServerPlayerEntity target = owner.getEntityWorld().getServer().getPlayerManager().getPlayer(name);
		if (target == null) {
			owner.sendMessage(Lang.t("el.msg.notOnline"), false);
			return;
		}
		if (target.getUuid().equals(owner.getUuid())) {
			owner.sendMessage(Lang.t("el.msg.self"), false);
			return;
		}
		Chest chest = EnderLinkStore.chest(owner.getUuid(), owner.getGameProfile().name());
		Share share = chest.shares.get(target.getUuid());
		if (share != null && share.accepted) {
			owner.sendMessage(Lang.t("el.msg.alreadyShared", target.getGameProfile().name()), false);
			return;
		}
		if (share == null) {
			share = new Share(target.getUuid(), target.getGameProfile().name());
			chest.shares.put(target.getUuid(), share);
		}
		share.name = target.getGameProfile().name();
		share.accepted = false;
		EnderLinkStore.markDirty();
		owner.sendMessage(Lang.t("el.msg.inviteSent", share.name), false);
		sendInviteNotice(target, chest);
		ServerPlayNetworking.send(target, new InvitePayload(chest.owner.toString(), chest.ownerName));
		sendSync(owner);
		sendSync(target);
	}

	private static void revoke(ServerPlayerEntity owner, UUID targetId) {
		Chest chest = EnderLinkStore.getChest(owner.getUuid());
		if (chest == null) {
			return;
		}
		Share removed = chest.shares.remove(targetId);
		if (removed == null) {
			return;
		}
		EnderLinkStore.markDirty();
		owner.sendMessage(Lang.t("el.msg.revoked", removed.name), false);
		ServerPlayerEntity target = owner.getEntityWorld().getServer().getPlayerManager().getPlayer(targetId);
		if (target != null) {
			target.sendMessage(Lang.t("el.msg.revokedTarget", chest.ownerName), false);
			if (target.currentScreenHandler instanceof EnderLinkScreenHandler handler
					&& handler.owner.equals(chest.owner) && !handler.own) {
				target.closeHandledScreen();
			}
			sendSync(target);
		}
		sendSync(owner);
	}

	/**
	 * 主人确认"这就是本人"后，把这份共享绑定的设备凭证换成对方当前这台设备。
	 * 只在对方在线且客户端报到过凭证时有效。
	 */
	public static void trustShare(ServerPlayerEntity owner, UUID targetId) {
		Chest chest = EnderLinkStore.getChest(owner.getUuid());
		if (chest == null) {
			return;
		}
		Share share = chest.shares.get(targetId);
		if (share == null) {
			owner.sendMessage(Lang.t("el.msg.notSharedTo"), false);
			return;
		}
		ServerPlayerEntity target = owner.getEntityWorld().getServer().getPlayerManager().getPlayer(targetId);
		if (target == null && !EnderLinkIdentity.hasPending(share)) {
			owner.sendMessage(Lang.t("el.msg.offlineNoPending", share.name), false);
			return;
		}
		if (EnderLinkIdentity.premium()) {
			owner.sendMessage(Lang.t("el.msg.premiumNoBind"), false);
			return;
		}
		if (!EnderLinkIdentity.trust(share, target)) {
			owner.sendMessage(Lang.t("el.msg.noCredential"), false);
			return;
		}
		owner.sendMessage(Lang.t("el.msg.bound", share.name, EnderLinkIdentity.shortId(share.token)), false);
		if (target != null) {
			target.sendMessage(Lang.t("el.msg.approved", chest.ownerName), false);
			sendSync(target);
		}
		sendSync(owner);
	}

	public static void leaveShared(ServerPlayerEntity viewer, UUID ownerId) {
		Chest chest = EnderLinkStore.getChest(ownerId);
		if (chest == null) {
			return;
		}
		Share share = chest.shares.remove(viewer.getUuid());
		if (share == null) {
			return;
		}
		EnderLinkStore.markDirty();
		viewer.sendMessage(Lang.t("el.msg.left", chest.ownerName), false);
		ServerPlayerEntity owner = viewer.getEntityWorld().getServer().getPlayerManager().getPlayer(ownerId);
		if (owner != null) {
			owner.sendMessage(Lang.t("el.msg.leftTarget", viewer.getGameProfile().name()), false);
			sendSync(owner);
		}
		if (viewer.currentScreenHandler instanceof EnderLinkScreenHandler handler
				&& handler.owner.equals(ownerId) && !handler.own) {
			viewer.closeHandledScreen();
		}
		sendSync(viewer);
	}

	public static void respondTo(ServerPlayerEntity viewer, UUID ownerId, boolean accept) {
		Chest chest = EnderLinkStore.getChest(ownerId);
		if (chest == null) {
			return;
		}
		Share share = chest.shares.get(viewer.getUuid());
		if (share == null) {
			return;
		}
		if (accept) {
			if (!EnderLinkIdentity.bind(share, viewer)) {
				viewer.sendMessage(Lang.t("el.msg.acceptDenied", viewer.getGameProfile().name()), false);
				ServerPlayerEntity owner = viewer.getEntityWorld().getServer().getPlayerManager().getPlayer(ownerId);
				if (owner != null) {
					owner.sendMessage(Lang.t("el.msg.acceptDeniedOwner", viewer.getGameProfile().name()), false);
				}
				return;
			}
			share.accepted = true;
			viewer.sendMessage(Lang.t("el.msg.accepted", chest.ownerName), false);
			ServerPlayerEntity owner = viewer.getEntityWorld().getServer().getPlayerManager().getPlayer(ownerId);
			if (owner != null) {
				owner.sendMessage(Lang.t("el.msg.acceptedTarget", viewer.getGameProfile().name()), false);
				sendSync(owner);
			}
		} else {
			chest.shares.remove(viewer.getUuid());
			viewer.sendMessage(Lang.t("el.msg.rejected", chest.ownerName), false);
			ServerPlayerEntity owner = viewer.getEntityWorld().getServer().getPlayerManager().getPlayer(ownerId);
			if (owner != null) {
				owner.sendMessage(Lang.t("el.msg.rejectedTarget", viewer.getGameProfile().name()), false);
				sendSync(owner);
			}
		}
		EnderLinkStore.markDirty();
		sendSync(viewer);
	}

	private static void toggleBan(ServerPlayerEntity owner, UUID targetId, String itemId) {
		Chest chest = EnderLinkStore.getChest(owner.getUuid());
		if (chest == null) {
			return;
		}
		Share share = chest.shares.get(targetId);
		if (share == null) {
			return;
		}
		if (!share.banned.remove(itemId)) {
			share.banned.add(itemId);
		}
		EnderLinkStore.markDirty();
		ServerPlayerEntity target = owner.getEntityWorld().getServer().getPlayerManager().getPlayer(targetId);
		if (target != null) {
			sendSync(target);
		}
		sendSync(owner);
	}

	public static void sendSync(ServerPlayerEntity player) {
		ServerPlayNetworking.send(player, new SyncPayload(buildSync(player)));
	}

	private static String buildSync(ServerPlayerEntity player) {
		UUID viewOwner = player.getUuid();
		String viewName = player.getGameProfile().name();
		boolean own = true;
		if (player.currentScreenHandler instanceof EnderLinkScreenHandler handler) {
			viewOwner = handler.owner;
			viewName = handler.ownerName;
			own = handler.own;
		}
		JsonObject root = new JsonObject();
		root.addProperty("viewOwner", viewOwner.toString());
		root.addProperty("viewName", viewName);
		root.addProperty("own", own);

		JsonArray received = new JsonArray();
		for (Chest chest : EnderLinkStore.sharedWith(player.getUuid())) {
			JsonObject o = new JsonObject();
			o.addProperty("id", chest.owner.toString());
			o.addProperty("name", chest.ownerName);
			received.add(o);
		}
		root.add("received", received);

		JsonArray pending = new JsonArray();
		for (Chest chest : EnderLinkStore.pendingInvitesFor(player.getUuid())) {
			JsonObject o = new JsonObject();
			o.addProperty("id", chest.owner.toString());
			o.addProperty("name", chest.ownerName);
			pending.add(o);
		}
		root.add("pending", pending);

		JsonArray mine = new JsonArray();
		Chest myChest = EnderLinkStore.getChest(player.getUuid());
		if (myChest != null) {
			for (Share share : myChest.shares.values()) {
				JsonObject o = new JsonObject();
				o.addProperty("id", share.target.toString());
				o.addProperty("name", share.name);
				o.addProperty("accepted", share.accepted);
				o.addProperty("device", EnderLinkIdentity.state(share));
				o.addProperty("deviceId", EnderLinkIdentity.shortId(share.token));
				o.addProperty("pending", EnderLinkIdentity.hasPending(share));
				o.addProperty("pendingId", EnderLinkIdentity.shortId(share.pendingToken));
				JsonArray banned = new JsonArray();
				for (String id : share.banned) {
					banned.add(id);
				}
				o.add("banned", banned);
				mine.add(o);
			}
		}
		JsonArray online = new JsonArray();
		for (ServerPlayerEntity onlinePlayer : player.getEntityWorld().getServer().getPlayerManager().getPlayerList()) {
			JsonObject o = new JsonObject();
			o.addProperty("id", onlinePlayer.getUuid().toString());
			o.addProperty("name", onlinePlayer.getGameProfile().name());
			online.add(o);
		}
		root.add("online", online);

		root.add("mine", mine);

		JsonArray chestItems = new JsonArray();
		if (myChest != null) {
			for (ItemStack stack : myChest.items) {
				chestItems.add(stack == null || stack.isEmpty() ? ""
						: Registries.ITEM.getId(stack.getItem()).toString());
			}
		}
		root.add("chestItems", chestItems);
		return root.toString();
	}

	public static void notifyTake(ServerPlayerEntity viewer, Chest chest, ItemStack stack) {
		if (chest.owner.equals(viewer.getUuid()) || stack.isEmpty()) {
			return;
		}
		MutableText text = Lang.t("el.msg.take", viewer.getGameProfile().name(), chest.ownerName,
				stack.getName().getString(), stack.getCount());
		if (EnderLinkConfig.notifyOwnerOnTake) {
			ServerPlayerEntity owner = viewer.getEntityWorld().getServer().getPlayerManager().getPlayer(chest.owner);
			if (owner != null) {
				owner.sendMessage(text, false);
			}
		}
		if (EnderLinkConfig.notifyViewerOnTake) {
			viewer.sendMessage(text, false);
		}
	}

	public static void notifyPut(ServerPlayerEntity viewer, Chest chest, ItemStack stack) {
		if (chest.owner.equals(viewer.getUuid()) || stack.isEmpty()) {
			return;
		}
		MutableText text = Lang.t("el.msg.put", viewer.getGameProfile().name(), chest.ownerName,
				stack.getName().getString(), stack.getCount());
		if (EnderLinkConfig.notifyOwnerOnPut) {
			ServerPlayerEntity owner = viewer.getEntityWorld().getServer().getPlayerManager().getPlayer(chest.owner);
			if (owner != null) {
				owner.sendMessage(text, false);
			}
		}
		if (EnderLinkConfig.notifyViewerOnPut) {
			viewer.sendMessage(text, false);
		}
	}

	public static List<Chest> received(ServerPlayerEntity player) {
		return EnderLinkStore.sharedWith(player.getUuid());
	}

	/** 某个人的设备凭证短编号（给自己的 /id 用）。 */
	public static String myDeviceId(ServerPlayerEntity player) {
		return EnderLinkIdentity.shortId(EnderLinkIdentity.sessionToken(player.getUuid()));
	}

	public static void trustByName(ServerPlayerEntity owner, String name) {
		UUID id = shareIdByName(owner, name);
		if (id == null) {
			owner.sendMessage(Lang.t("el.msg.notSharedToName", name), false);
			return;
		}
		trustShare(owner, id);
	}

	// ==== 供指令使用的按名字查找封装 ====

	public static UUID shareIdByName(ServerPlayerEntity owner, String name) {
		Chest chest = EnderLinkStore.getChest(owner.getUuid());
		if (chest == null || name == null) {
			return null;
		}
		for (Share share : chest.shares.values()) {
			if (share.name != null && share.name.equalsIgnoreCase(name)) {
				return share.target;
			}
		}
		return null;
	}

	public static boolean openSharedByName(ServerPlayerEntity player, String name) {
		Chest chest = EnderLinkStore.sharedChestByName(player.getUuid(), name);
		if (chest == null) {
			return false;
		}
		openShared(player, chest.owner);
		return true;
	}

	public static void revokeByName(ServerPlayerEntity owner, String name) {
		UUID id = shareIdByName(owner, name);
		if (id == null) {
			owner.sendMessage(Lang.t("el.msg.notSharedToName", name), false);
			return;
		}
		revoke(owner, id);
	}

	public static boolean toggleBanByName(ServerPlayerEntity owner, String name, String itemId) {
		UUID id = shareIdByName(owner, name);
		if (id == null) {
			return false;
		}
		toggleBan(owner, id, itemId);
		return true;
	}

	public static void listBans(ServerPlayerEntity owner, String name) {
		Chest chest = EnderLinkStore.getChest(owner.getUuid());
		if (chest == null) {
			owner.sendMessage(Lang.t("el.msg.noData"), false);
			return;
		}
		for (Share share : chest.shares.values()) {
			if (share.name == null || !share.name.equalsIgnoreCase(name)) {
				continue;
			}
			Text list = share.banned.isEmpty() ? Lang.t("el.msg.none")
					: Text.literal(String.join("§7, §f", share.banned));
			owner.sendMessage(Lang.t("el.msg.banList", share.name, list), false);
			return;
		}
		owner.sendMessage(Lang.t("el.msg.notSharedToName", name), false);
	}
}
