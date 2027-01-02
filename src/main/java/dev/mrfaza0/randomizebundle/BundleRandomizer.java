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

		// In 26.3 getSelectedItem() returns the selected entry, or null when nothing is selected.
		if (onlyIfNothingSelected && contents.getSelectedItem() != null) {
			return;
		}

		int index = ThreadLocalRandom.current().nextInt(contents.size());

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

		// Selecting an already selected entry deselects it (it is a toggle). We can't read the old
		// index directly, so toggle locally and look at the result: if nothing is selected now,
		// the entry was selected before, so toggle once more to end up with it selected.
		boolean toggledTwice = false;
		BundleItem.toggleSelectedItem(stack, index);
		BundleContents after = stack.get(DataComponents.BUNDLE_CONTENTS);
		if (after != null && after.getSelectedItem() == null) {
			BundleItem.toggleSelectedItem(stack, index);
			toggledTwice = true;
		}

		// The server toggles too, so it has to receive the same number of packets.
		connection.send(new ServerboundSelectBundleItemPacket(slotIndex, index));
		if (toggledTwice) {
			connection.send(new ServerboundSelectBundleItemPacket(slotIndex, index));
		}
	}
}
