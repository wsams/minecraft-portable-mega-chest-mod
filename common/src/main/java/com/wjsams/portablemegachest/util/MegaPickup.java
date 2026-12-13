package com.wjsams.portablemegachest.util;

import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Sneak-pickup helpers. Callers require an empty main hand (selected hotbar slot).
 */
public final class MegaPickup {
    private MegaPickup() {}

    /**
     * Puts the picked-up stack into the player's selected hotbar slot (main hand).
     * Falls back to inventory insert, then drop, if the main hand is unexpectedly occupied.
     */
    public static void giveToSelectedSlot(Player player, ItemStack stack) {
        if (player.getMainHandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            return;
        }
        if (!player.addItem(stack)) {
            player.drop(stack, false, Prediction.SERVER_ONLY);
        }
    }
}
