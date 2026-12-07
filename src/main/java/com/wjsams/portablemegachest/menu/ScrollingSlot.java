package com.wjsams.portablemegachest.menu;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.world.inventory.StackCopySlot;

public class ScrollingSlot extends StackCopySlot {
    private final MegaChestMenu menu;
    private final int localIndex;

    public ScrollingSlot(MegaChestMenu menu, int localIndex, int x, int y) {
        super(localIndex, x, y);
        this.menu = menu;
        this.localIndex = localIndex;
    }

    private int absoluteIndex() {
        return menu.absoluteSlot(localIndex);
    }

    @Override
    protected ItemStack getStackCopy() {
        int index = absoluteIndex();
        if (index < 0 || index >= menu.getHandler().size()) {
            return ItemStack.EMPTY;
        }
        return ItemUtil.getStack(menu.getHandler(), index);
    }

    @Override
    protected void setStackCopy(ItemStack stack) {
        int index = absoluteIndex();
        if (index < 0 || index >= menu.getHandler().size()) {
            return;
        }
        if (stack.isEmpty()) {
            menu.getHandler().set(index, ItemResource.EMPTY, 0);
        } else {
            menu.getHandler().set(index, ItemResource.of(stack), stack.getCount());
        }
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return menu.getHandler().isValid(absoluteIndex(), ItemResource.of(stack));
    }

    @Override
    public boolean isActive() {
        return absoluteIndex() < menu.getHandler().size();
    }

    @Override
    public boolean mayPickup(Player player) {
        return isActive() && super.mayPickup(player);
    }
}
