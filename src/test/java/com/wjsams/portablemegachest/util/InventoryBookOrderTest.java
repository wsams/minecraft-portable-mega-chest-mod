package com.wjsams.portablemegachest.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class InventoryBookOrderTest {
    @Test
    void mainThenHotbarReadsLikeABookThenHotbar() {
        int[] order = InventoryBookOrder.mainThenHotbar();
        assertEquals(36, order.length);
        assertEquals(9, order[0]);
        assertEquals(17, order[8]);
        assertEquals(18, order[9]);
        assertEquals(35, order[26]);
        assertEquals(0, order[27]);
        assertEquals(8, order[35]);

        int[] expected = new int[36];
        int i = 0;
        for (int slot = 9; slot < 36; slot++) {
            expected[i++] = slot;
        }
        for (int slot = 0; slot < 9; slot++) {
            expected[i++] = slot;
        }
        assertArrayEquals(expected, order);
    }
}
