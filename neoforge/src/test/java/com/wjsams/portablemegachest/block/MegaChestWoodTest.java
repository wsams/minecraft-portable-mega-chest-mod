package com.wjsams.portablemegachest.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/** Spec: mega-chest.md — all wood species and plank ids. */
class MegaChestWoodTest {
    @Test
    void allThirteenWoodsExist() {
        assertEquals(13, MegaChestWood.values().length);
    }

    @Test
    void serializedNamesMatchSpec() {
        Set<String> names = Arrays.stream(MegaChestWood.values())
                .map(MegaChestWood::getSerializedName)
                .collect(Collectors.toSet());
        assertTrue(names.containsAll(Set.of(
                "oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove",
                "cherry", "bamboo", "crimson", "warped", "pale_oak", "poplar")));
    }

    @Test
    void plankIdsAppendPlanks() {
        assertEquals("oak_planks", MegaChestWood.OAK.plankId());
        assertEquals("dark_oak_planks", MegaChestWood.DARK_OAK.plankId());
        assertEquals("pale_oak_planks", MegaChestWood.PALE_OAK.plankId());
        assertEquals("poplar_planks", MegaChestWood.POPLAR.plankId());
    }
}
