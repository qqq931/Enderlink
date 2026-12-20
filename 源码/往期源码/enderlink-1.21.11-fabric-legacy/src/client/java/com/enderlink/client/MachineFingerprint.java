package com.enderlink.client;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * 机器指纹：用来把"密钥文件"和"这台电脑"绑在一起。
 * 别人就算把你的 enderlink-identity.json 拷走，换台电脑算出来的凭证也不一样。
 */
public final class MachineFingerprint {
	private static String cached = "";

	private MachineFingerprint() {
	}

	public static String raw() {
		if (!cached.isEmpty()) {
			return cached;
		}
		String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		StringBuilder sb = new StringBuilder();
		if (os.contains("win")) {
			String guid = query("reg", "query", "HKLM\\SOFTWARE\\Microsoft\\Cryptography", "/v", "MachineGuid");
			sb.append(extract(guid, "MachineGuid"));
		} else if (os.contains("mac")) {
			String out = query("/usr/sbin/ioreg", "-rd1", "-c", "IOPlatformExpertDevice");
			sb.append(extract(out, "IOPlatformUUID"));
		} else {
			try {
				sb.append(Files.readString(Path.of("/etc/machine-id"), StandardCharsets.UTF_8).trim());
			} catch (Exception ignored) {
				// 读不到就用下面的兜底信息
			}
		}
		// 兜底/补充：用户目录 + 系统架构，保证任何系统上都能得到一段稳定字符串
		if (sb.toString().trim().isEmpty()) {
			sb.append(System.getProperty("user.name", "?"))
					.append('|').append(System.getProperty("user.home", "?"))
					.append('|').append(System.getProperty("os.arch", "?"))
					.append('|').append(os);
		}
		cached = sb.toString().trim();
		return cached;
	}

	/** 短哈希，给界面显示，不泄露原始机器信息。 */
	public static String shortId() {
		return Hashing.shortHex(raw(), 8);
	}

	private static String extract(String text, String key) {
		for (String line : text.split("\\R")) {
			if (line.contains(key)) {
				int idx = line.lastIndexOf(":") >= 0 ? line.lastIndexOf(":") + 1 : 0;
				String value = line.substring(idx).replace("\"", "").trim();
				if (!value.isEmpty()) {
					return value;
				}
			}
		}
		return "";
	}

	private static String query(String... command) {
		try {
			Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
			StringBuilder out = new StringBuilder();
			try (BufferedReader reader = new BufferedReader(
					new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
				String line;
				while ((line = reader.readLine()) != null) {
					out.append(line).append('\n');
				}
			}
			if (!process.waitFor(1200, TimeUnit.MILLISECONDS)) {
				process.destroyForcibly();
			}
			return out.toString();
		} catch (Exception e) {
			return "";
		}
	}
}
