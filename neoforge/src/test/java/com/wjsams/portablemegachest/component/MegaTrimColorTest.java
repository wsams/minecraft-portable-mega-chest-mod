package com.wjsams.portablemegachest.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

/** Spec: mega-shulker-box.md / recipes-dyeing.md — trim RGB component. */
class MegaTrimColorTest {
    @Test
    void storesRgb() {
        MegaTrimColor color = new MegaTrimColor(0xFF112233);
        assertEquals(0xFF112233, color.rgb());
    }

    @Test
    void equalityByRgb() {
        assertEquals(new MegaTrimColor(0xAABBCC), new MegaTrimColor(0xAABBCC));
        assertNotEquals(new MegaTrimColor(1), new MegaTrimColor(2));
    }
}
