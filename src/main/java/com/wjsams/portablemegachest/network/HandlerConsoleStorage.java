package com.wjsams.portablemegachest.network;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntSupplier;

import com.wjsams.portablemegachest.ModRegistries;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;

/**
 * Console storage backed by a single {@link ItemStacksResourceHandler} (mega-ender inventory).
 */
public final class HandlerConsoleStorage implements ConsoleStorage {
    private final ItemStacksResourceHandler handler;
    private final IntSupplier contentRevision;
    private final int terminalCount;

    public HandlerConsoleStorage(ItemStacksResourceHandler handler, IntSupplier contentRevision, int terminalCount) {
        this.handler = handler;
        this.contentRevision = contentRevision;
        this.terminalCount = Math.max(1, terminalCount);
    }

    @Override
    public int size() {
        return handler.size();
    }

    @Override
    public void rebuildSlotMap() {
        // Single handler — nothing to rebuild.
    }

    @Override
    public ItemStack getStack(int absolute) {
        if (absolute < 0 || absolute >= handler.size()) {
            return ItemStack.EMPTY;
        }
        return ItemUtil.getStack(handler, absolute).copy();
    }

    @Override
    public void setStack(int absolute, ItemStack stack) {
        if (absolute < 0 || absolute >= handler.size()) {
            return;
        }
        if (stack.isEmpty()) {
            handler.set(absolute, ItemResource.EMPTY, 0);
        } else if (handler.isValid(absolute, ItemResource.of(stack))) {
            int max = Math.max(1, stack.getMaxStackSize());
            handler.set(absolute, ItemResource.of(stack), Math.min(max, stack.getCount()));
        }
    }

    @Override
    public boolean mayPlace(int absolute, ItemStack stack) {
        return absolute >= 0
                && absolute < handler.size()
                && handler.isValid(absolute, ItemResource.of(stack));
    }

