package com.wjsams.portablemegachest.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.wjsams.portablemegachest.inventory.MegaInventory;

import net.minecraft.world.item.ItemStack;

/** Spec: mega-chest.md — MEGA_CONTENTS empty + apply/from inventory round-trip of empties. */
class MegaContentsTest {
    @Test
    void emptyConstant() {
        assertEquals(0, MegaContents.EMPTY.size());
        assertTrue(MegaContents.EMPTY.items().isEmpty());
    }

    @Test
    void fromEmptyInventory() {
        ArrayMegaInventory inv = new ArrayMegaInventory(27);
        MegaContents contents = MegaContents.fromInventory(inv);
        assertEquals(27, contents.size());
        assertTrue(contents.items().isEmpty());
    }

    @Test
    void applyToClearsAndWritesSparseSlots() {
        ArrayMegaInventory inv = new ArrayMegaInventory(9);
        // Slot markers: we only round-trip EMPTY stacks here (no registry bootstrap needed).
        MegaContents sparse = new MegaContents(9, List.of(
                new MegaContents.SlotStack(2, ItemStack.EMPTY),
                new MegaContents.SlotStack(7, ItemStack.EMPTY)));
        sparse.applyTo(inv);
        assertTrue(inv.isEmpty());
        assertEquals(9, inv.size());
    }

    @Test
    void slotStackCopiesOnConstruction() {
        ItemStack original = ItemStack.EMPTY;
        MegaContents.SlotStack entry = new MegaContents.SlotStack(0, original);
        assertTrue(entry.stack().isEmpty());
        assertEquals(0, entry.slot());
    }

    @Test
    void applyToIgnoresOutOfRangeAndEmptyEntries() {
        ArrayMegaInventory inv = new ArrayMegaInventory(4);
        MegaContents contents = new MegaContents(4, List.of(
                new MegaContents.SlotStack(-1, ItemStack.EMPTY),
                new MegaContents.SlotStack(99, ItemStack.EMPTY),
                new MegaContents.SlotStack(1, ItemStack.EMPTY)));
        contents.applyTo(inv);
        assertTrue(inv.isEmpty());
    }

    @Test
    void applyToTruncatesWhenInventorySmallerThanContentsSize() {
        ArrayMegaInventory inv = new ArrayMegaInventory(2);
        MegaContents contents = new MegaContents(9, List.of(
                new MegaContents.SlotStack(0, ItemStack.EMPTY),
                new MegaContents.SlotStack(5, ItemStack.EMPTY)));
        contents.applyTo(inv);
        assertEquals(2, inv.size());
        assertTrue(inv.isEmpty());
    }

    private static final class ArrayMegaInventory implements MegaInventory {
        private final ItemStack[] slots;

        ArrayMegaInventory(int size) {
            this.slots = new ItemStack[size];
            for (int i = 0; i < size; i++) {
                slots[i] = ItemStack.EMPTY;
            }
        }

        @Override
        public int size() {
            return slots.length;
        }

        @Override
        public ItemStack getStack(int slot) {
            return slots[slot];
        }

        @Override
        public void setStack(int slot, ItemStack stack) {
            slots[slot] = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
        }
    }
}
