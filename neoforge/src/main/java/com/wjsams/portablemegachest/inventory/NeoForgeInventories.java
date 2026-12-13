package com.wjsams.portablemegachest.inventory;

import com.wjsams.portablemegachest.component.MegaContents;

import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

public final class NeoForgeInventories {
    private NeoForgeInventories() {}

    public static MegaInventory wrap(ItemStacksResourceHandler handler) {
        return new ResourceHandlerMegaInventory(handler);
    }

    public static MegaContents fromHandler(ItemStacksResourceHandler handler) {
        return MegaContents.fromInventory(wrap(handler));
    }

    public static void applyTo(MegaContents contents, ItemStacksResourceHandler handler) {
        contents.applyTo(wrap(handler));
    }
}
