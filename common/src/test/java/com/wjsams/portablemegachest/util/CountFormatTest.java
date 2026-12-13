package com.wjsams.portablemegachest.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Spec: gui-menus.md — compact fill-meter counts. */
class CountFormatTest {
    @Test
    void compactBoundaries() {
        assertEquals("0", CountFormat.compact(0));
        assertEquals("0", CountFormat.compact(-5));
        assertEquals("999", CountFormat.compact(999));
        assertEquals("1k", CountFormat.compact(1000));
        assertEquals("1.5k", CountFormat.compact(1500));
        assertEquals("9.9k", CountFormat.compact(9900));
        assertEquals("10k", CountFormat.compact(10_000));
        assertEquals("12k", CountFormat.compact(12_000));
        assertEquals("999k", CountFormat.compact(999_000));
        assertEquals("1M", CountFormat.compact(1_000_000));
        assertEquals("1.2M", CountFormat.compact(1_200_000));
    }

    @Test
    void ratioUsesCompactOnBothSides() {
        assertEquals("0/810", CountFormat.ratio(0, 810));
        assertEquals("1.5k/2.1k", CountFormat.ratio(1500, 2160));
        assertEquals("12k/3.5k", CountFormat.ratio(12_000, 3510));
    }
}
