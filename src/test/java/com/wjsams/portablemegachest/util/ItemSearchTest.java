package com.wjsams.portablemegachest.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ItemSearchTest {
    @Test
    void normalizeQueryTrimsLowercasesAndCapsLength() {
        assertEquals("", ItemSearch.normalizeQuery(null));
        assertEquals("", ItemSearch.normalizeQuery("   "));
        assertEquals("oak plank", ItemSearch.normalizeQuery("  Oak Plank  "));
        assertEquals("a".repeat(64), ItemSearch.normalizeQuery("a".repeat(80)));
    }

    @Test
    void emptyQueryMatchesEverything() {
        assertTrue(ItemSearch.matches("Diamond", "minecraft:diamond", ""));
        assertTrue(ItemSearch.matches("Diamond", "minecraft:diamond", null));
    }

    @Test
    void matchesDisplayNameSubstringCaseInsensitive() {
        assertTrue(ItemSearch.matches("Block of Diamond", "minecraft:diamond_block", "diamond"));
        assertTrue(ItemSearch.matches("Block of Diamond", "minecraft:diamond_block", "BLOCK"));
        assertFalse(ItemSearch.matches("Iron Ingot", "minecraft:iron_ingot", "diamond"));
    }

    @Test
    void matchesRegistryIdWhenNameDoesNot() {
        assertTrue(ItemSearch.matches("Stone", "minecraft:cobblestone", "cobble"));
        assertTrue(ItemSearch.matches("Something", "portablemegachest:mega_chest", "mega_chest"));
        assertFalse(ItemSearch.matches("Stone", "minecraft:stone", "diamond"));
    }

    @Test
    void nullNameOrIdAreTreatedAsEmpty() {
        assertTrue(ItemSearch.matches(null, "minecraft:diamond", "diamond"));
        assertTrue(ItemSearch.matches("Diamond", null, "diam"));
        assertFalse(ItemSearch.matches(null, null, "diamond"));
    }
}
