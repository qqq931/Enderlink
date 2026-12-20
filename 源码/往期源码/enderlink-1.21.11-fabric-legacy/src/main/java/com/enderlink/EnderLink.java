package com.enderlink;

import com.enderlink.data.EnderLinkStore;
import com.enderlink.data.EnderLinkStore.Chest;
import com.enderlink.net.EnderLinkNet;
import com.enderlink.screen.ModScreenHandlers;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Blocks;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EnderLink implements ModInitializer {
	public static final String MOD_ID = "enderlink";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static net.minecraft.server.MinecraftServer SERVER;

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		EnderLinkConfig.load();
		ModScreenHandlers.init();
		EnderLinkNet.registerCommon();

		ServerLifecycleEvents.SERVER_STARTING.register(EnderLinkStore::load);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> SERVER = server);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			EnderLinkStore.save();
			SERVER = null;
		});
		ServerTickEvents.END_SERVER_TICK.register(EnderLinkStore::tick);

		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			if (world.isClient()) {
				return ActionResult.PASS;
			}
			if (!world.getBlockState(hitResult.getBlockPos()).isOf(Blocks.ENDER_CHEST)) {
				return ActionResult.PASS;
			}
			if (!(player instanceof ServerPlayerEntity serverPlayer)) {
				return ActionResult.PASS;
			}
			EnderLinkNet.openOwn(serverPlayer);
			return ActionResult.SUCCESS;
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				dispatcher.register(CommandManager.literal("enderlink")
						.executes(ctx -> help(ctx))
						.then(CommandManager.literal("help").executes(ctx -> help(ctx)))
						.then(CommandManager.literal("open")
								.then(CommandManager.argument("owner", StringArgumentType.word())
										.executes(EnderLink::open)))
						.then(CommandManager.literal("accept")
								.then(CommandManager.argument("owner", StringArgumentType.word())
										.executes(ctx -> respond(ctx, true))))
						.then(CommandManager.literal("reject")
								.then(CommandManager.argument("owner", StringArgumentType.word())
										.executes(ctx -> respond(ctx, false))))
						.then(CommandManager.literal("leave")
								.then(CommandManager.argument("owner", StringArgumentType.word())
										.executes(EnderLink::leave)))
						.then(CommandManager.literal("list").executes(EnderLink::list))
						.then(CommandManager.literal("invite")
								.then(CommandManager.argument("player", StringArgumentType.word())
										.executes(EnderLink::invite)))
						.then(CommandManager.literal("revoke")
								.then(CommandManager.argument("player", StringArgumentType.word())
										.executes(EnderLink::revoke)))
						.then(CommandManager.literal("ban")
								.then(CommandManager.argument("player", StringArgumentType.word())
										.executes(EnderLink::bans)
										.then(CommandManager.argument("item", StringArgumentType.word())
												.executes(ctx -> ban(ctx, false)))))
						.then(CommandManager.literal("unban")
								.then(CommandManager.argument("player", StringArgumentType.word())
										.then(CommandManager.argument("item", StringArgumentType.word())
												.executes(ctx -> ban(ctx, true)))))
						.then(CommandManager.literal("manage").executes(EnderLink::manage))
						.then(CommandManager.literal("config").executes(EnderLink::config))
						.then(CommandManager.literal("import")
								.executes(EnderLink::importPreview)
								.then(CommandManager.literal("confirm").executes(EnderLink::importApply)))
						.then(CommandManager.literal("trust")
								.then(CommandManager.argument("player", StringArgumentType.word())
										.executes(EnderLink::trust)))
						.then(CommandManager.literal("id").executes(EnderLink::myId))
						.then(CommandManager.literal("reload").executes(EnderLink::reload))));

		LOGGER.info("EnderLink ready");
	}

	private static ServerPlayerEntity player(CommandContext<ServerCommandSource> ctx) {
		ServerPlayerEntity player = ctx.getSource().getPlayer();
		if (player == null) {
			ctx.getSource().sendError(Lang.t("el.err.playerOnly"));
		}
		return player;
	}

	private static int help(CommandContext<ServerCommandSource> ctx) {
		ServerPlayerEntity p = player(ctx);
		if (p == null) {
			return 0;
		}
		line(p, Lang.t("el.help.open"));
		line(p, Lang.t("el.help.accept"));
		line(p, Lang.t("el.help.leave"));
		line(p, Lang.t("el.help.list"));
		line(p, Lang.t("el.help.invite"));
		line(p, Lang.t("el.help.revoke"));
		line(p, Lang.t("el.help.ban"));
		line(p, Lang.t("el.help.unban"));
		line(p, Lang.t("el.help.manage"));
		line(p, Lang.t("el.help.config"));
		line(p, Lang.t("el.help.import"));
		line(p, Lang.t("el.help.importConfirm"));
		line(p, Lang.t("el.help.trust"));
		line(p, Lang.t("el.help.id"));
		line(p, Lang.t("el.help.reload"));
		return 1;
	}

	private static int trust(CommandContext<ServerCommandSource> ctx) {
		ServerPlayerEntity p = player(ctx);
		if (p == null) {
			return 0;
		}
		com.enderlink.net.EnderLinkNet.trustByName(p, StringArgumentType.getString(ctx, "player"));
		return 1;
	}

	private static int myId(CommandContext<ServerCommandSource> ctx) {
		ServerPlayerEntity p = player(ctx);
		if (p == null) {
			return 0;
		}
		boolean premium = com.enderlink.data.EnderLinkIdentity.premium();
		line(p, Lang.t("el.msg.identifyMode", Lang.t(premium ? "el.msg.identifyPremium" : "el.msg.identifyOffline")));
		line(p, Lang.t("el.msg.deviceId", com.enderlink.net.EnderLinkNet.myDeviceId(p)));
		line(p, Lang.t("el.msg.yourUuid", p.getUuid()));
		return 1;
	}

	private static void line(ServerPlayerEntity p, Text text) {
		p.sendMessage(text, false);
	}

	private static int open(CommandContext<ServerCommandSource> ctx) {
		ServerPlayerEntity p = player(ctx);
		if (p == null) {
			return 0;
		}
		String owner = StringArgumentType.getString(ctx, "owner");
		if (!EnderLinkNet.openSharedByName(p, owner)) {
			ctx.getSource().sendError(Lang.t("el.err.noPerm", owner));
			return 0;
		}
		return 1;
	}

	private static int config(CommandContext<ServerCommandSource> ctx) {
		ServerPlayerEntity p = player(ctx);
		if (p == null) {
			return 0;
		}
		com.enderlink.net.EnderLinkNet.sendConfig(p);
		com.enderlink.net.EnderLinkNet.requestUi(p, "config");
		return 1;
	}

	private static int importPreview(CommandContext<ServerCommandSource> ctx) {
		ServerPlayerEntity p = player(ctx);
		if (p == null) {
			return 0;
		}
		com.enderlink.net.EnderLinkNet.importPreview(p);
		return 1;
	}

	private static int importApply(CommandContext<ServerCommandSource> ctx) {
		ServerPlayerEntity p = player(ctx);
		if (p == null) {
			return 0;
		}
		com.enderlink.net.EnderLinkNet.importApply(p);
		return 1;
	}

	private static int reload(CommandContext<ServerCommandSource> ctx) {
		EnderLinkConfig.load();
		com.enderlink.net.EnderLinkNet.broadcastConfig();
		ctx.getSource().sendFeedback(() -> Lang.t("el.msg.reloaded"), false);
		return 1;
	}

	private static int manage(CommandContext<ServerCommandSource> ctx) {
		ServerPlayerEntity p = player(ctx);
		if (p == null) {
			return 0;
		}
		EnderLinkNet.openOwn(p);
		return 1;
	}

	private static int invite(CommandContext<ServerCommandSource> ctx) {
		ServerPlayerEntity p = player(ctx);
		if (p == null) {
			return 0;
		}
		EnderLinkNet.invitePlayer(p, StringArgumentType.getString(ctx, "player"));
		return 1;
	}

	private static int revoke(CommandContext<ServerCommandSource> ctx) {
		ServerPlayerEntity p = player(ctx);
		if (p == null) {
			return 0;
		}
		EnderLinkNet.revokeByName(p, StringArgumentType.getString(ctx, "player"));
		return 1;
	}

	private static int bans(CommandContext<ServerCommandSource> ctx) {
		ServerPlayerEntity p = player(ctx);
		if (p == null) {
			return 0;
		}
		EnderLinkNet.listBans(p, StringArgumentType.getString(ctx, "player"));
		return 1;
	}

	private static int ban(CommandContext<ServerCommandSource> ctx, boolean remove) {
		ServerPlayerEntity p = player(ctx);
		if (p == null) {
			return 0;
		}
		String target = StringArgumentType.getString(ctx, "player");
		String item = StringArgumentType.getString(ctx, "item");
		if (!remove && !item.contains(":")) {
			ctx.getSource().sendError(Lang.t("el.err.itemId"));
			return 0;
		}
		if (!EnderLinkNet.toggleBanByName(p, target, item)) {
			ctx.getSource().sendError(Lang.t("el.msg.notSharedToName", target));
			return 0;
		}
		return 1;
	}

	private static int respond(CommandContext<ServerCommandSource> ctx, boolean accept) {
		ServerPlayerEntity player = ctx.getSource().getPlayer();
		if (player == null) {
			ctx.getSource().sendError(Lang.t("el.err.playerOnly"));
			return 0;
		}
		String owner = StringArgumentType.getString(ctx, "owner");
		Chest chest = EnderLinkNet.pendingInviteByName(player, owner);
		if (chest == null) {
			ctx.getSource().sendError(Lang.t("el.err.noInvite", owner));
			return 0;
		}
		EnderLinkNet.respondTo(player, chest.owner, accept);
		return 1;
	}

	private static int leave(CommandContext<ServerCommandSource> ctx) {
		ServerPlayerEntity player = ctx.getSource().getPlayer();
		if (player == null) {
			ctx.getSource().sendError(Lang.t("el.err.playerOnly"));
			return 0;
		}
		String owner = StringArgumentType.getString(ctx, "owner");
		Chest chest = EnderLinkNet.acceptedChestByName(player, owner);
		if (chest == null) {
			ctx.getSource().sendError(Lang.t("el.err.noPerm", owner));
			return 0;
		}
		EnderLinkNet.leaveShared(player, chest.owner);
		return 1;
	}

	private static int list(CommandContext<ServerCommandSource> ctx) {
		ServerPlayerEntity player = ctx.getSource().getPlayer();
		if (player == null) {
			ctx.getSource().sendError(Lang.t("el.err.playerOnly"));
			return 0;
		}
		StringBuilder accepted = new StringBuilder();
		for (Chest chest : EnderLinkStore.sharedWith(player.getUuid())) {
			accepted.append(chest.ownerName).append(' ');
		}
		StringBuilder pending = new StringBuilder();
		for (Chest chest : EnderLinkStore.pendingInvitesFor(player.getUuid())) {
			pending.append(chest.ownerName).append(' ');
		}
		Text acc = accepted.length() == 0 ? Lang.t("el.msg.none") : Text.literal(accepted.toString().trim());
		Text pend = pending.length() == 0 ? Lang.t("el.msg.none") : Text.literal(pending.toString().trim());
		player.sendMessage(Lang.t("el.msg.list", acc, pend), false);
		return 1;
	}
}
