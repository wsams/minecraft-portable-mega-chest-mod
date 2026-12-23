package com.wjsams.portablemegachest.fabric.recipe;

import com.mojang.serialization.MapCodec;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.config.MegaChestConfig;
import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.fabric.block.MegaChestBlock;
import com.wjsams.portablemegachest.fabric.block.MegaEnderChestBlock;
import com.wjsams.portablemegachest.fabric.block.MegaShulkerBoxBlock;
import com.wjsams.portablemegachest.fabric.item.MegaChestItem;
import com.wjsams.portablemegachest.fabric.item.MegaEnderChestItem;
import com.wjsams.portablemegachest.fabric.item.MegaShulkerBoxItem;
import com.wjsams.portablemegachest.fabric.item.PortableMegaWrenchItem;
import com.wjsams.portablemegachest.furnace.MegaFurnaceStates;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Tier upgrade: {@code - M - / M I M / - M -} — any tiered Mega item in the center surrounded
 * by 4 of a strictly higher tier metal on the edges. Preserves all other item data and grows
 * stored {@link MegaContents} capacity for chests and shulker boxes.
 */
public class MegaTierUpgradeRecipe extends CustomRecipe {
    public static final MegaTierUpgradeRecipe INSTANCE = new MegaTierUpgradeRecipe();
    public static final MapCodec<MegaTierUpgradeRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, MegaTierUpgradeRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<MegaTierUpgradeRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private MegaTierUpgradeRecipe() {}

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
        ItemStack result = match.center().copyWithCount(1);
        MegaChestTier target = match.target();
        if (result.is(ModRegistries.MEGA_CHEST_ITEM)) {
            BlockItemStateProperties props = result.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
            result.set(DataComponents.BLOCK_STATE, props.with(MegaChestBlock.TIER, target));
            growContents(result, target);
        } else if (result.is(ModRegistries.MEGA_SHULKER_BOX_ITEM)) {
            BlockItemStateProperties props = result.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
            result.set(DataComponents.BLOCK_STATE, props.with(MegaShulkerBoxBlock.TIER, target));
            growContents(result, target);
        } else if (result.is(ModRegistries.MEGA_ENDER_CHEST_ITEM)) {
            BlockItemStateProperties props = result.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
            result.set(DataComponents.BLOCK_STATE, props.with(MegaEnderChestBlock.TIER, target));
        } else if (result.is(ModRegistries.MEGA_FURNACE_ITEM)) {
            BlockItemStateProperties props = result.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
            result.set(DataComponents.BLOCK_STATE, props.with(MegaFurnaceStates.TIER, target));
        } else if (result.is(ModRegistries.MEGA_WRENCH_ITEM)) {
            result.set(ModRegistries.MEGA_WRENCH_TIER, target);
        } else {
            return ItemStack.EMPTY;
        }
        return result;
    }

    private static void growContents(ItemStack stack, MegaChestTier target) {
        MegaContents contents = stack.get(ModRegistries.MEGA_CONTENTS);
        if (contents != null && contents.size() > 0) {
            int newSize = Math.max(contents.size(), MegaChestConfig.slotsFor(target));
            if (newSize != contents.size()) {
                stack.set(ModRegistries.MEGA_CONTENTS, new MegaContents(newSize, contents.items()));
            }
        }
    }

    private static @Nullable Match findMatch(CraftingInput input) {
        if (input.width() != 3 || input.height() != 3 || input.ingredientCount() != 5) {
            return null;
        }
        int[] cornerSlots = {0, 2, 6, 8};
        for (int slot : cornerSlots) {
            if (!input.getItem(slot).isEmpty()) {
                return null;
            }
        }
        ItemStack center = input.getItem(4);
        MegaChestTier current = currentTier(center);
        if (current == null) {
            return null;
        }
        int[] metalSlots = {1, 3, 5, 7};
        MegaChestTier target = null;
        for (int slot : metalSlots) {
            MegaChestTier found = MegaChestTier.fromIngredient(input.getItem(slot));
            if (found == null) {
                return null;
            }
            if (target == null) {
                target = found;
            } else if (target != found) {
                return null;
            }
        }
        if (target == null || target.ordinal() <= current.ordinal()) {
            return null;
        }
        return new Match(center, target);
    }

    private static @Nullable MegaChestTier currentTier(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.is(ModRegistries.MEGA_CHEST_ITEM)) {
            return MegaChestItem.tierFromStack(stack);
        }
        if (stack.is(ModRegistries.MEGA_SHULKER_BOX_ITEM)) {
            return MegaShulkerBoxItem.tierFromStack(stack);
        }
        if (stack.is(ModRegistries.MEGA_ENDER_CHEST_ITEM)) {
            return MegaEnderChestItem.tierFromStack(stack);
        }
        if (stack.is(ModRegistries.MEGA_FURNACE_ITEM)) {
            return MegaFurnaceStates.tierFromStack(stack);
        }
        if (stack.is(ModRegistries.MEGA_WRENCH_ITEM)) {
            return PortableMegaWrenchItem.tierFromStack(stack);
        }
        return null;
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return SERIALIZER;
    }

    private record Match(ItemStack center, MegaChestTier target) {}
}
