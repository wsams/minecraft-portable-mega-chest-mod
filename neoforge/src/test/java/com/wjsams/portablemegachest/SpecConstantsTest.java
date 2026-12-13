package com.wjsams.portablemegachest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.wjsams.portablemegachest.block.MegaChestBlock;
import com.wjsams.portablemegachest.block.MegaEnderChestBlock;
import com.wjsams.portablemegachest.block.MegaShulkerBoxBlock;
import com.wjsams.portablemegachest.item.MegaShulkerBoxItem;
import com.wjsams.portablemegachest.menu.MegaChestMenu;
import com.wjsams.portablemegachest.util.MegaChestPlacement;

/**
 * Spec invariants that live as NeoForge constants:
 * durability.md, mega-shulker-box.md, death-recovery.md, gui-menus.md.
 */
class SpecConstantsTest {
    @Test
    void blastResistanceMatchesBedrockClass() {
        assertEquals(3_600_000.0F, MegaChestBlock.BLAST_RESISTANCE);
        assertEquals(MegaChestBlock.BLAST_RESISTANCE, MegaEnderChestBlock.BLAST_RESISTANCE);
        assertEquals(MegaChestBlock.BLAST_RESISTANCE, MegaShulkerBoxBlock.BLAST_RESISTANCE);
    }

    @Test
    void vacuumRadiusAndTickCap() {
        assertEquals(2.5F, MegaShulkerBoxItem.VACUUM_RADIUS);
        assertEquals(8, MegaShulkerBoxItem.VACUUM_MAX_PER_TICK);
    }

    @Test
    void deathSearchRadiusIsTwelve() {
        assertEquals(12, MegaChestPlacement.SEARCH_RADIUS);
    }

    @Test
    void upgradeToggleButtonIds() {
        assertEquals(0, MegaChestMenu.BUTTON_TOGGLE_VACUUM);
        assertEquals(1, MegaChestMenu.BUTTON_TOGGLE_NESTING);
    }
}
