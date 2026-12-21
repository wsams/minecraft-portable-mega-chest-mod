package com.wjsams.portablemegachest.fabric.network;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.fabric.blockentity.MegaStorageBlockEntity;
import com.wjsams.portablemegachest.furnace.FurnaceNetworkStorage;
import com.wjsams.portablemegachest.network.ConsoleStorage;
import com.wjsams.portablemegachest.util.ItemSearch;

import net.minecraft.core.Holder;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public final class NetworkInventory implements ConsoleStorage, FurnaceNetworkStorage {
    public record SlotRef(MegaStorageBlockEntity chest, int localSlot) {}

    private final MegaChestNetwork network;
    private final List<SlotRef> slots = new ArrayList<>();

    public NetworkInventory(MegaChestNetwork network) {
        this.network = network;
        rebuildSlotMap();
    }

    @Override
    public void rebuildSlotMap() {
        slots.clear();
        for (MegaStorageBlockEntity chest : network.chests()) {
            int size = chest.getContainer().getContainerSize();
            for (int i = 0; i < size; i++) {
                slots.add(new SlotRef(chest, i));
            }
        }
    }

    @Override
    public int size() { return slots.size(); }

    private SlotRef ref(int absolute) {
        if (absolute < 0 || absolute >= slots.size()) return null;
        return slots.get(absolute);
    }

    @Override
    public ItemStack getStack(int absolute) {
        SlotRef ref = ref(absolute);
        if (ref == null) return ItemStack.EMPTY;
        return ref.chest.getContainer().getItem(ref.localSlot).copy();
    }

    @Override
    public void setStack(int absolute, ItemStack stack) {
        SlotRef ref = ref(absolute);
        if (ref == null) return;
        Container c = ref.chest.getContainer();
        if (stack.isEmpty()) {
            c.setItem(ref.localSlot, ItemStack.EMPTY);
        } else if (c.canPlaceItem(ref.localSlot, stack)) {
            int max = Math.max(1, stack.getMaxStackSize());
            c.setItem(ref.localSlot, stack.copyWithCount(Math.min(max, stack.getCount())));
        }
        ref.chest.setChanged();
    }

    @Override
    public boolean mayPlace(int absolute, ItemStack stack) {
        SlotRef ref = ref(absolute);
        if (ref == null) return false;
        return ref.chest.getContainer().canPlaceItem(ref.localSlot, stack);
    }

    @Override
    public ItemStack insert(ItemStack stack) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack remaining = stack.copy();
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < slots.size() && !remaining.isEmpty(); i++) {
                SlotRef ref = slots.get(i);
                Container c = ref.chest.getContainer();
                ItemStack existing = c.getItem(ref.localSlot);
                if (pass == 0) {
                    if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, remaining)) continue;
                } else if (!existing.isEmpty()) continue;
                if (!c.canPlaceItem(ref.localSlot, remaining)) continue;
                if (remaining.is(ModRegistries.MEGA_CHEST_ITEM) || remaining.is(ModRegistries.MEGA_WRENCH_ITEM)
                        || remaining.is(ModRegistries.MEGA_FURNACE_ITEM)) continue;
                int max = remaining.getMaxStackSize();
                int canPlace = max - existing.getCount();
                if (canPlace <= 0) continue;
                int move = Math.min(canPlace, remaining.getCount());
                ItemStack placed = existing.isEmpty()
                        ? remaining.copyWithCount(move)
                        : existing.copyWithCount(existing.getCount() + move);
                c.setItem(ref.localSlot, placed);
                ref.chest.setChanged();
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
        for (int i = 0; i < slots.size() && need > 0; i++) {
            SlotRef ref = slots.get(i);
            ItemStack existing = ref.chest.getContainer().getItem(ref.localSlot);
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, like)) continue;
            int move = Math.min(need, existing.getCount());
            if (taken.isEmpty()) {
                taken = existing.copyWithCount(move);
            } else {
                taken.grow(move);
            }
            int left = existing.getCount() - move;
            ref.chest.getContainer().setItem(ref.localSlot, left <= 0 ? ItemStack.EMPTY : existing.copyWithCount(left));
            ref.chest.setChanged();
            need -= move;
        }
        return taken;
    }

    @Override
    public int countMatching(ItemStack like) {
        if (like.isEmpty()) return 0;
        int total = 0;
        for (int i = 0; i < slots.size(); i++) {
            ItemStack s = getStack(i);
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, like)) total += s.getCount();
        }
        return total;
    }

    @Override
    public int countMatching(Ingredient ingredient) {
        int total = 0;
        for (int i = 0; i < slots.size(); i++) {
            ItemStack s = getStack(i);
            if (!s.isEmpty() && ingredient.test(s)) total += s.getCount();
        }
        return total;
    }

    @Override
    public ItemStack extractMatching(Ingredient ingredient, int amount) {
        if (amount <= 0) return ItemStack.EMPTY;
        ItemStack taken = ItemStack.EMPTY;
        int need = amount;
        for (int i = 0; i < slots.size() && need > 0; i++) {
            SlotRef ref = slots.get(i);
            ItemStack existing = ref.chest.getContainer().getItem(ref.localSlot);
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
            ref.chest.getContainer().setItem(ref.localSlot, left <= 0 ? ItemStack.EMPTY : existing.copyWithCount(left));
            ref.chest.setChanged();
            need -= move;
        }
        return taken;
    }

    @Override
    public int contentRevision() {
        int revision = 0;
        for (MegaStorageBlockEntity chest : network.chests()) revision += chest.contentRevision();
        return revision;
    }

    @Override
    public List<ItemStack> craftingStock() {
        Map<Holder<Item>, Integer> counts = new LinkedHashMap<>();
        Map<Holder<Item>, ItemStack> sample = new HashMap<>();
        for (MegaStorageBlockEntity chest : network.chests()) {
            Container c = chest.getContainer();
            for (int i = 0; i < c.getContainerSize(); i++) {
                ItemStack s = c.getItem(i);
                if (s.isEmpty()) continue;
                if (!Inventory.isUsableForCrafting(s)) continue;
                counts.merge(s.typeHolder(), s.getCount(), Integer::sum);
                sample.putIfAbsent(s.typeHolder(), s.copyWithCount(1));
            }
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
        for (int i = 0; i < slots.size(); i++) {
            if (!getStack(i).isEmpty()) filled++;
        }
        return filled;
    }

    @Override
    public int terminalCount() { return network.chestCount(); }

    @Override
    public int[] buildSortedView(String searchQuery) {
        List<Integer> nonEmpty = new ArrayList<>();
        List<Integer> empty = new ArrayList<>();
        String query = searchQuery == null ? "" : searchQuery;
        for (int i = 0; i < slots.size(); i++) {
            ItemStack s = getStack(i);
            if (s.isEmpty()) {
                if (query.isEmpty()) empty.add(i);
                continue;
            }
            if (!query.isEmpty() && !ItemSearch.matches(s, query)) continue;
            nonEmpty.add(i);
        }
        nonEmpty.sort(Comparator
                .comparing((Integer i) -> getStack(i).typeHolder().getRegisteredName())
                .thenComparing(i -> getStack(i).getHoverName().getString())
                .thenComparing(i -> getStack(i).getCount(), Comparator.reverseOrder())
                .thenComparingInt(i -> i));
        List<Integer> view = new ArrayList<>(nonEmpty.size() + empty.size());
        view.addAll(nonEmpty);
        if (query.isEmpty()) view.addAll(empty);
        return view.stream().mapToInt(Integer::intValue).toArray();
    }
}
