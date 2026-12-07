package com.wjsams.portablemegachest.menu;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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

public class MegaChestMenu extends AbstractContainerMenu {
    public static final int COLUMNS = 9;
    public static final int VISIBLE_ROWS = 6;
    public static final int VISIBLE_SLOTS = COLUMNS * VISIBLE_ROWS;
    /** Empty deposit slots shown after grouped items so new item types can be placed. */
    private static final int EMPTY_DEPOSIT_SLOTS = VISIBLE_SLOTS;

    private final ItemStacksResourceHandler handler;
    private final ContainerLevelAccess access;
    private final MegaChestBlockEntity blockEntity;
    private int scrollRow;
    private String searchQuery = "";
    /**
     * View entries: each entry is one or more absolute inventory indices.
     * Identical stacks are grouped into a single entry with a combined count.
     */
    private List<int[]> viewGroups = List.of();
    /**
     * Client-only shadow of the 54 visible slots. Container sync writes here by local index
     * so a mismatched scrollRow cannot poke stacks into the wrong absolute inventory slots.
     */
    private final ItemStack[] clientView = new ItemStack[VISIBLE_SLOTS];
    private int filledSlots;
    private int totalItems;

    public MegaChestMenu(int containerId, Inventory playerInv, MegaChestBlockEntity blockEntity) {
        super(ModRegistries.MEGA_CHEST_MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.handler = blockEntity.getInventory();
        this.access = ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos());
        this.scrollRow = 0;
        Arrays.fill(clientView, ItemStack.EMPTY);

        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return scrollRow;
            }

            @Override
            public void set(int value) {
                scrollRow = Math.max(0, Math.min(value, maxScrollRow()));
                clearScrollingCaches();
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return filledSlots;
            }

            @Override
            public void set(int value) {
                filledSlots = Math.max(0, value);
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return totalItems;
            }

