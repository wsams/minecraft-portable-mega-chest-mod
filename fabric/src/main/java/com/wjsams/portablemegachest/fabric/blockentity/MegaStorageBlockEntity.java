package com.wjsams.portablemegachest.fabric.blockentity;

import com.wjsams.portablemegachest.inventory.MegaInventory;
import com.wjsams.portablemegachest.fabric.inventory.ContainerMegaInventory;
import com.wjsams.portablemegachest.menu.MegaLockHost;

import net.minecraft.world.Container;

/**
 * Shared surface for Mega Chest members of the crafting-table storage network on Fabric.
 * On Fabric, inventory is a plain Container (SimpleContainer) instead of ItemStacksResourceHandler.
 */
public interface MegaStorageBlockEntity extends MegaLockHost {
    Container getContainer();

    default MegaInventory getMegaInventory() {
        return new ContainerMegaInventory(getContainer());
    }

    int getSlotCount();

    int contentRevision();

    boolean isLocked();

    void setChanged();
}
