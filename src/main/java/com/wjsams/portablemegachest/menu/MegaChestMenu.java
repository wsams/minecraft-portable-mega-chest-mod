package com.wjsams.portablemegachest.menu;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MegaChestMenu extends AbstractContainerMenu {
    public static final int COLUMNS = 9;
    public static final int VISIBLE_ROWS = 6;
    public static final int VISIBLE_SLOTS = COLUMNS * VISIBLE_ROWS;

    private final ItemStacksResourceHandler handler;
    private final ContainerLevelAccess access;
    private final MegaChestBlockEntity blockEntity;
    private int scrollRow;

    public MegaChestMenu(int containerId, Inventory playerInv, MegaChestBlockEntity blockEntity) {
        super(ModRegistries.MEGA_CHEST_MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.handler = blockEntity.getInventory();
        this.access = ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos());
        this.scrollRow = 0;

        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return scrollRow;
            }

            @Override
            public void set(int value) {
                scrollRow = Math.max(0, Math.min(value, maxScrollRow()));
            }
        });

        for (int row = 0; row < VISIBLE_ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                int local = row * COLUMNS + col;
                addSlot(new ScrollingSlot(this, local, 8 + col * 18, 18 + row * 18));
            }
        }

        addStandardInventorySlots(playerInv, 8, 140);
    }

    public static MegaChestMenu fromNetwork(int containerId, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        BlockEntity be = playerInv.player.level().getBlockEntity(pos);
        if (be instanceof MegaChestBlockEntity mega) {
            return new MegaChestMenu(containerId, playerInv, mega);
        }
        // Fallback dummy for broken sync
        MegaChestBlockEntity dummy = new MegaChestBlockEntity(pos,
                ModRegistries.MEGA_CHEST.get().defaultBlockState());
        return new MegaChestMenu(containerId, playerInv, dummy);
    }

    public ItemStacksResourceHandler getHandler() {
        return handler;
    }

    public MegaChestBlockEntity getBlockEntity() {
        return blockEntity;
    }

    public int getScrollRow() {
        return scrollRow;
    }

    public int absoluteSlot(int localIndex) {
        return scrollRow * COLUMNS + localIndex;
    }

    public int maxScrollRow() {
        int rows = (int) Math.ceil(handler.size() / (double) COLUMNS);
        return Math.max(0, rows - VISIBLE_ROWS);
    }

    public void setScrollRow(int row) {
        this.scrollRow = Math.max(0, Math.min(row, maxScrollRow()));
        broadcastChanges();
    }

    public void sortInventory() {
        int size = handler.size();
        List<ItemStack> stacks = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            ItemStack stack = ItemUtil.getStack(handler, i);
            if (!stack.isEmpty()) {
                stacks.add(stack.copy());
            }
            handler.set(i, ItemResource.EMPTY, 0);
        }

        Map<String, ItemStack> merged = new HashMap<>();
        List<ItemStack> leftovers = new ArrayList<>();
        for (ItemStack stack : stacks) {
            String key = stack.typeHolder().getRegisteredName() + "|" + stack.getComponentsPatch().toString();
            ItemStack existing = merged.get(key);
            if (existing == null) {
                merged.put(key, stack);
            } else if (ItemStack.isSameItemSameComponents(existing, stack)) {
                int max = existing.getMaxStackSize();
                int space = max - existing.getCount();
                if (space >= stack.getCount()) {
                    existing.grow(stack.getCount());
                } else if (space > 0) {
                    existing.grow(space);
                    stack.shrink(space);
                    leftovers.add(stack);
                } else {
                    leftovers.add(stack);
                }
            } else {
                leftovers.add(stack);
            }
        }

        List<ItemStack> sorted = new ArrayList<>(merged.values());
        sorted.addAll(leftovers);
        sorted.sort(Comparator
                .comparing((ItemStack s) -> s.typeHolder().getRegisteredName())
                .thenComparingInt(ItemStack::getCount)
                .reversed());

        // Re-merge after sort into proper stacks
        List<ItemStack> finalStacks = new ArrayList<>();
        for (ItemStack stack : sorted) {
            while (!stack.isEmpty()) {
                boolean mergedInto = false;
                for (ItemStack dest : finalStacks) {
                    if (ItemStack.isSameItemSameComponents(dest, stack) && dest.getCount() < dest.getMaxStackSize()) {
                        int space = dest.getMaxStackSize() - dest.getCount();
                        int move = Math.min(space, stack.getCount());
                        dest.grow(move);
                        stack.shrink(move);
                        mergedInto = true;
                        break;
                    }
                }
                if (!mergedInto) {
                    int take = Math.min(stack.getCount(), stack.getMaxStackSize());
                    finalStacks.add(stack.copyWithCount(take));
                    stack.shrink(take);
                }
            }
        }

        finalStacks.sort(Comparator.comparing((ItemStack s) -> s.typeHolder().getRegisteredName())
                .thenComparing(ItemStack::getCount, Comparator.reverseOrder()));

        for (int i = 0; i < finalStacks.size() && i < size; i++) {
            ItemStack stack = finalStacks.get(i);
            handler.set(i, ItemResource.of(stack), stack.getCount());
        }
        blockEntity.setChanged();
        broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModRegistries.MEGA_CHEST.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        result = stack.copy();

        int chestSlots = VISIBLE_SLOTS;
        int playerStart = chestSlots;
        int playerEnd = slots.size();

        if (index < chestSlots) {
            if (!moveItemStackTo(stack, playerStart, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!moveItemStackIntoChest(stack)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return result;
    }

    private boolean moveItemStackIntoChest(ItemStack stack) {
        int original = stack.getCount();
        // Pass 0: fill existing stacks; pass 1: empty slots
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < handler.size(); i++) {
                if (stack.isEmpty()) {
                    return true;
                }
                ItemStack existing = ItemUtil.getStack(handler, i);
                if (pass == 0) {
                    if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, stack)) {
                        continue;
                    }
                } else if (!existing.isEmpty()) {
                    continue;
                }
                if (!handler.isValid(i, ItemResource.of(stack))) {
                    continue;
                }
                int max = Math.min(stack.getMaxStackSize(), (int) handler.getCapacityAsLong(i, ItemResource.of(stack)));
                int canPlace = max - existing.getCount();
                if (canPlace <= 0) {
                    continue;
                }
                int move = Math.min(canPlace, stack.getCount());
                ItemStack placed = existing.isEmpty()
                        ? stack.copyWithCount(move)
                        : existing.copyWithCount(existing.getCount() + move);
                handler.set(i, ItemResource.of(placed), placed.getCount());
                stack.shrink(move);
            }
        }
        return stack.getCount() < original;
    }
}
