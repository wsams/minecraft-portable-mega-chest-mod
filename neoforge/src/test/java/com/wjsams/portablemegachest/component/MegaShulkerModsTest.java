package com.wjsams.portablemegachest.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

/** Spec: mega-shulker-box.md — installed vs enabled upgrade flags + codec defaults. */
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
        assertTrue(mods.hasAny());
    }

    @Test
    void installNestingEnablesIt() {
        MegaShulkerMods mods = MegaShulkerMods.NONE.withNesting(true);
        assertTrue(mods.nesting());
        assertTrue(mods.nestingEnabled());
        assertTrue(mods.nestingActive());
        assertTrue(mods.hasAny());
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
    void reinstallNestingKeepsDisabled() {
        MegaShulkerMods disabled = MegaShulkerMods.NONE.withNesting(true).toggleNestingEnabled();
        MegaShulkerMods again = disabled.withNesting(true);
        assertTrue(again.nesting());
        assertFalse(again.nestingEnabled());
        assertFalse(again.nestingActive());
    }

    @Test
    void clearingVacuumRemovesFlagButKeepsNesting() {
        MegaShulkerMods both = MegaShulkerMods.NONE.withVacuum(true).withNesting(true);
        MegaShulkerMods cleared = both.withVacuum(false);
        assertFalse(cleared.vacuum());
        assertTrue(cleared.nesting());
        assertTrue(cleared.hasAny());
    }

    @Test
    void toggleOnlyWhenInstalled() {
        assertEquals(MegaShulkerMods.NONE, MegaShulkerMods.NONE.toggleVacuumEnabled());
        assertEquals(MegaShulkerMods.NONE, MegaShulkerMods.NONE.toggleNestingEnabled());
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

    @Test
    void bothUpgradesIndependentEnable() {
        MegaShulkerMods mods = MegaShulkerMods.NONE.withVacuum(true).withNesting(true)
                .toggleVacuumEnabled();
        assertFalse(mods.vacuumActive());
        assertTrue(mods.nestingActive());
        assertTrue(mods.hasAny());
    }

    @Test
    void codecDefaultsMissingEnableFlagsToTrue() {
        JsonObject json = new JsonObject();
        json.addProperty("vacuum", true);
        json.addProperty("nesting", false);
        MegaShulkerMods decoded = MegaShulkerMods.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertTrue(decoded.vacuum());
        assertFalse(decoded.nesting());
        assertTrue(decoded.vacuumEnabled());
        assertTrue(decoded.nestingEnabled());
        assertTrue(decoded.vacuumActive());
    }

    @Test
    void codecRoundTripPreservesDisable() {
        MegaShulkerMods original = new MegaShulkerMods(true, true, false, true);
        var encoded = MegaShulkerMods.CODEC.encodeStart(JsonOps.INSTANCE, original).getOrThrow();
        MegaShulkerMods decoded = MegaShulkerMods.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        assertEquals(original, decoded);
        assertFalse(decoded.vacuumActive());
        assertTrue(decoded.nestingActive());
    }
}
