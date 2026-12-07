package com.wjsams.portablemegachest.menu;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.world.inventory.StackCopySlot;

/**
 * Visible window slot. On the server it reads/writes a grouped view entry.
 * On the client it only touches a fixed local shadow slot so container sync cannot
 * corrupt inventory indices when scroll position briefly disagrees between sides.
 */
public class ScrollingSlot extends StackCopySlot {
    private final MegaChestMenu menu;
    private final int localIndex;
    private int lastViewIndex = Integer.MIN_VALUE;

    public ScrollingSlot(MegaChestMenu menu, int localIndex, int x, int y) {
        super(localIndex, x, y);
        this.menu = menu;
        this.localIndex = localIndex;
    }

    private int viewIndex() {
        int index = menu.viewIndex(localIndex);
        if (index != lastViewIndex) {
            clearCachedReturnStack();
            lastViewIndex = index;
        }
        return index;
    }

    @Override
    protected ItemStack getStackCopy() {
        if (menu.isClientSide()) {
            return menu.getClientView(localIndex);
        }
        return menu.getViewStack(viewIndex());
    }

    @Override
    protected void setStackCopy(ItemStack stack) {
        if (menu.isClientSide()) {
            menu.setClientView(localIndex, stack);
            return;
        }
        menu.setViewStack(viewIndex(), stack);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return isActive() && menu.mayPlaceInView(viewIndex(), stack);
    }

    @Override
    public boolean isActive() {
        return viewIndex() >= 0;
    }

    @Override
    public boolean mayPickup(Player player) {
        return isActive() && super.mayPickup(player);
    }

    @Override
    public int getMaxStackSize() {
        return menu.viewCapacity();
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return menu.viewCapacity();
    }

    void clearCache() {
        clearCachedReturnStack();
        lastViewIndex = Integer.MIN_VALUE;
    }
}
