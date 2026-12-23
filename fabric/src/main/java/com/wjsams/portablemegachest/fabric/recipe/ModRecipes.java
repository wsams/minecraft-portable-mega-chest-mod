package com.wjsams.portablemegachest.fabric.recipe;

import com.wjsams.portablemegachest.Constants;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class ModRecipes {
    private ModRecipes() {}

    public static RecipeSerializer<MegaShulkerBoxRecipe> MEGA_SHULKER_BOX;
    public static RecipeSerializer<MegaShulkerUpgradeRecipe> MEGA_SHULKER_UPGRADE;
    public static RecipeSerializer<MegaShulkerTrimDyeRecipe> MEGA_SHULKER_TRIM_DYE;
    public static RecipeSerializer<MegaTierUpgradeRecipe> MEGA_TIER_UPGRADE;

    public static void register() {
        MEGA_SHULKER_BOX = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_shulker_box"),
                MegaShulkerBoxRecipe.SERIALIZER);
        MEGA_SHULKER_UPGRADE = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_shulker_upgrade"),
                MegaShulkerUpgradeRecipe.SERIALIZER);
        MEGA_SHULKER_TRIM_DYE = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_shulker_trim_dye"),
                MegaShulkerTrimDyeRecipe.SERIALIZER);
        MEGA_TIER_UPGRADE = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_tier_upgrade"),
                MegaTierUpgradeRecipe.SERIALIZER);
    }
}