            @Override
            public void set(int value) {
                totalItems = Math.max(0, value);
            }
        });

        for (int row = 0; row < VISIBLE_ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                int local = row * COLUMNS + col;
                addSlot(new ScrollingSlot(this, local, 8 + col * 18, 18 + row * 18));
            }
        }

        addStandardInventorySlots(playerInv, 8, 140);
        rebuildView();
        recountTotals();
    }

    public static MegaChestMenu fromNetwork(int containerId, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        BlockEntity be = playerInv.player.level().getBlockEntity(pos);
        if (be instanceof MegaChestBlockEntity mega) {
            return new MegaChestMenu(containerId, playerInv, mega);
        }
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

    public boolean isClientSide() {
        return blockEntity.getLevel() != null && blockEntity.getLevel().isClientSide();
    }

    public ItemStack getClientView(int localIndex) {
        ItemStack stack = clientView[localIndex];
        return stack == null ? ItemStack.EMPTY : stack;
    }

    public void setClientView(int localIndex, ItemStack stack) {
        clientView[localIndex] = stack.isEmpty() ? ItemStack.EMPTY : stack;
    }

    public int getScrollRow() {
        return scrollRow;
    }

    public int getFilledSlots() {
        return filledSlots;
    }

    public int getTotalItems() {
        return totalItems;
    }

    public int getMaxItems() {
        return handler.size() * 64;
    }

    public int viewCapacity() {
        return getMaxItems();
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public void setSearchQuery(String query) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > 64) {
            normalized = normalized.substring(0, 64);
        }
        this.searchQuery = normalized;
        rebuildView();
        this.scrollRow = 0;
        clearScrollingCaches();
        broadcastChanges();
    }

    public int viewIndex(int localIndex) {
        int index = scrollRow * COLUMNS + localIndex;
        return index < viewGroups.size() ? index : -1;
    }

    public ItemStack getViewStack(int viewIndex) {
        if (viewIndex < 0 || viewIndex >= viewGroups.size()) {
            return ItemStack.EMPTY;
        }
        int[] group = viewGroups.get(viewIndex);
        ItemStack total = ItemStack.EMPTY;
        int count = 0;
        for (int slot : group) {
            ItemStack stack = ItemUtil.getStack(handler, slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (total.isEmpty()) {
                total = stack.copyWithCount(1);
            }
            count += stack.getCount();
        }
        return count <= 0 ? ItemStack.EMPTY : total.copyWithCount(count);
    }

    public void setViewStack(int viewIndex, ItemStack stack) {
        if (viewIndex < 0 || viewIndex >= viewGroups.size()) {
            return;
        }
        int[] group = viewGroups.get(viewIndex);
        if (stack.isEmpty()) {
            for (int slot : group) {
                handler.set(slot, ItemResource.EMPTY, 0);
            }
            return;
        }

        ItemResource resource = ItemResource.of(stack);
        if (!handler.isValid(group[0], resource)) {
            return;
        }

        for (int slot : group) {
            handler.set(slot, ItemResource.EMPTY, 0);
        }

        int remaining = stack.getCount();
        int maxStack = Math.max(1, stack.getMaxStackSize());
        for (int slot : group) {
            if (remaining <= 0) {
                break;
            }
            int put = Math.min(maxStack, remaining);
            handler.set(slot, resource, put);
            remaining -= put;
        }
        if (remaining > 0) {
            for (int i = 0; i < handler.size() && remaining > 0; i++) {
                if (!ItemUtil.getStack(handler, i).isEmpty()) {
                    continue;
                }
                int put = Math.min(maxStack, remaining);
                handler.set(i, resource, put);
                remaining -= put;
            }
        }
    }

    public boolean mayPlaceInView(int viewIndex, ItemStack stack) {
        if (viewIndex < 0 || viewIndex >= viewGroups.size() || stack.isEmpty()) {
            return false;
        }
        return handler.isValid(viewGroups.get(viewIndex)[0], ItemResource.of(stack));
    }

    public int maxScrollRow() {
        int rows = (int) Math.ceil(viewGroups.size() / (double) COLUMNS);
        return Math.max(0, rows - VISIBLE_ROWS);
    }

    public void setScrollRow(int row) {
        int clamped = Math.max(0, Math.min(row, maxScrollRow()));
        if (clamped == scrollRow) {
            return;
        }
        this.scrollRow = clamped;
        clearScrollingCaches();
        broadcastChanges();
    }

    private void clearScrollingCaches() {
        for (Slot slot : slots) {
            if (slot instanceof ScrollingSlot scrolling) {
                scrolling.clearCache();
            }
        }
    }

    private void recountTotals() {
        int filled = 0;
        int items = 0;
        for (int i = 0; i < handler.size(); i++) {
            ItemStack stack = ItemUtil.getStack(handler, i);
            if (!stack.isEmpty()) {
                filled++;
                items += stack.getCount();
            }
        }
        this.filledSlots = filled;
        this.totalItems = items;
    }

    private void rebuildView() {
        Map<String, List<Integer>> grouped = new LinkedHashMap<>();
        List<Integer> empties = new ArrayList<>();
        for (int i = 0; i < handler.size(); i++) {
            ItemStack stack = ItemUtil.getStack(handler, i);
            if (stack.isEmpty()) {
                empties.add(i);
                continue;
            }
            if (!searchQuery.isEmpty() && !matchesSearch(stack, searchQuery)) {
                continue;
            }
            String key = stack.typeHolder().getRegisteredName() + "|" + stack.getComponentsPatch().toString();
            grouped.computeIfAbsent(key, ignored -> new ArrayList<>()).add(i);
        }

        List<int[]> next = new ArrayList<>(grouped.size() + EMPTY_DEPOSIT_SLOTS);
        for (List<Integer> slots : grouped.values()) {
            next.add(slots.stream().mapToInt(Integer::intValue).toArray());
        }

        // Keep a page of empty slots available for depositing new item types.
        // Skip empties while searching so the view is only matches.
        if (searchQuery.isEmpty()) {
            int deposit = Math.min(EMPTY_DEPOSIT_SLOTS, empties.size());
            for (int i = 0; i < deposit; i++) {
                next.add(new int[] {empties.get(i)});
            }
        }

        viewGroups = List.copyOf(next);
        scrollRow = Math.min(scrollRow, maxScrollRow());
    }

    private static boolean matchesSearch(ItemStack stack, String query) {
        String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        if (name.contains(query)) {
            return true;
        }
        String id = stack.typeHolder().getRegisteredName().toLowerCase(Locale.ROOT);
        return id.contains(query);
    }

    @Override
    public void broadcastChanges() {
        if (!isClientSide()) {
            rebuildView();
            recountTotals();
        }
        super.broadcastChanges();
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

        Map<String, ItemStack> merged = new LinkedHashMap<>();
        for (ItemStack stack : stacks) {
            String key = stack.typeHolder().getRegisteredName() + "|" + stack.getComponentsPatch().toString();
            ItemStack existing = merged.get(key);
            if (existing == null) {
                merged.put(key, stack);
            } else if (ItemStack.isSameItemSameComponents(existing, stack)) {
                existing.grow(stack.getCount());
            } else {
                // Different components patch string collision — keep separate via leftovers path.
                merged.put(key + "#" + merged.size(), stack);
            }
        }

        List<ItemStack> finalStacks = new ArrayList<>();
        for (ItemStack stack : merged.values()) {
            int max = Math.max(1, stack.getMaxStackSize());
            int remaining = stack.getCount();
            ItemResource resource = ItemResource.of(stack);
            while (remaining > 0) {
                int put = Math.min(max, remaining);
                finalStacks.add(resource.toStack(put));
                remaining -= put;
            }
        }

        finalStacks.sort(Comparator.comparing((ItemStack s) -> s.typeHolder().getRegisteredName())
                .thenComparing(ItemStack::getCount, Comparator.reverseOrder()));

        for (int i = 0; i < finalStacks.size() && i < size; i++) {
            ItemStack stack = finalStacks.get(i);
            handler.set(i, ItemResource.of(stack), stack.getCount());
        }
        rebuildView();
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
            // Move at most one normal stack into the player inventory per shift-click.
            int max = Math.max(1, stack.getMaxStackSize());
            ItemStack moving = stack.copyWithCount(Math.min(max, stack.getCount()));
            if (!moveItemStackTo(moving, playerStart, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
            int moved = Math.min(max, stack.getCount()) - moving.getCount();
            stack.shrink(moved);
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            return result.copyWithCount(moved);
        }

        if (!moveItemStackIntoChest(stack)) {
            return ItemStack.EMPTY;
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
