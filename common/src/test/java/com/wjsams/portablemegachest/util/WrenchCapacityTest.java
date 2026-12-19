package com.wjsams.portablemegachest.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Spec: specs/mega-wrench.md — Fibonacci carry ladder scaled to maxNetworkSize (netherite = full cap). */
class WrenchCapacityTest {
    /** Netherite's chestEquivalent, the top of the ladder. */
    private static final int TOP = 130;

    @Test
    void defaultNetworkCapScalesToFibonacciLadder() {
        assertEquals(2, WrenchCapacity.limit(10, TOP, 32));
        assertEquals(5, WrenchCapacity.limit(20, TOP, 32));
        assertEquals(7, WrenchCapacity.limit(30, TOP, 32));
        assertEquals(12, WrenchCapacity.limit(50, TOP, 32));
        assertEquals(20, WrenchCapacity.limit(80, TOP, 32));
        assertEquals(32, WrenchCapacity.limit(130, TOP, 32));
    }

    @Test
    void topTierAlwaysCarriesTheFullCap() {
        assertEquals(64, WrenchCapacity.limit(130, TOP, 64));
        assertEquals(1, WrenchCapacity.limit(130, TOP, 1));
    }

    @Test
    void neverBelowOne() {
        assertEquals(1, WrenchCapacity.limit(10, TOP, 4));
    }
}
