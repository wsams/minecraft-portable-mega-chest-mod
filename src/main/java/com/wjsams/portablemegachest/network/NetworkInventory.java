package com.wjsams.portablemegachest.network;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.blockentity.MegaStorageBlockEntity;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;

/**
 * Flat view over all Mega Chests in a {@link MegaChestNetwork}.
 * Absolute index walks chests in BlockPos order, local slots 0..size-1 each.
 */
public final class NetworkInventory implements ConsoleStorage {
    public record SlotRef(MegaStorageBlockEntity chest, int localSlot) {}

    private final MegaChestNetwork network;
    private final List<SlotRef> slots = new ArrayList<>();

    public NetworkInventory(MegaChestNetwork network) {
        this.network = network;
        rebuildSlotMap();
    }

    public MegaChestNetwork network() {
        return network;
    }

    public void rebuildSlotMap() {
        slots.clear();
        for (MegaStorageBlockEntity chest : network.chests()) {
            int size = chest.getInventory().size();
            for (int i = 0; i < size; i++) {
                slots.add(new SlotRef(chest, i));
            }
        }
    }

    public int size() {
        return slots.size();
    }

    public SlotRef ref(int absolute) {
        if (absolute < 0 || absolute >= slots.size()) {
            return null;
        }
        return slots.get(absolute);
    }

    public ItemStack getStack(int absolute) {
        SlotRef ref = ref(absolute);
        if (ref == null) {
            return ItemStack.EMPTY;
        }
        return ItemUtil.getStack(ref.chest.getInventory(), ref.localSlot).copy();
    }

    public void setStack(int absolute, ItemStack stack) {
        SlotRef ref = ref(absolute);
        if (ref == null) {
            return;
        }
        ItemStacksResourceHandler handler = ref.chest.getInventory();
        if (stack.isEmpty()) {
            handler.set(ref.localSlot, ItemResource.EMPTY, 0);
        } else if (handler.isValid(ref.localSlot, ItemResource.of(stack))) {
            int max = Math.max(1, stack.getMaxStackSize());
            handler.set(ref.localSlot, ItemResource.of(stack), Math.min(max, stack.getCount()));
        }
        ref.chest.setChanged();
    }

    public boolean mayPlace(int absolute, ItemStack stack) {
        SlotRef ref = ref(absolute);
        if (ref == null) {
            return false;
        }
        return ref.chest.getInventory().isValid(ref.localSlot, ItemResource.of(stack));
    }

