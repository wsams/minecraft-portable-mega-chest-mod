package com.wjsams.portablemegachest.component;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Items a Portable Mega Furnace pulls from its storage network, one per ghost slot.
 * Matching is by exact item (components ignored). An empty filter pulls nothing.
 */
public record SmeltingFilter(List<Entry> entries) {
    public static final int SIZE = 9;

    public record Entry(int slot, Holder<Item> item) {}

    public static final SmeltingFilter EMPTY = new SmeltingFilter(List.of());

    private static final Codec<Entry> ENTRY_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, SIZE - 1).fieldOf("slot").forGetter(Entry::slot),
            Item.CODEC.fieldOf("item").forGetter(Entry::item)
    ).apply(instance, Entry::new));

    public static final Codec<SmeltingFilter> CODEC =
            ENTRY_CODEC.listOf(0, SIZE).xmap(SmeltingFilter::new, SmeltingFilter::entries);

    private static final StreamCodec<RegistryFriendlyByteBuf, Entry> ENTRY_STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Entry::slot,
            Item.STREAM_CODEC, Entry::item,
            Entry::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, SmeltingFilter> STREAM_CODEC =
            ENTRY_STREAM_CODEC.apply(ByteBufCodecs.list(SIZE)).map(SmeltingFilter::new, SmeltingFilter::entries);

    public SmeltingFilter {
        entries = List.copyOf(entries);
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    /** Ghost-slot contents, {@link #SIZE} long; empty stacks for unset slots. */
    public List<ItemStack> toStacks() {
        List<ItemStack> stacks = new ArrayList<>(SIZE);
        for (int i = 0; i < SIZE; i++) {
            stacks.add(ItemStack.EMPTY);
        }
        for (Entry entry : entries) {
            if (entry.slot() >= 0 && entry.slot() < SIZE) {
                stacks.set(entry.slot(), new ItemStack(entry.item()));
            }
        }
        return stacks;
    }

    public static SmeltingFilter fromStacks(List<ItemStack> stacks) {
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < Math.min(SIZE, stacks.size()); i++) {
            ItemStack stack = stacks.get(i);
            if (!stack.isEmpty()) {
                entries.add(new Entry(i, stack.typeHolder()));
            }
        }
        return entries.isEmpty() ? EMPTY : new SmeltingFilter(entries);
    }

    /** Filter items in ghost-slot order, without duplicates. */
    public List<Item> items() {
        List<Item> items = new ArrayList<>(entries.size());
        entries.stream()
                .sorted((a, b) -> Integer.compare(a.slot(), b.slot()))
                .forEach(entry -> {
                    Item item = entry.item().value();
                    if (!items.contains(item)) {
                        items.add(item);
                    }
                });
        return items;
    }
}
