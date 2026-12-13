package com.wjsams.portablemegachest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Spec: product-overview.md — mod identity. */
class ConstantsTest {
    @Test
    void modIdAndName() {
        assertEquals("portablemegachest", Constants.MOD_ID);
        assertEquals("Portable Mega Chest", Constants.MOD_NAME);
    }
}