    @Override
    public ItemStack insert(ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = stack.copy();
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < handler.size() && !remaining.isEmpty(); i++) {
                ItemStack existing = ItemUtil.getStack(handler, i);
                if (pass == 0) {
                    if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, remaining)) {
                        continue;
                    }
                } else if (!existing.isEmpty()) {
                    continue;
                }
                if (!handler.isValid(i, ItemResource.of(remaining))) {
                    continue;
                }
                if (remaining.is(ModRegistries.MEGA_CHEST_ITEM.get())
                        || remaining.is(ModRegistries.MEGA_ENDER_CHEST_ITEM.get())
                        || remaining.is(ModRegistries.MEGA_SHULKER_BOX_ITEM.get())) {
                    continue;
                }
                int max = Math.min(remaining.getMaxStackSize(),
                        (int) handler.getCapacityAsLong(i, ItemResource.of(remaining)));
                int canPlace = max - existing.getCount();
                if (canPlace <= 0) {
                    continue;
                }
                int move = Math.min(canPlace, remaining.getCount());
                ItemStack placed = existing.isEmpty()
                        ? remaining.copyWithCount(move)
                        : existing.copyWithCount(existing.getCount() + move);
                handler.set(i, ItemResource.of(placed), placed.getCount());
                remaining.shrink(move);
            }
        }
        return remaining;
    }

    @Override
    public ItemStack extractMatching(ItemStack like, int amount) {
        if (like.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = ItemStack.EMPTY;
        int need = amount;
        for (int i = 0; i < handler.size() && need > 0; i++) {
            ItemStack existing = ItemUtil.getStack(handler, i);
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, like)) {
                continue;
            }
            int move = Math.min(need, existing.getCount());
            if (taken.isEmpty()) {
                taken = existing.copyWithCount(move);
            } else {
                taken.grow(move);
            }
            int left = existing.getCount() - move;
            if (left <= 0) {
                handler.set(i, ItemResource.EMPTY, 0);
            } else {
                handler.set(i, ItemResource.of(existing), left);
            }
            need -= move;
        }
        return taken;
    }

    @Override
    public int countMatching(ItemStack like) {
        if (like.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (int i = 0; i < handler.size(); i++) {
            ItemStack stack = ItemUtil.getStack(handler, i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, like)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    @Override
    public int countMatching(Ingredient ingredient) {
        int total = 0;
        for (int i = 0; i < handler.size(); i++) {
            ItemStack stack = ItemUtil.getStack(handler, i);
            if (!stack.isEmpty() && ingredient.test(stack)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    @Override
    public ItemStack extractMatching(Ingredient ingredient, int amount) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = ItemStack.EMPTY;
        int need = amount;
        for (int i = 0; i < handler.size() && need > 0; i++) {
            ItemStack existing = ItemUtil.getStack(handler, i);
            if (existing.isEmpty() || !ingredient.test(existing)) {
                continue;
            }
            int move = Math.min(need, existing.getCount());
            if (taken.isEmpty()) {
                taken = existing.copyWithCount(move);
            } else if (ItemStack.isSameItemSameComponents(taken, existing)) {
                taken.grow(move);
            } else {
                break;
            }
            int left = existing.getCount() - move;
            if (left <= 0) {
                handler.set(i, ItemResource.EMPTY, 0);
            } else {
                handler.set(i, ItemResource.of(existing), left);
            }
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
        for (int i = 0; i < handler.size(); i++) {
            ItemResource resource = handler.getResource(i);
            if (resource.isEmpty()) {
                continue;
            }
            int amount = handler.getAmountAsInt(i);
            if (amount <= 0) {
                continue;
            }
            ItemStack probe = resource.toStack(1);
            if (!Inventory.isUsableForCrafting(probe)) {
                continue;
            }
            counts.merge(resource.typeHolder(), amount, Integer::sum);
            sample.putIfAbsent(resource.typeHolder(), probe);
        }
        List<ItemStack> stock = new ArrayList<>(counts.size());
        for (Map.Entry<Holder<Item>, Integer> entry : counts.entrySet()) {
            ItemStack stack = sample.get(entry.getKey()).copy();
            stack.setCount(entry.getValue());
            stock.add(stack);
        }
        return stock;
    }

    @Override
    public int filledSlots() {
        int filled = 0;
        for (int i = 0; i < handler.size(); i++) {
            if (!ItemUtil.getStack(handler, i).isEmpty()) {
                filled++;
            }
        }
        return filled;
    }

    @Override
    public int[] buildSortedView(String searchQuery) {
        List<Integer> nonEmpty = new ArrayList<>();
        List<Integer> empty = new ArrayList<>();
        String query = searchQuery == null ? "" : searchQuery;
        for (int i = 0; i < handler.size(); i++) {
            ItemStack stack = ItemUtil.getStack(handler, i);
            if (stack.isEmpty()) {
                if (query.isEmpty()) {
                    empty.add(i);
                }
                continue;
            }
            if (!query.isEmpty() && !matchesSearch(stack, query)) {
                continue;
            }
            nonEmpty.add(i);
        }
        nonEmpty.sort(Comparator
                .comparing((Integer i) -> ItemUtil.getStack(handler, i).typeHolder().getRegisteredName())
                .thenComparing(i -> ItemUtil.getStack(handler, i).getHoverName().getString())
                .thenComparing(i -> ItemUtil.getStack(handler, i).getCount(), Comparator.reverseOrder())
                .thenComparingInt(i -> i));
        List<Integer> view = new ArrayList<>(nonEmpty.size() + empty.size());
        view.addAll(nonEmpty);
        if (query.isEmpty()) {
            view.addAll(empty);
        }
        return view.stream().mapToInt(Integer::intValue).toArray();
    }

    @Override
    public int terminalCount() {
        return terminalCount;
    }

    private static boolean matchesSearch(ItemStack stack, String query) {
        String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        if (name.contains(query)) {
            return true;
        }
        return stack.typeHolder().getRegisteredName().toLowerCase(Locale.ROOT).contains(query);
    }
}
