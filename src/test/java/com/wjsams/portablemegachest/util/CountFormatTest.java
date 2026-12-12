package com.wjsams.portablemegachest.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CountFormatTest {
    @Test
    void compactFormatsSmallAndLargeCounts() {
        assertEquals("0", CountFormat.compact(-5));
        assertEquals("999", CountFormat.compact(999));
        assertEquals("1k", CountFormat.compact(1000));
        assertEquals("1.5k", CountFormat.compact(1500));
        assertEquals("12k", CountFormat.compact(12_000));
        assertEquals("1M", CountFormat.compact(1_000_000));
        assertEquals("1.2M", CountFormat.compact(1_200_000));
    }

    @Test
    void ratioJoinsCompactCounts() {
        assertEquals("12/54", CountFormat.ratio(12, 54));
        assertEquals("1.5k/2.1k", CountFormat.ratio(1500, 2100));
    }
}
