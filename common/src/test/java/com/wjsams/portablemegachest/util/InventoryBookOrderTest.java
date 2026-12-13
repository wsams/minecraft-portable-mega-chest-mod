package com.wjsams.portablemegachest.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** Spec: mega-shulker-box.md — vacuum fill order main 9–35 then hotbar 0–8. */
class InventoryBookOrderTest {
    @Test
    void mainThenHotbarStartsAtNineThroughThirtyFiveThenHotbar() {
        int[] order = InventoryBookOrder.mainThenHotbar();
        assertEquals(InventoryBookOrder.MAIN_AND_HOTBAR_SIZE, order.length);
        assertEquals(9, order[0]);
        assertEquals(35, order[26]);
        assertEquals(0, order[27]);
        assertEquals(8, order[35]);
    }

    @Test
    void fullSequenceIsNineToThirtyFiveThenZeroToEight() {
        int[] expected = new int[36];
        int i = 0;
        for (int slot = 9; slot < 36; slot++) {
            expected[i++] = slot;
        }
        for (int slot = 0; slot < 9; slot++) {
            expected[i++] = slot;
        }
        assertArrayEquals(expected, InventoryBookOrder.mainThenHotbar());
    }

    @Test
    void sharedArrayIsSameInstanceAndCloneDiffers() {
        assertSame(InventoryBookOrder.mainThenHotbarShared(), InventoryBookOrder.mainThenHotbarShared());
        int[] clone = InventoryBookOrder.mainThenHotbar();
        clone[0] = -1;
        assertEquals(9, InventoryBookOrder.mainThenHotbarShared()[0]);
    }

    @Test
    void constantsMatchInventoryLayout() {
        assertEquals(9, InventoryBookOrder.HOTBAR_SIZE);
        assertEquals(36, InventoryBookOrder.MAIN_AND_HOTBAR_SIZE);
    }
}
