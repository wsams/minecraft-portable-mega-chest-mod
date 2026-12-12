package com.wjsams.portablemegachest.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MegaShulkerModsTest {
    @Test
    void noneHasNoUpgradesButDefaultsEnabled() {
        assertFalse(MegaShulkerMods.NONE.hasAny());
        assertTrue(MegaShulkerMods.NONE.vacuumEnabled());
        assertTrue(MegaShulkerMods.NONE.nestingEnabled());
        assertFalse(MegaShulkerMods.NONE.vacuumActive());
        assertFalse(MegaShulkerMods.NONE.nestingActive());
    }

    @Test
    void installVacuumEnablesIt() {
        MegaShulkerMods mods = MegaShulkerMods.NONE.withVacuum(true);
        assertTrue(mods.vacuum());
        assertTrue(mods.vacuumEnabled());
        assertTrue(mods.vacuumActive());
    }

    @Test
    void reinstallVacuumKeepsDisabled() {
        MegaShulkerMods disabled = MegaShulkerMods.NONE.withVacuum(true).toggleVacuumEnabled();
        assertFalse(disabled.vacuumEnabled());
        MegaShulkerMods again = disabled.withVacuum(true);
        assertTrue(again.vacuum());
        assertFalse(again.vacuumEnabled());
        assertFalse(again.vacuumActive());
    }

    @Test
    void toggleOnlyWhenInstalled() {
        assertEquals(MegaShulkerMods.NONE, MegaShulkerMods.NONE.toggleVacuumEnabled());
        MegaShulkerMods vacuum = MegaShulkerMods.NONE.withVacuum(true);
        MegaShulkerMods off = vacuum.toggleVacuumEnabled();
        assertTrue(off.vacuum());
        assertFalse(off.vacuumEnabled());
        assertEquals(vacuum, off.toggleVacuumEnabled());
    }

    @Test
    void nestingActiveRequiresBothFlags() {
        MegaShulkerMods mods = MegaShulkerMods.NONE.withNesting(true).toggleNestingEnabled();
        assertTrue(mods.nesting());
        assertFalse(mods.nestingActive());
    }
}
