package com.enderlink.data;

import com.enderlink.EnderLink;
import com.enderlink.Lang;
import com.enderlink.data.EnderLinkStore.Share;
import com.enderlink.net.EnderLinkNet;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 身份校验：解决"离线服按名字/名字推导出的 UUID 就能顶号"的问题。
 *
 * <p>正版（online-mode）服：Mojang 的 UUID 本身就是权威的，直接用 UUID 认人。
 * 离线服：UUID 只是名字的哈希，谁用这个名字谁就拿到同一个 UUID，所以额外用一份
 * "设备凭证"（客户端首次运行随机生成、存在本地 config，不随名字变化）。共享被接受时，
 * 第一次把凭证绑到这份共享上（首次信任），之后每次登录都拿当前凭证和记录比对：
 * 不一致就标记为可疑、拦住开箱，并通知主人，由主人决定是否重新信任。</p>
 */
public final class EnderLinkIdentity {
	private static final Map<UUID, String> SESSION = new HashMap<>();

	private EnderLinkIdentity() {
	}

	/** 客户端登录后上报自己的设备凭证。 */
	public static void hello(ServerPlayerEntity player, String raw) {
		String token = normalize(raw);
		if (token.isEmpty()) {
			EnderLink.LOGGER.warn("player {} sent an invalid device token, ignored", player.getGameProfile().name());
			return;
		}
		SESSION.put(player.getUuid(), token);
		recheck(player);
		EnderLinkNet.sendSync(player);
	}

	public static void logout(UUID id) {
		SESSION.remove(id);
	}

	/** 只收 16–64 位小写十六进制，避免客户端乱塞东西。 */
	public static String normalize(String raw) {
		if (raw == null) {
			return "";
		}
		String token = raw.trim().toLowerCase(Locale.ROOT);
		if (token.length() < 16 || token.length() > 64) {
			return "";
		}
		for (int i = 0; i < token.length(); i++) {
			char c = token.charAt(i);
			boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f');
			if (!hex) {
				return "";
			}
		}
		return token;
	}

	public static String sessionToken(UUID id) {
		return SESSION.get(id);
	}

	public static boolean premium() {
		MinecraftServer server = EnderLink.SERVER;
		return server != null && server.isOnlineMode();
	}

	public static String shortId(String token) {
		if (token == null || token.isEmpty()) {
			return "";
		}
		return token.substring(0, Math.min(8, token.length())).toUpperCase(Locale.ROOT);
	}

	/**
	 * 这份共享当前的设备状态：premium（正版服）/ bound（已绑定且本次一致）/
	 * unbound（老数据，还没绑）/ foreign（本次登录凭证不对，疑似顶号）。
	 */
	public static String state(Share share) {
		if (premium()) {
			return "premium";
		}
		if (share.suspect) {
			return "foreign";
		}
		if (share.token == null || share.token.isEmpty()) {
			return "unbound";
		}
		return "bound";
	}

	/** 开箱前的校验：null 表示放行。 */
	public static Text checkOpen(Share share, ServerPlayerEntity player) {
		if (premium()) {
			return null;
		}
		String token = SESSION.get(player.getUuid());
		if (share.suspect) {
			return Lang.t("el.reason.mismatch");
		}
		if (share.token == null || share.token.isEmpty()) {
			return null;
		}
		if (token == null) {
			return Lang.t("el.reason.noToken");
		}
		if (!token.equals(share.token)) {
			return Lang.t("el.reason.localMismatch");
		}
		return null;
	}

	/** 首次接受时把凭证绑上；已被另一台设备占住返回 false。 */
	public static boolean bind(Share share, ServerPlayerEntity player) {
		if (premium()) {
			return true;
		}
		String token = SESSION.get(player.getUuid());
		if (token == null) {
			// 客户端没上报（老版本/未装模组的客户端）：不绑，维持旧的 UUID 行为
			return true;
		}
		if (share.token == null || share.token.isEmpty()) {
			share.token = token;
			share.suspect = false;
			EnderLinkStore.markDirty();
			return true;
		}
		if (share.token.equals(token)) {
			share.suspect = false;
			return true;
		}
		return false;
	}

	/** 主人确认"这就是本人"后，把凭证改成他当前这台设备（对方不在线时用他申请时留下的凭证）。 */
	public static boolean trust(Share share, ServerPlayerEntity player) {
		String token = player == null ? null : SESSION.get(player.getUuid());
		if (token == null || token.isEmpty()) {
			token = share.pendingToken;
		}
		if (token == null || token.isEmpty()) {
			return false;
		}
		share.token = token;
		share.suspect = false;
		share.pendingToken = "";
		share.pendingAt = 0L;
		EnderLinkStore.markDirty();
		return true;
	}

	/** 换机/重装后，把"我现在这台设备"登记成一条待批准的换机申请。 */
	public static boolean requestRebind(Share share, ServerPlayerEntity player) {
		if (premium()) {
			return false;
		}
		String token = SESSION.get(player.getUuid());
		if (token == null || token.isEmpty()) {
			return false;
		}
		if (token.equals(share.token)) {
			return false;
		}
		share.pendingToken = token;
		share.pendingAt = System.currentTimeMillis();
		EnderLinkStore.markDirty();
		return true;
	}

	public static boolean hasPending(Share share) {
		return share.pendingToken != null && !share.pendingToken.isEmpty();
	}

	/** 玩家登录（或上报凭证）后，把所有和他有关的共享复核一遍。 */
	public static void recheck(ServerPlayerEntity player) {
		if (premium()) {
			return;
		}
		String token = SESSION.get(player.getUuid());
		if (token == null) {
			return;
		}
		for (EnderLinkStore.Chest chest : EnderLinkStore.allChests()) {
			Share share = chest.shares.get(player.getUuid());
			if (share == null || share.token == null || share.token.isEmpty()) {
				if (share != null) {
					share.suspect = false;
				}
				continue;
			}
			boolean mismatch = !token.equals(share.token);
			if (mismatch && !token.equals(share.pendingToken)) {
				// 自动登记成"换机申请"：主人不在线也能等他下次上来批准
				share.pendingToken = token;
				share.pendingAt = System.currentTimeMillis();
				EnderLinkStore.markDirty();
			}
			if (mismatch == share.suspect) {
				continue;
			}
			share.suspect = mismatch;
			if (mismatch) {
				ServerPlayerEntity owner = player.getEntityWorld().getServer().getPlayerManager().getPlayer(chest.owner);
				if (owner != null) {
					owner.sendMessage(Lang.t("el.msg.suspectOwner", player.getGameProfile().name(),
							shortId(share.pendingToken), player.getGameProfile().name()), false);
				}
				EnderLink.LOGGER.warn("device token mismatch for {} on {}'s chest (new device or name squatting), pending={}",
						player.getGameProfile().name(), chest.ownerName, shortId(share.pendingToken));
			}
		}
	}
}
