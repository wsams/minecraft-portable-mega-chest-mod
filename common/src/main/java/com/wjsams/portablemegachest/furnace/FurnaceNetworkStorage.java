package com.wjsams.portablemegachest.furnace;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** The storage-network operations a Portable Mega Furnace needs; implemented by each loader's NetworkInventory. */
public interface FurnaceNetworkStorage {
    /** Inserts in network fill order; returns the leftover. */
    ItemStack insert(ItemStack stack);

    /** Extracts up to {@code amount} of one item type matching {@code ingredient}. */
    ItemStack extractMatching(Ingredient ingredient, int amount);
}
