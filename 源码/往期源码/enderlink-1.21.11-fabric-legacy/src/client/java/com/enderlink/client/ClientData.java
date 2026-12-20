package com.enderlink.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

public final class ClientData {
	public static final List<Entry> received = new ArrayList<>();
	public static final List<Entry> pending = new ArrayList<>();
	public static final List<Entry> mine = new ArrayList<>();
	public static final List<Entry> online = new ArrayList<>();
	public static final List<String> chestItems = new ArrayList<>();

	public static int version;

	public static String viewOwner = "";
	public static String viewName = "";
	public static boolean own = true;

	private ClientData() {
	}

	public record Entry(String id, String name, boolean accepted, List<String> banned, String device, String deviceId,
						 boolean pending, String pendingId) {
	}

	public static void accept(String json) {
		JsonObject root = JsonParser.parseString(json).getAsJsonObject();
		viewOwner = opt(root, "viewOwner");
		viewName = opt(root, "viewName");
		own = root.has("own") && root.get("own").getAsBoolean();
		received.clear();
		pending.clear();
		mine.clear();
		online.clear();
		chestItems.clear();
		version++;
		readSimple(root, "received", received);
		readSimple(root, "pending", pending);
		readSimple(root, "online", online);
		if (root.has("chestItems")) {
			for (JsonElement element : root.getAsJsonArray("chestItems")) {
				String id = element.getAsString();
				chestItems.add(id == null ? "" : id);
			}
		}
		if (root.has("mine")) {
			for (JsonElement element : root.getAsJsonArray("mine")) {
				JsonObject o = element.getAsJsonObject();
				List<String> banned = new ArrayList<>();
				if (o.has("banned")) {
					for (JsonElement b : o.getAsJsonArray("banned")) {
						banned.add(b.getAsString());
					}
				}
				mine.add(new Entry(opt(o, "id"), opt(o, "name"), o.has("accepted") && o.get("accepted").getAsBoolean(), banned,
						opt(o, "device"), opt(o, "deviceId"),
						o.has("pending") && o.get("pending").getAsBoolean(), opt(o, "pendingId")));
			}
		}
	}

	private static void readSimple(JsonObject root, String key, List<Entry> target) {
		if (!root.has(key)) {
			return;
		}
		JsonArray array = root.getAsJsonArray(key);
		for (JsonElement element : array) {
			JsonObject o = element.getAsJsonObject();
			target.add(new Entry(opt(o, "id"), opt(o, "name"), true, List.of(), "", "", false, ""));
		}
	}

	private static String opt(JsonObject o, String key) {
		return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
	}

	public static Entry findMine(String id) {
		for (Entry entry : mine) {
			if (entry.id().equals(id)) {
				return entry;
			}
		}
		return null;
	}
}