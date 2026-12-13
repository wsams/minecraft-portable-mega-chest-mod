package com.wjsams.portablemegachest.recipe;

import com.mojang.serialization.MapCodec;
import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.config.ModConfig;
import com.wjsams.portablemegachest.item.MegaShulkerBoxItem;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.jspecify.annotations.Nullable;

/**
 * Base craft: {@code S M S / M B M / S M S} — shells, matching tier metal, any shulker box.
 * Copies the vanilla shulker's dye as the initial shell color.
 */
public class MegaShulkerBoxRecipe extends CustomRecipe {
    public static final MegaShulkerBoxRecipe INSTANCE = new MegaShulkerBoxRecipe();
    public static final MapCodec<MegaShulkerBoxRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, MegaShulkerBoxRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<MegaShulkerBoxRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private MegaShulkerBoxRecipe() {}

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return findMatch(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        Match match = findMatch(input);
        if (match == null) {
            return ItemStack.EMPTY;
        }
        ItemStack result = ModRegistries.MEGA_SHULKER_BOX_ITEM.get().getDefaultInstance();
        result.set(DataComponents.BLOCK_STATE, MegaShulkerBoxItem.stateFor(match.tier()));
        result.set(ModRegistries.MEGA_CONTENTS.get(), new MegaContents(ModConfig.slotsFor(match.tier()), java.util.List.of()));
        DyeColor color = match.shellColor();
        if (color != null) {
            result.set(DataComponents.DYED_COLOR, new DyedItemColor(color.getTextureDiffuseColor()));
        } else {
            // Undyed vanilla shulker → default purple shell.
            result.set(DataComponents.DYED_COLOR, new DyedItemColor(DyeColor.PURPLE.getTextureDiffuseColor()));
        }
        return result;
    }

    private static @Nullable Match findMatch(CraftingInput input) {
        if (input.width() != 3 || input.height() != 3 || input.ingredientCount() != 9) {
            return null;
        }
        // Corners + mid-edges must be shulker shells; center a shulker box; cross metals matching.
        int[] shellSlots = {0, 2, 6, 8};
        int[] metalSlots = {1, 3, 5, 7};
        for (int slot : shellSlots) {
            if (!input.getItem(slot).is(Items.SHULKER_SHELL)) {
                return null;
            }
        }
        ItemStack center = input.getItem(4);
        if (!center.is(ItemTags.SHULKER_BOXES)) {
            return null;
        }
        MegaChestTier tier = null;
        for (int slot : metalSlots) {
            MegaChestTier found = tierFromMetal(input.getItem(slot));
            if (found == null) {
                return null;
            }
            if (tier == null) {
                tier = found;
            } else if (tier != found) {
                return null;
            }
        }
        if (tier == null) {
            return null;
        }
        DyeColor color = null;
        if (center.getItem() instanceof BlockItem blockItem) {
            Block block = blockItem.getBlock();
            if (block instanceof ShulkerBoxBlock shulker) {
                color = shulker.getColor();
            }
        }
        return new Match(tier, color);
    }

    private static @Nullable MegaChestTier tierFromMetal(ItemStack stack) {
        if (stack.is(Items.COPPER_INGOT)) {
            return MegaChestTier.COPPER;
        }
        if (stack.is(Items.IRON_INGOT)) {
            return MegaChestTier.IRON;
        }
        if (stack.is(Items.GOLD_INGOT)) {
            return MegaChestTier.GOLD;
        }
        if (stack.is(Items.EMERALD)) {
            return MegaChestTier.EMERALD;
        }
        if (stack.is(Items.DIAMOND)) {
            return MegaChestTier.DIAMOND;
        }
        if (stack.is(Items.NETHERITE_INGOT)) {
            return MegaChestTier.NETHERITE;
        }
        return null;
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return SERIALIZER;
    }

    private record Match(MegaChestTier tier, @Nullable DyeColor shellColor) {}
}
