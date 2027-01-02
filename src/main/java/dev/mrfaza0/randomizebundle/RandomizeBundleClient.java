package dev.mrfaza0.randomizebundle;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionResult;

public class RandomizeBundleClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		RandomizeBundleConfig.load();

		// Fires on right-click with an item in hand. We never cancel it (PASS = vanilla goes on),
		// we only change which bundle entry is selected before the vanilla use happens.
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide()) {
				BundleRandomizer.pickRandom(player, hand, false);
			}
			return InteractionResult.PASS;
		});

		// Holding right-click keeps dropping items; pick a new random one after each drop.
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			LocalPlayer player = client.player;
			if (player != null && player.isUsingItem()) {
				BundleRandomizer.pickRandom(player, player.getUsedItemHand(), true);
			}
		});
	}
}
