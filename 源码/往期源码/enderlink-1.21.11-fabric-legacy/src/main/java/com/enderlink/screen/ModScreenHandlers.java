package com.enderlink.screen;

import com.enderlink.EnderLink;
import com.enderlink.net.OpenData;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModScreenHandlers {
	public static final ExtendedScreenHandlerType<EnderLinkScreenHandler, OpenData> ENDER_LINK =
			new ExtendedScreenHandlerType<>(EnderLinkScreenHandler::new, OpenData.PACKET_CODEC);

	private ModScreenHandlers() {
	}

	public static void init() {
		Registry.register(Registries.SCREEN_HANDLER, EnderLink.id("ender_link"), ENDER_LINK);
	}
}