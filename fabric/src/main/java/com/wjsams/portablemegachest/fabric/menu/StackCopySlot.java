package com.wjsams.portablemegachest.fabric.menu;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Fabric replacement for NeoForge's {@code StackCopySlot}.
 * <p>
 * Vanilla often mutates the stack returned by {@link #getItem()} in place and then
 * calls {@link #setChanged()}. We cache that stack and write it back on
 * {@code setChanged}, matching NeoForge's behavior for immutable-backed slots.
 */
public abstract class StackCopySlot extends Slot {
    private static final Container DUMMY = new SimpleContainer(0);

    private @Nullable ItemStack cachedReturnedStack = null;

    public StackCopySlot(int index, int x, int y) {
        super(DUMMY, index, x, y, Slot.Section.CONTAINER);
    }

    protected abstract ItemStack getStackCopy();

    protected abstract void setStackCopy(ItemStack stack);

    /**
     * Clears the cached return stack so a later {@link #setChanged()} cannot write a
     * stale mutation over a backing inventory that was updated directly.
     */
    protected void clearCachedReturnStack() {
        cachedReturnedStack = null;
    }

    @Override
    public final ItemStack getItem() {
        return cachedReturnedStack = getStackCopy();
    }

    @Override
    public final void set(ItemStack stack) {
        setStackCopy(stack);
        cachedReturnedStack = stack;
    }

    @Override
    public final void setByPlayer(ItemStack newStack, ItemStack oldStack) {
        set(newStack);
    }

    @Override
    public final void setChanged() {
        if (cachedReturnedStack != null && !ItemStack.matches(cachedReturnedStack, getStackCopy())) {
            set(cachedReturnedStack);
        }
    }

    @Override
    public ItemStack remove(int amount) {
        ItemStack stack = getStackCopy().copy();
        ItemStack ret = stack.split(amount);
        set(stack);
        clearCachedReturnStack();
        return ret;
    }

    @Override
    public boolean hasItem() {
        return !getItem().isEmpty();
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return Math.max(1, stack.getMaxStackSize());
    }

    @Override
    public boolean mayPickup(net.minecraft.world.entity.player.Player player) {
        return !getItem().isEmpty();
    }

    @Override
    public ItemStack safeTake(int count, int decrement, net.minecraft.world.entity.player.Player player) {
        if (!mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        return remove(Math.min(count, decrement));
    }
}
