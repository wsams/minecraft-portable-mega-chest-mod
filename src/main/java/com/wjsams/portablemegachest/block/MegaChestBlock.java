package com.wjsams.portablemegachest.block;

import java.util.List;

import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

public class MegaChestBlock extends BaseEntityBlock {
    public MegaChestBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MegaChestBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof MegaChestBlockEntity be) {
            be.loadFromItem(stack);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MegaChestBlockEntity be)) {
            return InteractionResult.PASS;
        }

        // Sneak + empty hand: pick up with contents (same as breaking).
        if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) {
            if (!level.isClientSide()) {
                ItemStack stack = createItemFromBlockEntity(be);
                level.removeBlock(pos, false);
                if (!player.addItem(stack)) {
                    player.drop(stack, false, Prediction.SERVER_ONLY);
                }
            }
            return InteractionResult.SUCCESS;
        }

        if (level instanceof ServerLevel && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(be, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // Creative middle-path still needs contents saved onto the drop before the BE is removed.
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MegaChestBlockEntity be) {
            // Mark the BE so getDrops can still read it; vanilla keeps BLOCK_ENTITY in loot params.
            be.setChanged();
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ItemStack stack = asItem().getDefaultInstance();
        BlockEntity blockEntity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (blockEntity instanceof MegaChestBlockEntity be) {
            be.writeToItem(stack);
        }
        return List.of(stack);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData, Player player) {
        ItemStack stack = asItem().getDefaultInstance();
        if (includeData && level.getBlockEntity(pos) instanceof MegaChestBlockEntity be) {
            be.writeToItem(stack);
        }
        return stack;
    }

    private static ItemStack createItemFromBlockEntity(MegaChestBlockEntity be) {
        ItemStack stack = be.getBlockState().getBlock().asItem().getDefaultInstance();
        be.writeToItem(stack);
        return stack;
    }
}
