package com.wjsams.portablemegachest.inventory;

import net.minecraft.world.item.ItemStack;

/**
 * Loader-agnostic slot inventory used by mega storage menus and network pooling.
 * NeoForge wraps {@code ItemStacksResourceHandler}; Fabric wraps Transfer / SimpleContainer.
 */
public interface MegaInventory {
    int size();

    ItemStack getStack(int slot);

    void setStack(int slot, ItemStack stack);

    /** Returns true if the stack may be placed in this slot. */
    default boolean isValid(int slot, ItemStack stack) {
        return true;
    }

    default boolean isEmpty() {
        for (int i = 0; i < size(); i++) {
            if (!getStack(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Clear every slot. */
    default void clear() {
        for (int i = 0; i < size(); i++) {
            setStack(i, ItemStack.EMPTY);
        }
    }
}
