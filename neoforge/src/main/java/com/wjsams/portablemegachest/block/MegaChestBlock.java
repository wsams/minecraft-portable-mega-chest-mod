package com.wjsams.portablemegachest.block;

import java.util.List;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.item.MegaChestCompassItem;
import com.wjsams.portablemegachest.item.MegaChestMapItem;
import com.wjsams.portablemegachest.util.MegaPickup;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.BlockRelocability;
import org.jspecify.annotations.Nullable;

public class MegaChestBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<MegaChestWood> WOOD = EnumProperty.create("wood", MegaChestWood.class);
    public static final EnumProperty<MegaChestTier> TIER = EnumProperty.create("tier", MegaChestTier.class);

    /** Bedrock-tier blast resistance; still player-mineable via destroy time. */
    public static final float BLAST_RESISTANCE = 3_600_000.0F;

    public MegaChestBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(WOOD, MegaChestWood.OAK)
                .setValue(TIER, MegaChestTier.GOLD));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WOOD, TIER);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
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
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide()
                ? createTickerHelper(type, ModRegistries.MEGA_CHEST_BE.get(), MegaChestBlockEntity::lidAnimateTick)
                : null;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof MegaChestBlockEntity be) {
            be.lidTracker().recheck();
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof MegaChestBlockEntity be) {
            be.loadFromItem(stack);
        }
    }

    // --- Durability / accidental-loss guards ---------------------------------

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return BLAST_RESISTANCE;
    }

    @Override
    public boolean dropFromExplosion(Explosion explosion) {
        return false;
    }

    @Override
    public boolean canDropFromExplosion(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return false;
    }

    @Override
    public void onBlockExploded(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion) {
        // Never clear the block — contents stay put even if a blast somehow selects this position.
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }

    @Override
    public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return false;
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 0;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 0;
    }

    @Override
    public boolean ignitedByLava(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return false;
    }

    @Override
    public BlockRelocability getRelocability(LevelReader level, BlockPos pos, BlockState state) {
        return BlockRelocability.No.INSTANCE;
    }

    @Override
    protected InteractionResult useItemOn(
            ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MegaChestBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (stack.is(ModRegistries.MEGA_CHEST_COMPASS.get())) {
            return MegaChestCompassItem.bindToChest(level, pos, state, player, stack);
        }
        if (stack.is(ModRegistries.MEGA_CHEST_MAP_ITEM.get())) {
            return MegaChestMapItem.bindToChest(level, pos, state, player, stack);
        }
        if (!stack.is(Items.NAME_TAG) || !stack.has(DataComponents.CUSTOM_NAME)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!be.isLocked()) {
            // Named nametag is only a key while locked; otherwise fall through to open/pickup.
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        String key = stack.getHoverName().getString();
        if (!be.matchesPasscode(key)) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendOverlayMessage(Component.translatable("message.portablemegachest.lock.wrong"));
            }
            return InteractionResult.SUCCESS;
        }

        if (level instanceof ServerLevel && player instanceof ServerPlayer serverPlayer) {
            be.unlock();
            openChest(serverPlayer, be, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MegaChestBlockEntity be)) {
            return InteractionResult.PASS;
        }

        // Sneak + empty hand: pick up with contents (same as breaking). Allowed while locked.
        // Goes into the selected hotbar slot (main hand), not the leftmost empty slot.
        if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) {
            if (!level.isClientSide()) {
                ItemStack stack = createItemFromBlock(state, be);
                level.removeBlock(pos, false);
                MegaPickup.giveToSelectedSlot(player, stack);
            }
            return InteractionResult.SUCCESS;
        }

        if (be.isLocked()) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendOverlayMessage(Component.translatable("message.portablemegachest.lock.locked"));
            }
            return InteractionResult.SUCCESS;
        }

        if (level instanceof ServerLevel && player instanceof ServerPlayer serverPlayer) {
            openChest(serverPlayer, be, pos);
        }
        return InteractionResult.SUCCESS;
    }

    private static void openChest(ServerPlayer serverPlayer, MegaChestBlockEntity be, BlockPos pos) {
        serverPlayer.openMenu(be, buf -> {
            buf.writeBlockPos(pos);
            buf.writeVarInt(be.getSlotCount());
            buf.writeBoolean(be.hasPasscode());
        });
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // Creative / prevent-drops still must not void the inventory (shulker-box pattern).
        if (!level.isClientSide()
                && player.preventsBlockDrops()
                && level.getBlockEntity(pos) instanceof MegaChestBlockEntity be) {
            ItemStack stack = createItemFromBlock(state, be);
            ItemEntity entity = new ItemEntity(
                    level,
                    pos.getX() + 0.5,
                    pos.getY() + 0.5,
                    pos.getZ() + 0.5,
                    stack);
            entity.setDefaultPickUpDelay();
            level.addFreshEntity(entity);
        } else if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MegaChestBlockEntity be) {
            be.setChanged();
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ItemStack stack = asItem().getDefaultInstance();
        applyStateToItem(stack, state);
        BlockEntity blockEntity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (blockEntity instanceof MegaChestBlockEntity be) {
            be.writeToItem(stack);
        }
        return List.of(stack);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData, Player player) {
        ItemStack stack = asItem().getDefaultInstance();
        applyStateToItem(stack, state);
        if (includeData && level.getBlockEntity(pos) instanceof MegaChestBlockEntity be) {
            be.writeToItem(stack);
        }
        return stack;
    }

    /** Stamp wood + tier onto the item so inventory/models match the placed block. */
    public static void applyStateToItem(ItemStack stack, BlockState state) {
        stack.set(
                DataComponents.BLOCK_STATE,
                BlockItemStateProperties.EMPTY
                        .with(WOOD, state.getValue(WOOD))
                        .with(TIER, state.getValue(TIER)));
    }

    private static ItemStack createItemFromBlock(BlockState state, MegaChestBlockEntity be) {
        ItemStack stack = state.getBlock().asItem().getDefaultInstance();
        applyStateToItem(stack, state);
        be.writeToItem(stack);
        return stack;
    }
}
