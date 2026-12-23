package com.wjsams.portablemegachest.recipe;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

/** Spec: recipes-dyeing.md — required recipe JSON ids ship in common datapack. */
class DatapackRecipesTest {
    // common module test cwd is the common project dir.
    private static final Path RECIPE_ROOT = Path.of("src/main/resources/data/portablemegachest/recipe");

    @Test
    void requiredRecipesExist() {
        String[] required = {
                "mega_ender_chest.json",
                "mega_ender_chest_dye.json",
                "mega_ender_chest_copper.json",
                "mega_ender_chest_iron.json",
                "mega_ender_chest_gold.json",
                "mega_ender_chest_emerald.json",
                "mega_ender_chest_netherite.json",
                "mega_chest_compass.json",
                "mega_chest_map.json",
                "mega_shulker_box.json",
                "mega_shulker_box_vacuum.json",
                "mega_shulker_box_nesting.json",
                "mega_shulker_box_dye.json",
                "mega_shulker_box_trim_dye.json",
                "mega_chest_copper_oak.json",
                "mega_chest_diamond_oak.json",
                "mega_chest_netherite_oak.json",
                "mega_chest_dye.json",
                "mega_furnace_dye.json",
                "mega_tier_upgrade.json",
                "smelting_filter.json",
        };
        for (String name : required) {
            Path path = RECIPE_ROOT.resolve(name);
            assertTrue(Files.isRegularFile(path), "missing recipe: " + name);
        }
    }

    @Test
    void everyTierHasOakRecipe() {
        String[] tiers = {"copper", "iron", "gold", "emerald", "diamond", "netherite"};
        for (String tier : tiers) {
            Path path = RECIPE_ROOT.resolve("mega_chest_" + tier + "_oak.json");
            assertTrue(Files.isRegularFile(path), "missing oak recipe for tier " + tier);
        }
    }

    @Test
    void everyTierHasFurnaceRecipe() {
        String[] tiers = {"copper", "iron", "gold", "emerald", "diamond", "netherite"};
        for (String tier : tiers) {
            Path path = RECIPE_ROOT.resolve("mega_furnace_" + tier + ".json");
            assertTrue(Files.isRegularFile(path), "missing furnace recipe for tier " + tier);
        }
    }
}
