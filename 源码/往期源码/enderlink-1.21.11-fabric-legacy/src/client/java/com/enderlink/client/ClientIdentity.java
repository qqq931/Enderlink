package com.enderlink.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;

/**
 * 本机身份密钥。
 *
 * <p>文件：{@code config/enderlink-identity.json}，里面只有一个 {@code secret}（32 位十六进制）。
 * 每次进服都会重新读这个文件，所以你可以在游戏外直接改它、备份它、或者把旧文件拷回来；
 * 不用重启游戏，下次进服就生效。</p>
 *
 * <p>真正发给服务端的是 {@code H(secret + 机器指纹 + 账号名)}，所以：</p>
 * <ul>
 *   <li>别人只有拿到你的文件、在你的这台电脑上、并且用你的账号名，才能算出同一个凭证；</li>
 *   <li>把文件拷到他自己的电脑上没用；同一台电脑上的另一个账号也各算各的。</li>
 * </ul>
 */
public final class ClientIdentity {
	private static final String FILE_NAME = "enderlink-identity.json";
	private static final String LEGACY_FILE_NAME = "enderlink-client.json";

	private static String secret = "";
	private static String token = "";
	private static String account = "";
	private static boolean loaded;

	private ClientIdentity() {
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	/** 每次进服前调一次：重新读盘并按"机器指纹 + 当前账号"算出要上报的凭证。 */
	public static String reload(String accountName) {
		readOrCreate();
		account = accountName == null ? "" : accountName.trim().toLowerCase(java.util.Locale.ROOT);
		token = derive(secret, account);
		loaded = true;
		return token;
	}

	public static String token() {
		if (!loaded) {
			reload(currentAccount());
		}
		return token;
	}

	/** 当前登录的账号名（拿不到就空串）。 */
	public static String currentAccount() {
		try {
			return net.minecraft.client.MinecraftClient.getInstance().getSession().getUsername();
		} catch (Exception e) {
			return "";
		}
	}

	public static String account() {
		if (!loaded) {
			token();
		}
		return account;
	}

	/** 给界面/聊天显示的短编号。 */
	public static String shortId() {
		String value = token();
		return value.isEmpty() ? "????" : value.substring(0, 8).toUpperCase(java.util.Locale.ROOT);
	}

	public static String secretShort() {
		if (!loaded) {
			readOrCreate();
		}
		return secret.isEmpty() ? "????" : secret.substring(0, 8).toUpperCase(java.util.Locale.ROOT);
	}

	public static String fingerprintShort() {
		return MachineFingerprint.shortId();
	}

	public static boolean fileExists() {
		return Files.exists(path());
	}

	/**
	 * 凭证 = H(secret | 机器指纹 | 账号名)。带上账号名，是为了同一台电脑上的多个账号各算各的，
	 * 不会因为共用一台机器就共用同一个凭证。
	 */
	private static String derive(String value, String accountName) {
		return Hashing.sha256Hex(value + "|" + MachineFingerprint.raw() + "|" + accountName).substring(0, 32);
	}

	private static void readOrCreate() {
		String read = read(path());
		if (read.isEmpty()) {
			// 兼容上一版：把旧文件里的 token 当作 secret 迁移过来，尽量不打扰已有共享
			read = read(FabricLoader.getInstance().getConfigDir().resolve(LEGACY_FILE_NAME));
		}
		if (!read.isEmpty()) {
			secret = read;
			return;
		}
		secret = randomSecret();
		write();
	}

	private static String read(Path path) {
		try {
			if (!Files.exists(path)) {
				return "";
			}
			String text = Files.readString(path, StandardCharsets.UTF_8).trim();
			if (text.isEmpty()) {
				return "";
			}
			if (text.startsWith("{")) {
				JsonObject root = JsonParser.parseString(text).getAsJsonObject();
				for (String key : new String[]{"secret", "token"}) {
					if (root.has(key)) {
						String value = root.get(key).getAsString().trim().toLowerCase(java.util.Locale.ROOT);
						if (isValid(value)) {
							return value;
						}
					}
				}
				return "";
			}
			return isValid(text.toLowerCase(java.util.Locale.ROOT)) ? text.toLowerCase(java.util.Locale.ROOT) : "";
		} catch (Exception e) {
			return "";
		}
	}

	private static boolean isValid(String value) {
		if (value.length() < 16 || value.length() > 64) {
			return false;
		}
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) {
				return false;
			}
		}
		return true;
	}

	private static String randomSecret() {
		byte[] bytes = new byte[16];
		new SecureRandom().nextBytes(bytes);
		StringBuilder sb = new StringBuilder(32);
		for (byte b : bytes) {
			sb.append(String.format("%02x", b));
		}
		return sb.toString();
	}

	private static void write() {
		try {
			Path path = path();
			Files.createDirectories(path.getParent());
			JsonObject root = new JsonObject();
			root.addProperty("secret", secret);
			root.addProperty("关于", "这是你在 EnderLink 里的本机身份密钥。备份它可以换机恢复；"
					+ "贴给别人等于把你的设备身份给他，别外传。改完存盘，下次进服生效。");
			Files.writeString(path, root.toString(), StandardCharsets.UTF_8);
		} catch (Exception ignored) {
			// 写不了也能用，只是每次启动会重新生成
		}
	}
}
