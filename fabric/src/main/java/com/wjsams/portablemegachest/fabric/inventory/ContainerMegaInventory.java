package com.wjsams.portablemegachest.fabric.inventory;

import com.wjsams.portablemegachest.inventory.MegaInventory;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * Adapts a vanilla {@link Container} (e.g. SimpleContainer) to the common {@link MegaInventory} API.
 */
public final class ContainerMegaInventory implements MegaInventory {
    private final Container container;

    public ContainerMegaInventory(Container container) {
        this.container = container;
    }

    public Container container() {
        return container;
    }

    @Override
    public int size() {
        return container.getContainerSize();
    }

    @Override
    public ItemStack getStack(int slot) {
        return container.getItem(slot);
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        container.setItem(slot, stack);
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return container.canPlaceItem(slot, stack);
    }

    @Override
    public void clear() {
        container.clearContent();
    }
}
