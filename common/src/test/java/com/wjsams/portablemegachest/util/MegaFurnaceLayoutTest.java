package com.wjsams.portablemegachest.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.wjsams.portablemegachest.furnace.MegaFurnaceLayout;

import org.junit.jupiter.api.Test;

/** Spec: specs/mega-furnace.md — Fibonacci lane ladder and fixed slot layout. */
class MegaFurnaceLayoutTest {
    @Test
    void tiersFollowTheFibonacciLadder() {
        assertEquals(1, MegaFurnaceLayout.lanesFor(10));
        assertEquals(2, MegaFurnaceLayout.lanesFor(20));
        assertEquals(3, MegaFurnaceLayout.lanesFor(30));
        assertEquals(5, MegaFurnaceLayout.lanesFor(50));
        assertEquals(8, MegaFurnaceLayout.lanesFor(80));
        assertEquals(13, MegaFurnaceLayout.lanesFor(130));
    }

    @Test
    void lanesStayWithinTheReservedSlots() {
        assertEquals(1, MegaFurnaceLayout.lanesFor(0));
        assertEquals(MegaFurnaceLayout.MAX_LANES, MegaFurnaceLayout.lanesFor(1000));
    }

    @Test
    void slotRangesDoNotOverlap() {
        assertEquals(13, MegaFurnaceLayout.SLOT_FUEL);
        assertEquals(14, MegaFurnaceLayout.SLOT_OUTPUT_START);
        assertEquals(23, MegaFurnaceLayout.SLOT_FILTER);
        assertEquals(24, MegaFurnaceLayout.CONTAINER_SIZE);
        assertTrue(MegaFurnaceLayout.isInputSlot(12));
        assertFalse(MegaFurnaceLayout.isInputSlot(MegaFurnaceLayout.SLOT_FUEL));
        assertTrue(MegaFurnaceLayout.isOutputSlot(22));
        assertFalse(MegaFurnaceLayout.isOutputSlot(MegaFurnaceLayout.SLOT_FILTER));
    }
}
