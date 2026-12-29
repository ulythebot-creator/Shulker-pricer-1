package com.shulkerprice;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

public class ShulkerPriceMod implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.shulkerprice.open", InputConstants.Type.KEYBOARD, InputConstants.KEY_N, KeyMapping.Category.MISC));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (open.consumeClick()) {
				if (client.player != null && client.gui.screen() == null) {
					client.gui.setScreen(new PriceScreen());
				}
			}
		});
	}
}
