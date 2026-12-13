package com.wjsams.portablemegachest.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.EnumSet;

import org.junit.jupiter.api.Test;

/** Spec: mega-chest.md / config.md — tier capacity and undyed trim defaults. */
class MegaChestTierTest {
    @Test
    void allSixTiersExist() {
        assertEquals(6, MegaChestTier.values().length);
        assertEquals(EnumSet.allOf(MegaChestTier.class), EnumSet.copyOf(
                java.util.Arrays.asList(MegaChestTier.values())));
    }

    @Test
    void defaultSlotsMatchSpecChestEquivalents() {
        assertEquals(270, MegaChestTier.COPPER.defaultSlots());
        assertEquals(540, MegaChestTier.IRON.defaultSlots());
        assertEquals(810, MegaChestTier.GOLD.defaultSlots());
        assertEquals(1350, MegaChestTier.EMERALD.defaultSlots());
        assertEquals(2160, MegaChestTier.DIAMOND.defaultSlots());
        assertEquals(3510, MegaChestTier.NETHERITE.defaultSlots());
    }

    @Test
    void chestEquivalentTimes27() {
        for (MegaChestTier tier : MegaChestTier.values()) {
            assertEquals(tier.chestEquivalent() * MegaChestTier.SLOTS_PER_CHEST, tier.defaultSlots(),
                    tier.name());
        }
    }

    @Test
    void undyedTrimColorsMatchSpec() {
        assertEquals(0xFFB87333, MegaChestTier.COPPER.defaultColor());
        assertEquals(0xFFD8D8D8, MegaChestTier.IRON.defaultColor());
        assertEquals(0xFFE6B422, MegaChestTier.GOLD.defaultColor());
        assertEquals(0xFF2ECC71, MegaChestTier.EMERALD.defaultColor());
        assertEquals(0xFF5CDBCD, MegaChestTier.DIAMOND.defaultColor());
        assertEquals(0xFF4C484C, MegaChestTier.NETHERITE.defaultColor());
    }

    @Test
    void serializedNamesAndIngredients() {
        assertEquals("copper", MegaChestTier.COPPER.getSerializedName());
        assertEquals("copper_ingot", MegaChestTier.COPPER.ingredientPath());
        assertEquals("netherite_ingot", MegaChestTier.NETHERITE.ingredientPath());
        assertEquals("block.portablemegachest.mega_chest.gold", MegaChestTier.GOLD.translationKey());
    }
}
