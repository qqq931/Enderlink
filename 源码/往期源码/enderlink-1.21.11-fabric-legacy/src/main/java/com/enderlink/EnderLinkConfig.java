package com.enderlink;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class EnderLinkConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Path file;
	private static JsonObject root = new JsonObject();

	public static boolean notifyOwnerOnTake = true;
	public static boolean notifyViewerOnTake = false;
	public static boolean notifyOwnerOnPut = true;
	public static boolean notifyViewerOnPut = false;
	public static boolean showBlockedBanner = true;
	public static boolean allowViewerPut = true;

	public static void load() {
		file = FabricLoader.getInstance().getConfigDir().resolve("enderlink.json");
		if (Files.exists(file)) {
			try {
				root = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), JsonObject.class);
				if (root == null) {
					root = new JsonObject();
				}
			} catch (Exception e) {
				EnderLink.LOGGER.warn("failed to read config", e);
				root = new JsonObject();
			}
		}
		notifyOwnerOnTake = read(root, "notifyOwnerOnTake", true);
		notifyViewerOnTake = read(root, "notifyViewerOnTake", false);
		notifyOwnerOnPut = read(root, "notifyOwnerOnPut", true);
		notifyViewerOnPut = read(root, "notifyViewerOnPut", false);
		showBlockedBanner = read(root, "showBlockedBanner", true);
		allowViewerPut = read(root, "allowViewerPut", true);
		write();
	}

	private static boolean read(JsonObject obj, String key, boolean def) {
		return obj.has(key) ? obj.get(key).getAsBoolean() : def;
	}

	public static String toJson() {
		JsonObject out = new JsonObject();
		out.addProperty("notifyOwnerOnTake", notifyOwnerOnTake);
		out.addProperty("notifyViewerOnTake", notifyViewerOnTake);
		out.addProperty("notifyOwnerOnPut", notifyOwnerOnPut);
		out.addProperty("notifyViewerOnPut", notifyViewerOnPut);
		out.addProperty("showBlockedBanner", showBlockedBanner);
		out.addProperty("allowViewerPut", allowViewerPut);
		return out.toString();
	}

	/** 按名字改一项，返回是否改成功。 */
	public static boolean set(String key, boolean value) {
		switch (key) {
			case "notifyOwnerOnTake" -> notifyOwnerOnTake = value;
			case "notifyViewerOnTake" -> notifyViewerOnTake = value;
			case "notifyOwnerOnPut" -> notifyOwnerOnPut = value;
			case "notifyViewerOnPut" -> notifyViewerOnPut = value;
			case "showBlockedBanner" -> showBlockedBanner = value;
			case "allowViewerPut" -> allowViewerPut = value;
			default -> {
				return false;
			}
		}
		write();
		return true;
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

	public static void write() {
		root.addProperty("notifyOwnerOnTake", notifyOwnerOnTake);
		root.addProperty("notifyViewerOnTake", notifyViewerOnTake);
		root.addProperty("notifyOwnerOnPut", notifyOwnerOnPut);
		root.addProperty("notifyViewerOnPut", notifyViewerOnPut);
		root.addProperty("showBlockedBanner", showBlockedBanner);
		root.addProperty("allowViewerPut", allowViewerPut);
		if (file == null) {
			return;
		}
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(root), StandardCharsets.UTF_8);
		} catch (Exception e) {
			EnderLink.LOGGER.warn("failed to write config", e);
		}
	}
}
