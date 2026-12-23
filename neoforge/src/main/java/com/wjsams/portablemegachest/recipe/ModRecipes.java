package com.wjsams.portablemegachest.recipe;

import java.util.function.Supplier;

import com.wjsams.portablemegachest.PortableMegaChestMod;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, PortableMegaChestMod.MOD_ID);

    public static final Supplier<RecipeSerializer<MegaShulkerBoxRecipe>> MEGA_SHULKER_BOX =
            SERIALIZERS.register("mega_shulker_box", () -> MegaShulkerBoxRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<MegaShulkerUpgradeRecipe>> MEGA_SHULKER_UPGRADE =
            SERIALIZERS.register("mega_shulker_upgrade", () -> MegaShulkerUpgradeRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<MegaShulkerTrimDyeRecipe>> MEGA_SHULKER_TRIM_DYE =
            SERIALIZERS.register("mega_shulker_trim_dye", () -> MegaShulkerTrimDyeRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<MegaTierUpgradeRecipe>> MEGA_TIER_UPGRADE =
            SERIALIZERS.register("mega_tier_upgrade", () -> MegaTierUpgradeRecipe.SERIALIZER);

    private ModRecipes() {}

    public static void register(IEventBus bus) {
        SERIALIZERS.register(bus);
    }
}
