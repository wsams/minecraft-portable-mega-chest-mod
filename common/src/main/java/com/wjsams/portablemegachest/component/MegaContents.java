package com.wjsams.portablemegachest.component;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wjsams.portablemegachest.inventory.MegaInventory;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

public record MegaContents(int size, List<SlotStack> items) {
    public static final MegaContents EMPTY = new MegaContents(0, List.of());

    public static final Codec<SlotStack> SLOT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("slot").forGetter(SlotStack::slot),
            ItemStack.CODEC.fieldOf("item").forGetter(SlotStack::stack)
    ).apply(instance, SlotStack::new));

    public static final Codec<MegaContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("size").forGetter(MegaContents::size),
            SLOT_CODEC.listOf().fieldOf("items").forGetter(MegaContents::items)
    ).apply(instance, MegaContents::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SlotStack> SLOT_STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SlotStack::slot,
            ItemStack.STREAM_CODEC, SlotStack::stack,
            SlotStack::new
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, MegaContents> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MegaContents::size,
            SLOT_STREAM_CODEC.apply(ByteBufCodecs.list()), MegaContents::items,
            MegaContents::new
    );

    public record SlotStack(int slot, ItemStack stack) {
        public SlotStack {
            stack = stack.copy();
        }
    }

    public static MegaContents fromInventory(MegaInventory inventory) {
        List<SlotStack> items = new ArrayList<>();
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (!stack.isEmpty()) {
                items.add(new SlotStack(i, stack));
            }
        }
        return new MegaContents(inventory.size(), List.copyOf(items));
    }

    public void applyTo(MegaInventory inventory) {
        int limit = Math.min(size, inventory.size());
        inventory.clear();
        for (SlotStack entry : items) {
            if (entry.slot() >= 0 && entry.slot() < limit && !entry.stack().isEmpty()) {
                inventory.setStack(entry.slot(), entry.stack().copy());
            }
        }
    }
}
