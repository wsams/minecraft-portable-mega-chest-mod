package com.wjsams.portablemegachest.inventory;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;

/** Adapts a NeoForge {@link ItemStacksResourceHandler} to the common {@link MegaInventory} API. */
public final class ResourceHandlerMegaInventory implements MegaInventory {
    private final ItemStacksResourceHandler handler;

    public ResourceHandlerMegaInventory(ItemStacksResourceHandler handler) {
        this.handler = handler;
    }

    public ItemStacksResourceHandler handler() {
        return handler;
    }

    @Override
    public int size() {
        return handler.size();
    }

    @Override
    public ItemStack getStack(int slot) {
        return ItemUtil.getStack(handler, slot);
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        if (stack.isEmpty()) {
            handler.set(slot, ItemResource.EMPTY, 0);
        } else {
            handler.set(slot, ItemResource.of(stack), stack.getCount());
        }
    }
}