    /** Insert using fill-order (chest order, merge then empty). Returns leftover. */
    public ItemStack insert(ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = stack.copy();
        // Pass 0: merge; pass 1: empty slots.
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < slots.size() && !remaining.isEmpty(); i++) {
                SlotRef ref = slots.get(i);
                ItemStacksResourceHandler handler = ref.chest.getInventory();
                ItemStack existing = ItemUtil.getStack(handler, ref.localSlot);
                if (pass == 0) {
                    if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, remaining)) {
                        continue;
                    }
                } else if (!existing.isEmpty()) {
                    continue;
                }
                if (!handler.isValid(ref.localSlot, ItemResource.of(remaining))) {
                    continue;
                }
                if (remaining.is(ModRegistries.MEGA_CHEST_ITEM.get())
                        || remaining.is(ModRegistries.MEGA_ENDER_CHEST_ITEM.get())
                        || remaining.is(ModRegistries.MEGA_SHULKER_BOX_ITEM.get())) {
                    continue;
                }
                int max = Math.min(remaining.getMaxStackSize(),
                        (int) handler.getCapacityAsLong(ref.localSlot, ItemResource.of(remaining)));
                int canPlace = max - existing.getCount();
                if (canPlace <= 0) {
                    continue;
                }
                int move = Math.min(canPlace, remaining.getCount());
                ItemStack placed = existing.isEmpty()
                        ? remaining.copyWithCount(move)
                        : existing.copyWithCount(existing.getCount() + move);
                handler.set(ref.localSlot, ItemResource.of(placed), placed.getCount());
                ref.chest.setChanged();
                remaining.shrink(move);
            }
        }
        return remaining;
    }

    /**
     * Extract up to {@code amount} matching {@code like} (same item+components) from the network.
     * Player-inventory-first is the caller's responsibility.
     */
    public ItemStack extractMatching(ItemStack like, int amount) {
        if (like.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = ItemStack.EMPTY;
        int need = amount;
        for (int i = 0; i < slots.size() && need > 0; i++) {
            SlotRef ref = slots.get(i);
            ItemStacksResourceHandler handler = ref.chest.getInventory();
            ItemStack existing = ItemUtil.getStack(handler, ref.localSlot);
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
                handler.set(ref.localSlot, ItemResource.EMPTY, 0);
            } else {
                handler.set(ref.localSlot, ItemResource.of(existing), left);
            }
            ref.chest.setChanged();
            need -= move;
        }
        return taken;
    }

    public int countMatching(ItemStack like) {
        if (like.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (int i = 0; i < slots.size(); i++) {
            ItemStack stack = getStack(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, like)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public int countMatching(Ingredient ingredient) {
        int total = 0;
        for (int i = 0; i < slots.size(); i++) {
            ItemStack stack = getStack(i);
            if (!stack.isEmpty() && ingredient.test(stack)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /** Extract up to {@code amount} of any stack matching {@code ingredient}. */
    public ItemStack extractMatching(Ingredient ingredient, int amount) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = ItemStack.EMPTY;
        int need = amount;
        for (int i = 0; i < slots.size() && need > 0; i++) {
            SlotRef ref = slots.get(i);
            ItemStacksResourceHandler handler = ref.chest.getInventory();
            ItemStack existing = ItemUtil.getStack(handler, ref.localSlot);
            if (existing.isEmpty() || !ingredient.test(existing)) {
                continue;
            }
            int move = Math.min(need, existing.getCount());
            if (taken.isEmpty()) {
                taken = existing.copyWithCount(move);
            } else if (ItemStack.isSameItemSameComponents(taken, existing)) {
                taken.grow(move);
            } else {
                // Already collecting a different match; stop so caller gets one item type.
                break;
            }
            int left = existing.getCount() - move;
            if (left <= 0) {
                handler.set(ref.localSlot, ItemResource.EMPTY, 0);
            } else {
                handler.set(ref.localSlot, ItemResource.of(existing), left);
            }
            ref.chest.setChanged();
            need -= move;
        }
        return taken;
    }

    /** Sum of per-chest content revisions. Changes when any member slot changes. */
    public int contentRevision() {
        int revision = 0;
        for (MegaStorageBlockEntity chest : network.chests()) {
            revision += chest.contentRevision();
        }
        return revision;
    }

    /**
     * One stack per item type that can be used for crafting, with the real total count
     * (which may be above the normal stack limit). Damaged, enchanted, and renamed stacks are skipped,
     * matching a vanilla crafting table.
     */
    public List<ItemStack> craftingStock() {
        Map<Holder<Item>, Integer> counts = new LinkedHashMap<>();
        Map<Holder<Item>, ItemStack> sample = new HashMap<>();
        for (MegaStorageBlockEntity chest : network.chests()) {
            ItemStacksResourceHandler handler = chest.getInventory();
            int size = handler.size();
            for (int i = 0; i < size; i++) {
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
        for (int i = 0; i < slots.size(); i++) {
            if (!getStack(i).isEmpty()) {
                filled++;
            }
        }
        return filled;
    }

    @Override
    public int terminalCount() {
        return network.chestCount();
    }

    /**
     * Build view indices: non-empty slots sorted by name/count, then empty slots in fill order
     * (for depositing). Optional search filter on non-empty only.
     */
    public int[] buildSortedView(String searchQuery) {
        List<Integer> nonEmpty = new ArrayList<>();
        List<Integer> empty = new ArrayList<>();
        String query = searchQuery == null ? "" : searchQuery;
        for (int i = 0; i < slots.size(); i++) {
            ItemStack stack = getStack(i);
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
                .comparing((Integer i) -> getStack(i).typeHolder().getRegisteredName())
                .thenComparing(i -> getStack(i).getHoverName().getString())
                .thenComparing(i -> getStack(i).getCount(), Comparator.reverseOrder())
                .thenComparingInt(i -> i));
        List<Integer> view = new ArrayList<>(nonEmpty.size() + empty.size());
        view.addAll(nonEmpty);
        if (query.isEmpty()) {
            view.addAll(empty);
        }
        return view.stream().mapToInt(Integer::intValue).toArray();
    }

    private static boolean matchesSearch(ItemStack stack, String query) {
        String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        if (name.contains(query)) {
            return true;
        }
        return stack.typeHolder().getRegisteredName().toLowerCase(Locale.ROOT).contains(query);
    }
}
