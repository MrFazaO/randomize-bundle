package dev.mrfaza0.randomizebundle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundSelectBundleItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Client-side trick: the server removes the *selected* bundle entry when the bundle is used
 * (the same thing that happens when you scroll over a bundle in the inventory). So right before
 * the use, we select a random entry locally and tell the server about it with the vanilla
 * "select bundle item" packet. No server-side mod is needed.
 */
public final class BundleRandomizer {
	private BundleRandomizer() {
	}

	/**
	 * @param onlyIfNothingSelected when true, an existing selection is left alone
	 *                              (used while holding right-click, to pick a new item after each drop)
	 */
	public static void pickRandom(Player player, InteractionHand hand, boolean onlyIfNothingSelected) {
		RandomizeBundleConfig config = RandomizeBundleConfig.get();
		if (!config.enabled || !config.shiftMode.allows(player.isShiftKeyDown())) {
			return;
		}

		ItemStack stack = player.getItemInHand(hand);
		BundleContents contents = stack.get(DataComponents.BUNDLE_CONTENTS);
		if (contents == null || contents.size() < 2) {
			return; // empty or a single entry: nothing to randomize
		}

		int selected = contents.getSelectedItem();
		if (onlyIfNothingSelected && selected != -1) {
			return;
		}

		int index = ThreadLocalRandom.current().nextInt(contents.size());
		if (index == selected) {
			return; // already selected (toggling again would deselect it)
		}

		// The select packet refers to a slot of the player's inventory menu.
		int slotIndex = -1;
		for (Slot slot : player.inventoryMenu.slots) {
			if (slot.getItem() == stack) {
				slotIndex = slot.index;
				break;
			}
		}
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		if (slotIndex < 0 || connection == null) {
			return;
		}

		BundleItem.toggleSelectedItem(stack, index); // local copy, so the client prediction matches
		connection.send(new ServerboundSelectBundleItemPacket(slotIndex, index));
	}
}
