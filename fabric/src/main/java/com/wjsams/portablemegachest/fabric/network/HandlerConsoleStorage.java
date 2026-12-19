package com.wjsams.portablemegachest.fabric.network;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;

import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.inventory.MegaInventory;
import com.wjsams.portablemegachest.network.ConsoleStorage;
import com.wjsams.portablemegachest.util.ItemSearch;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Console storage backed by a single {@link MegaInventory} (mega-ender). */
public final class HandlerConsoleStorage implements ConsoleStorage {
    private final MegaInventory inventory;
    private final IntSupplier contentRevision;
    private final int terminalCount;

    public HandlerConsoleStorage(MegaInventory inventory, IntSupplier contentRevision, int terminalCount) {
        this.inventory = inventory;
        this.contentRevision = contentRevision;
        this.terminalCount = Math.max(1, terminalCount);
    }

    @Override
    public int size() {
        return inventory.size();
    }

    @Override
    public void rebuildSlotMap() {}

    @Override
    public ItemStack getStack(int absolute) {
        if (absolute < 0 || absolute >= inventory.size()) return ItemStack.EMPTY;
        return inventory.getStack(absolute).copy();
    }

    @Override
    public void setStack(int absolute, ItemStack stack) {
        if (absolute < 0 || absolute >= inventory.size()) return;
        if (stack.isEmpty()) {
            inventory.setStack(absolute, ItemStack.EMPTY);
        } else if (inventory.isValid(absolute, stack)) {
            int max = Math.max(1, stack.getMaxStackSize());
            inventory.setStack(absolute, stack.copyWithCount(Math.min(max, stack.getCount())));
        }
    }

    @Override
    public boolean mayPlace(int absolute, ItemStack stack) {
        return absolute >= 0 && absolute < inventory.size() && inventory.isValid(absolute, stack);
    }

    @Override
    public ItemStack insert(ItemStack stack) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack remaining = stack.copy();
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < inventory.size() && !remaining.isEmpty(); i++) {
                ItemStack existing = inventory.getStack(i);
                if (pass == 0) {
                    if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, remaining)) continue;
                } else if (!existing.isEmpty()) {
                    continue;
                }
                if (!inventory.isValid(i, remaining)) continue;
                if (remaining.is(ModRegistries.MEGA_CHEST_ITEM)
                        || remaining.is(ModRegistries.MEGA_ENDER_CHEST_ITEM)
                        || remaining.is(ModRegistries.MEGA_SHULKER_BOX_ITEM)
                        || remaining.is(ModRegistries.MEGA_WRENCH_ITEM)) {
                    continue;
                }
                int max = remaining.getMaxStackSize();
                int canPlace = max - existing.getCount();
                if (canPlace <= 0) continue;
                int move = Math.min(canPlace, remaining.getCount());
                ItemStack placed = existing.isEmpty()
                        ? remaining.copyWithCount(move)
                        : existing.copyWithCount(existing.getCount() + move);
                inventory.setStack(i, placed);
                remaining.shrink(move);
            }
        }
        return remaining;
    }

    @Override
    public ItemStack extractMatching(ItemStack like, int amount) {
        if (like.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        ItemStack taken = ItemStack.EMPTY;
        int need = amount;
        for (int i = 0; i < inventory.size() && need > 0; i++) {
            ItemStack existing = inventory.getStack(i);
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, like)) continue;
            int move = Math.min(need, existing.getCount());
            if (taken.isEmpty()) {
                taken = existing.copyWithCount(move);
            } else {
                taken.grow(move);
            }
            int left = existing.getCount() - move;
            inventory.setStack(i, left <= 0 ? ItemStack.EMPTY : existing.copyWithCount(left));
            need -= move;
        }
        return taken;
    }

    @Override
    public int countMatching(ItemStack like) {
        if (like.isEmpty()) return 0;
        int total = 0;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, like)) total += stack.getCount();
        }
        return total;
    }

    @Override
    public int countMatching(Ingredient ingredient) {
        int total = 0;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (!stack.isEmpty() && ingredient.test(stack)) total += stack.getCount();
        }
        return total;
    }

    @Override
    public ItemStack extractMatching(Ingredient ingredient, int amount) {
        if (amount <= 0) return ItemStack.EMPTY;
        ItemStack taken = ItemStack.EMPTY;
        int need = amount;
        for (int i = 0; i < inventory.size() && need > 0; i++) {
            ItemStack existing = inventory.getStack(i);
            if (existing.isEmpty() || !ingredient.test(existing)) continue;
            int move = Math.min(need, existing.getCount());
            if (taken.isEmpty()) {
                taken = existing.copyWithCount(move);
            } else if (ItemStack.isSameItemSameComponents(taken, existing)) {
                taken.grow(move);
            } else {
                break;
            }
            int left = existing.getCount() - move;
            inventory.setStack(i, left <= 0 ? ItemStack.EMPTY : existing.copyWithCount(left));
            need -= move;
        }
        return taken;
    }

    @Override
    public int contentRevision() {
        return contentRevision.getAsInt();
    }

    @Override
    public List<ItemStack> craftingStock() {
        Map<Holder<Item>, Integer> counts = new LinkedHashMap<>();
        Map<Holder<Item>, ItemStack> sample = new HashMap<>();
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack s = inventory.getStack(i);
            if (s.isEmpty() || !Inventory.isUsableForCrafting(s)) continue;
            counts.merge(s.typeHolder(), s.getCount(), Integer::sum);
            sample.putIfAbsent(s.typeHolder(), s.copyWithCount(1));
        }
        List<ItemStack> stock = new ArrayList<>(counts.size());
        for (var entry : counts.entrySet()) {
            ItemStack s = sample.get(entry.getKey()).copy();
            s.setCount(entry.getValue());
            stock.add(s);
        }
        return stock;
    }

    @Override
    public int filledSlots() {
        int filled = 0;
        for (int i = 0; i < inventory.size(); i++) {
            if (!inventory.getStack(i).isEmpty()) filled++;
        }
        return filled;
    }

    @Override
    public int[] buildSortedView(String searchQuery) {
        List<Integer> nonEmpty = new ArrayList<>();
        List<Integer> empty = new ArrayList<>();
        String query = searchQuery == null ? "" : searchQuery;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty()) {
                if (query.isEmpty()) empty.add(i);
                continue;
            }
            if (!query.isEmpty() && !ItemSearch.matches(stack, query)) continue;
            nonEmpty.add(i);
        }
        nonEmpty.sort(Comparator
                .comparing((Integer i) -> inventory.getStack(i).typeHolder().getRegisteredName())
                .thenComparing(i -> inventory.getStack(i).getHoverName().getString())
                .thenComparing(i -> inventory.getStack(i).getCount(), Comparator.reverseOrder())
                .thenComparingInt(i -> i));
        List<Integer> view = new ArrayList<>(nonEmpty.size() + empty.size());
        view.addAll(nonEmpty);
        if (query.isEmpty()) view.addAll(empty);
        return view.stream().mapToInt(Integer::intValue).toArray();
    }

    @Override
    public int terminalCount() {
        return terminalCount;
    }
}
