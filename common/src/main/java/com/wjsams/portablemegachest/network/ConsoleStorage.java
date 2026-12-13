package com.wjsams.portablemegachest.network;

import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Flat storage view for the crafting-table console (PMC network or one mega-ender handler).
 */
public interface ConsoleStorage {
    int size();

    void rebuildSlotMap();

    ItemStack getStack(int absolute);

    void setStack(int absolute, ItemStack stack);

    boolean mayPlace(int absolute, ItemStack stack);

    ItemStack insert(ItemStack stack);

    ItemStack extractMatching(ItemStack like, int amount);

    ItemStack extractMatching(Ingredient ingredient, int amount);

    int countMatching(ItemStack like);

    int countMatching(Ingredient ingredient);

    int contentRevision();

    List<ItemStack> craftingStock();

    int filledSlots();

    int[] buildSortedView(String searchQuery);

    /** Display count of physical terminals (PMC chests) or 1 for ender. */
    int terminalCount();
}
