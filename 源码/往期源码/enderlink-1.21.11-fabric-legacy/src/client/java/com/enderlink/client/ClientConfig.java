package com.enderlink.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** 客户端镜像一份服务端配置，供界面显示。 */
public final class ClientConfig {
	public static boolean notifyOwnerOnTake = true;
	public static boolean notifyViewerOnTake = false;
	public static boolean notifyOwnerOnPut = true;
	public static boolean notifyViewerOnPut = false;
	public static boolean showBlockedBanner = true;
	public static boolean allowViewerPut = true;

	public static boolean ready;

	private ClientConfig() {
	}

	public static void accept(String json) {
		try {
			JsonObject root = JsonParser.parseString(json).getAsJsonObject();
			notifyOwnerOnTake = read(root, "notifyOwnerOnTake", true);
			notifyViewerOnTake = read(root, "notifyViewerOnTake", false);
			notifyOwnerOnPut = read(root, "notifyOwnerOnPut", true);
			notifyViewerOnPut = read(root, "notifyViewerOnPut", false);
			showBlockedBanner = read(root, "showBlockedBanner", true);
			allowViewerPut = read(root, "allowViewerPut", true);
			ready = true;
		} catch (Exception ignored) {
			ready = false;
		}
	}

	public static boolean get(String key) {
		return switch (key) {
			case "notifyOwnerOnTake" -> notifyOwnerOnTake;
			case "notifyViewerOnTake" -> notifyViewerOnTake;
			case "notifyOwnerOnPut" -> notifyOwnerOnPut;
			case "notifyViewerOnPut" -> notifyViewerOnPut;
			case "showBlockedBanner" -> showBlockedBanner;
			case "allowViewerPut" -> allowViewerPut;
			default -> false;
		};
	}

	public static void set(String key, boolean value) {
		switch (key) {
			case "notifyOwnerOnTake" -> notifyOwnerOnTake = value;
			case "notifyViewerOnTake" -> notifyViewerOnTake = value;
			case "notifyOwnerOnPut" -> notifyOwnerOnPut = value;
			case "notifyViewerOnPut" -> notifyViewerOnPut = value;
			case "showBlockedBanner" -> showBlockedBanner = value;
			case "allowViewerPut" -> allowViewerPut = value;
			default -> {
			}
		}
	}

	private static boolean read(JsonObject root, String key, boolean def) {
		return root.has(key) ? root.get(key).getAsBoolean() : def;
	}
}
