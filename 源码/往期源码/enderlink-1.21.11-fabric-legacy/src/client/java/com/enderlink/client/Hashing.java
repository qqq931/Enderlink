package com.enderlink.client;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** 小工具：SHA-256 取十六进制。 */
public final class Hashing {
	private Hashing() {
	}

	public static String sha256Hex(String text) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] bytes = digest.digest(text.getBytes(StandardCharsets.UTF_8));
			StringBuilder sb = new StringBuilder(bytes.length * 2);
			for (byte b : bytes) {
				sb.append(String.format("%02x", b));
			}
			return sb.toString();
		} catch (Exception e) {
			return Integer.toHexString(text.hashCode());
		}
	}

	public static String shortHex(String text, int chars) {
		String hex = sha256Hex(text).toUpperCase(java.util.Locale.ROOT);
		return hex.substring(0, Math.min(chars, hex.length()));
	}
}
