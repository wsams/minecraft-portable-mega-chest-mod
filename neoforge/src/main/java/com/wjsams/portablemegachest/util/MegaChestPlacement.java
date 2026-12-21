package com.wjsams.portablemegachest.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import java.util.UUID;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestBlock;
import com.wjsams.portablemegachest.block.MegaEnderChestBlock;
import com.wjsams.portablemegachest.block.MegaShulkerBoxBlock;
import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaEnderChestBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaFurnaceBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaShulkerBoxBlockEntity;
import com.wjsams.portablemegachest.furnace.MegaFurnaceStates;
import com.wjsams.portablemegachest.item.MegaEnderChestItem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/**
 * Programmatic place-from-item and safe nearby search used when a player dies
 * carrying Mega Chests.
 */
public final class MegaChestPlacement {
    /** Max Chebyshev radius (XZ) around the death site. */
    public static final int SEARCH_RADIUS = 12;
    /** Vertical offsets tried at each XZ candidate (prefer near death Y). */
    private static final int[] Y_OFFSETS = {0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5, 6, -6, 7, -7, 8, -8};

    private MegaChestPlacement() {}

    /**
     * Place a Mega Chest from an item stack at {@code pos}. Copies wood, tier,
     * contents, lock, and dye the same way {@link MegaChestBlock#setPlacedBy} does.
     *
     * @return {@code true} if the block and block entity were written
     */
    public static boolean placeFromItem(ServerLevel level, BlockPos pos, ItemStack stack, Direction facing) {
        if (stack.is(ModRegistries.MEGA_ENDER_CHEST_ITEM.get())) {
            return placeEnderFromItem(level, pos, stack, facing, null);
        }
        if (!stack.is(ModRegistries.MEGA_CHEST_ITEM.get())) {
            return false;
        }
        if (!level.isInValidBounds(pos) || !level.isLoaded(pos)) {
            return false;
        }

        Direction horizontal = facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
        BlockState state = ModRegistries.MEGA_CHEST.get().defaultBlockState()
                .setValue(MegaChestBlock.FACING, horizontal);
        BlockItemStateProperties props = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        state = props.apply(state);

        if (!level.setBlock(pos, state, Block.UPDATE_ALL)) {
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof MegaChestBlockEntity be)) {
            level.removeBlock(pos, false);
            return false;
        }
        be.loadFromItem(stack);
        return true;
    }

    /** Place a Mega Shulker Box from an item stack at {@code pos}. */
    public static boolean placeShulkerFromItem(ServerLevel level, BlockPos pos, ItemStack stack, Direction facing) {
        if (!stack.is(ModRegistries.MEGA_SHULKER_BOX_ITEM.get())) {
            return false;
        }
        if (!level.isInValidBounds(pos) || !level.isLoaded(pos)) {
            return false;
        }

        Direction horizontal = facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
        BlockState state = ModRegistries.MEGA_SHULKER_BOX.get().defaultBlockState()
                .setValue(MegaShulkerBoxBlock.FACING, horizontal);
        BlockItemStateProperties props = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        state = props.apply(state);

        if (!level.setBlock(pos, state, Block.UPDATE_ALL)) {
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof MegaShulkerBoxBlockEntity be)) {
            level.removeBlock(pos, false);
            return false;
        }
        be.loadFromItem(stack);
        return true;
    }

    /** Place a Portable Mega Furnace with its contents, dye, and lock from the item. */
    public static boolean placeFurnaceFromItem(ServerLevel level, BlockPos pos, ItemStack stack, Direction facing) {
        if (!stack.is(ModRegistries.MEGA_FURNACE_ITEM.get())) {
            return false;
        }
        if (!level.isInValidBounds(pos) || !level.isLoaded(pos)) {
            return false;
        }

        Direction horizontal = facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
        BlockState state = ModRegistries.MEGA_FURNACE.get().defaultBlockState()
                .setValue(MegaFurnaceStates.FACING, horizontal);
        BlockItemStateProperties props = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        state = props.apply(state).setValue(MegaFurnaceStates.LIT, false);

        if (!level.setBlock(pos, state, Block.UPDATE_ALL)) {
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof MegaFurnaceBlockEntity be)) {
            level.removeBlock(pos, false);
            return false;
        }
        be.applyComponentsFromItemStack(stack);
        be.setChanged();
        return true;
    }

    /**
     * Place a Mega Ender Chest terminal. Optional {@code owner} is stored for hopper access.
     */
    public static boolean placeEnderFromItem(
            ServerLevel level, BlockPos pos, ItemStack stack, Direction facing, @Nullable UUID owner) {
        if (!stack.is(ModRegistries.MEGA_ENDER_CHEST_ITEM.get())) {
            return false;
        }
        if (!level.isInValidBounds(pos) || !level.isLoaded(pos)) {
            return false;
        }

        Direction horizontal = facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
        BlockState state = ModRegistries.MEGA_ENDER_CHEST.get().defaultBlockState()
                .setValue(MegaEnderChestBlock.FACING, horizontal)
                .setValue(MegaEnderChestBlock.TIER, MegaEnderChestItem.tierFromStack(stack));

        if (!level.setBlock(pos, state, Block.UPDATE_ALL)) {
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof MegaEnderChestBlockEntity be)) {
            level.removeBlock(pos, false);
            return false;
        }
        be.loadFromItem(stack);
        if (owner != null) {
            be.setOwner(owner);
        }
        return true;
    }

    /**
     * Place a single vanilla chest holding {@code stacks} (at most one per slot). Used to cache
     * packed Mega Wrenches at a death site.
     */
    public static boolean placeVanillaChestWith(ServerLevel level, BlockPos pos, Direction facing, List<ItemStack> stacks) {
        if (stacks.isEmpty() || !level.isInValidBounds(pos) || !level.isLoaded(pos)) {
            return false;
        }
        Direction horizontal = facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
        BlockState state = Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, horizontal)
                .setValue(ChestBlock.WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
        if (!level.setBlock(pos, state, Block.UPDATE_ALL)) {
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest) || stacks.size() > chest.getContainerSize()) {
            level.removeBlock(pos, false);
            return false;
        }
        for (int i = 0; i < stacks.size(); i++) {
            chest.setItem(i, stacks.get(i));
        }
        chest.setChanged();
        return true;
    }

    /**
     * Find a replaceable spot near {@code origin} with solid support below,
     * avoiding lava, fire, and out-of-world / unloaded positions.
     */
    public static @Nullable BlockPos findSafeSpot(ServerLevel level, BlockPos origin, Set<BlockPos> occupied) {
        for (BlockPos candidate : safeSpotsNear(level, origin, occupied)) {
            return candidate;
        }
        return null;
    }

    /** Ordered safe candidates near {@code origin} (closest first). */
    public static List<BlockPos> safeSpotsNear(ServerLevel level, BlockPos origin, Set<BlockPos> occupied) {
        List<BlockPos> spots = new ArrayList<>();
        for (int radius = 0; radius <= SEARCH_RADIUS; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (radius > 0 && Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue; // only the ring at this Chebyshev radius
                    }
                    for (int dy : Y_OFFSETS) {
                        BlockPos candidate = origin.offset(dx, dy, dz).immutable();
                        if (occupied.contains(candidate)) {
                            continue;
                        }
                        if (isSafePlacement(level, candidate)) {
                            spots.add(candidate);
                        }
                    }
                }
            }
        }
        return spots;
    }

    public static boolean isSafePlacement(ServerLevel level, BlockPos pos) {
        if (!level.isInValidBounds(pos) || !level.isLoaded(pos)) {
            return false;
        }
        BlockPos belowPos = pos.below();
        if (!level.isInValidBounds(belowPos) || !level.isLoaded(belowPos)) {
            return false;
        }

        BlockState at = level.getBlockState(pos);
        BlockState below = level.getBlockState(belowPos);

        if (!at.canBeReplaced()) {
            return false;
        }
        // Never plant the chest inside lava or fire; water is fine.
        if (at.is(Blocks.LAVA) || at.is(Blocks.FIRE) || at.is(Blocks.SOUL_FIRE)) {
            return false;
        }
        FluidState fluidAt = at.getFluidState();
        FluidState fluidBelow = below.getFluidState();
        if (fluidAt.is(FluidTags.LAVA) || fluidBelow.is(FluidTags.LAVA) || below.is(Blocks.LAVA)) {
            return false;
        }
        // Magma/netherrack/etc. as a floor is OK; void/air fails the sturdy check.
        if (!below.isFaceSturdy(level, belowPos, Direction.UP)) {
            return false;
        }
        return true;
    }
}
