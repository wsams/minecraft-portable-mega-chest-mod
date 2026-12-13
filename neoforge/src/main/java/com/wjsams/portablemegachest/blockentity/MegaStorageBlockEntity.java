package com.wjsams.portablemegachest.blockentity;

import com.wjsams.portablemegachest.inventory.MegaInventory;
import com.wjsams.portablemegachest.inventory.ResourceHandlerMegaInventory;
import com.wjsams.portablemegachest.menu.MegaLockHost;

import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

/**
 * Shared surface for Mega Chest / Mega Shulker members of the crafting-table storage network.
 */
public interface MegaStorageBlockEntity extends MegaLockHost {
    ItemStacksResourceHandler getInventory();

    default MegaInventory getMegaInventory() {
        return new ResourceHandlerMegaInventory(getInventory());
    }

    int getSlotCount();

    int contentRevision();

    boolean isLocked();

    void setChanged();
}
