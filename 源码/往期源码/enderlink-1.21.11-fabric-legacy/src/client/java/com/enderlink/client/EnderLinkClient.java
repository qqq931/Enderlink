package com.enderlink.client;

import com.enderlink.net.BlockedPayload;
import com.enderlink.net.ConfigPayload;
import com.enderlink.net.HelloPayload;
import com.enderlink.net.InvitePayload;
import com.enderlink.net.SyncPayload;
import com.enderlink.net.UiPayload;
import com.enderlink.screen.EnderLinkScreenHandler;
import com.enderlink.screen.ModScreenHandlers;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreens;

public class EnderLinkClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		HandledScreens.register(ModScreenHandlers.ENDER_LINK,
				new HandledScreens.Provider<EnderLinkScreenHandler, EnderLinkScreen>() {
					@Override
					public EnderLinkScreen create(EnderLinkScreenHandler handler,
												  net.minecraft.entity.player.PlayerInventory inventory,
												  net.minecraft.text.Text title) {
						return new EnderLinkScreen(handler, inventory, title);
					}
				});

		// 进服后重读本机的身份密钥文件，按"机器 + 当前账号"算出凭证再报上去
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
				ClientPlayNetworking.send(new HelloPayload(
						ClientIdentity.reload(client.getSession().getUsername()))));

		ClientPlayNetworking.registerGlobalReceiver(SyncPayload.ID, (payload, context) ->
				context.client().execute(() -> ClientData.accept(payload.json())));

		ClientPlayNetworking.registerGlobalReceiver(ConfigPayload.ID, (payload, context) ->
				context.client().execute(() -> ClientConfig.accept(payload.json())));

		ClientPlayNetworking.registerGlobalReceiver(BlockedPayload.ID, (payload, context) ->
				context.client().execute(() -> Banner.push(payload.itemName())));

		ClientPlayNetworking.registerGlobalReceiver(UiPayload.ID, (payload, context) ->
				context.client().execute(() -> {
					if ("config".equals(payload.screen())) {
						MinecraftClient client = context.client();
						client.setScreen(new ConfigScreen());
					}
				}));

		ClientPlayNetworking.registerGlobalReceiver(InvitePayload.ID, (payload, context) ->
				context.client().execute(() -> {
					MinecraftClient client = context.client();
					if (client.currentScreen == null) {
						client.setScreen(new InviteScreen(payload.ownerId(), payload.ownerName()));
					}
				}));
	}
}
