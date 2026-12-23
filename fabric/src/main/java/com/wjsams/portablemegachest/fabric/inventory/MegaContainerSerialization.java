package com.wjsams.portablemegachest.fabric.inventory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.NonNullList;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Saves and loads Mega Chest / Mega Shulker Box inventories using an int slot index.
 * Vanilla {@link net.minecraft.world.ContainerHelper} uses {@link ExtraCodecs#UNSIGNED_BYTE},
 * which silently drops slots >= 256 (even Copper Mega Chests have 270 slots).
 * Reading the same {@code Items[]} key with an int {@code Slot} is backwards-compatible with
 * existing saves whose {@code Slot} tags were bytes 0..255.
 */
public final class MegaContainerSerialization {
    private static final Codec<ItemStackWithSlot> SLOTTED_ITEM_CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("Slot", 0).forGetter(ItemStackWithSlot::slot),
                    ItemStack.MAP_CODEC.forGetter(ItemStackWithSlot::stack)
            ).apply(instance, ItemStackWithSlot::new));

    private MegaContainerSerialization() {}

    public static void saveAllItems(ValueOutput output, NonNullList<ItemStack> items) {
        ValueOutput.TypedOutputList<ItemStackWithSlot> list = output.list("Items", SLOTTED_ITEM_CODEC);
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (!stack.isEmpty()) {
                list.add(new ItemStackWithSlot(i, stack));
            }
        }
    }

    public static void loadAllItems(ValueInput input, NonNullList<ItemStack> items) {
        for (ItemStackWithSlot entry : input.listOrEmpty("Items", SLOTTED_ITEM_CODEC)) {
            if (entry.isValidInContainer(items.size())) {
                items.set(entry.slot(), entry.stack());
            }
        }
    }
}
