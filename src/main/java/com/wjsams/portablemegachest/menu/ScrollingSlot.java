package com.wjsams.portablemegachest.menu;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.world.inventory.StackCopySlot;

/**
 * Visible window slot. On the server it maps through {@link MegaChestMenu#absoluteSlot(int)}.
 * On the client it only touches a fixed local shadow slot so container sync cannot
 * corrupt inventory indices when scroll position briefly disagrees between sides.
 */
public class ScrollingSlot extends StackCopySlot {
    private final MegaChestMenu menu;
    private final int localIndex;
    private int lastAbsolute = Integer.MIN_VALUE;

    public ScrollingSlot(MegaChestMenu menu, int localIndex, int x, int y) {
        super(localIndex, x, y, Slot.Section.CONTAINER);
        this.menu = menu;
        this.localIndex = localIndex;
    }

    private int absoluteIndex() {
        int index = menu.absoluteSlot(localIndex);
        if (index != lastAbsolute) {
            clearCachedReturnStack();
            lastAbsolute = index;
        }
        return index;
    }

    @Override
    protected ItemStack getStackCopy() {
        if (menu.isClientSide()) {
            return menu.getClientView(localIndex);
        }
        return menu.getAbsoluteStack(absoluteIndex());
    }

    @Override
    protected void setStackCopy(ItemStack stack) {
        if (menu.isClientSide()) {
            menu.setClientView(localIndex, stack);
            return;
        }
        menu.setAbsoluteStack(absoluteIndex(), stack);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        if (!isActive()) {
            return false;
        }
        // Client has no authoritative absolute map while searching; server validates placement.
        if (menu.isClientSide()) {
            return true;
        }
        return menu.mayPlaceAbsolute(absoluteIndex(), stack);
    }

    @Override
    public boolean isActive() {
        return menu.isLocalSlotActive(localIndex);
    }

    @Override
    public boolean mayPickup(Player player) {
        return isActive() && super.mayPickup(player);
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return Math.max(1, stack.getMaxStackSize());
    }

    void clearCache() {
        clearCachedReturnStack();
        lastAbsolute = Integer.MIN_VALUE;
    }
}
