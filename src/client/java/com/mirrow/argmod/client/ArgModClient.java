package com.mirrow.argmod.client;

import com.mirrow.argmod.ArgMod;
import com.mirrow.argmod.registry.ModBlockEntities;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class ArgModClient implements ClientModInitializer {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(ArgMod.id("main"));
	public static final KeyMapping ZOOM_KEY = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.argmod.zoom", InputConstants.Type.KEYBOARD, InputConstants.KEY_V, CATEGORY));
	public static final KeyMapping ATMOSPHERE_KEY = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.argmod.atmosphere", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, CATEGORY));

	@Override
	public void onInitializeClient() {
		BlockEntityRenderers.register(ModBlockEntities.CRT_COMPUTER, context -> new ScreenRenderer());
		ArgMod.clientUseComputer = ViewController::enter;

		ClientLifecycleEvents.CLIENT_STARTED.register(client -> PostFx.init());
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (ZOOM_KEY.consumeClick()) {
				ViewController.toggleZoom();
			}
			while (ATMOSPHERE_KEY.consumeClick()) {
				PostFx.cycleMode(client);
			}
			ViewController.tick(client);
			if (client.level == null) {
				ScreenTextures.clear();
			}
		});
	}
}
