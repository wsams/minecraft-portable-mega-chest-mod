package com.wjsams.portablemegachest.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.wjsams.portablemegachest.block.MegaChestTier;

/** Spec: config.md — façade defaults and override semantics. */
class MegaChestConfigTest {
    @AfterEach
    void restoreDefaults() {
        MegaChestConfig.setAccess(MegaChestConfig.Access.DEFAULTS);
    }

    @Test
    void defaultsMatchSpec() {
        assertEquals(270, MegaChestConfig.slotsFor(MegaChestTier.COPPER));
        assertEquals(540, MegaChestConfig.slotsFor(MegaChestTier.IRON));
        assertEquals(810, MegaChestConfig.slotsFor(MegaChestTier.GOLD));
        assertEquals(1350, MegaChestConfig.slotsFor(MegaChestTier.EMERALD));
        assertEquals(2160, MegaChestConfig.slotsFor(MegaChestTier.DIAMOND));
        assertEquals(3510, MegaChestConfig.slotsFor(MegaChestTier.NETHERITE));
        assertEquals(32, MegaChestConfig.maxNetworkSize());
        assertTrue(MegaChestConfig.deathPlaceChests());
    }

    @Test
    void customAccessOverridesAndNullResetsToDefaults() {
        MegaChestConfig.setAccess(new MegaChestConfig.Access() {
            @Override
            public int slotsFor(MegaChestTier tier) {
                return 99;
            }

            @Override
            public int maxNetworkSize() {
                return 4;
            }

            @Override
            public boolean deathPlaceChests() {
                return false;
            }
        });
        assertEquals(99, MegaChestConfig.slotsFor(MegaChestTier.GOLD));
        assertEquals(4, MegaChestConfig.maxNetworkSize());
        assertFalse(MegaChestConfig.deathPlaceChests());

        MegaChestConfig.setAccess(null);
        assertEquals(810, MegaChestConfig.slotsFor(MegaChestTier.GOLD));
        assertEquals(32, MegaChestConfig.maxNetworkSize());
        assertTrue(MegaChestConfig.deathPlaceChests());
    }
}
