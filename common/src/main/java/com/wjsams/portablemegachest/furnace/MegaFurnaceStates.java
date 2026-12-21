package com.wjsams.portablemegachest.furnace;

import com.wjsams.portablemegachest.block.MegaChestTier;

import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Block state properties shared by both loaders' Portable Mega Furnace blocks and items. */
public final class MegaFurnaceStates {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<MegaChestTier> TIER = EnumProperty.create("tier", MegaChestTier.class);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private MegaFurnaceStates() {}

    public static MegaChestTier tierFromStack(ItemStack stack) {
        BlockItemStateProperties props = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        MegaChestTier tier = props.get(TIER);
        return tier != null ? tier : MegaChestTier.GOLD;
    }

    public static BlockItemStateProperties stateFor(MegaChestTier tier) {
        return BlockItemStateProperties.EMPTY.with(TIER, tier);
    }

    public static String translationKey(MegaChestTier tier) {
        return "block.portablemegachest.mega_furnace." + tier.getSerializedName();
    }

    public static int lanes(MegaChestTier tier) {
        return MegaFurnaceLayout.lanesFor(tier.chestEquivalent());
    }
}
