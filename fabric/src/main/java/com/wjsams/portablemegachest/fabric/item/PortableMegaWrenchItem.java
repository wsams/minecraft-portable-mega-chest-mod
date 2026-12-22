package com.wjsams.portablemegachest.fabric.item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.wjsams.portablemegachest.advancement.ModTriggers;
import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.fabric.block.MegaChestBlock;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.fabric.block.MegaShulkerBoxBlock;
import com.wjsams.portablemegachest.fabric.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.fabric.blockentity.MegaFurnaceBlockEntity;
import com.wjsams.portablemegachest.fabric.blockentity.MegaShulkerBoxBlockEntity;
import com.wjsams.portablemegachest.fabric.blockentity.MegaStorageBlockEntity;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.component.PackedStorageNetwork;
import com.wjsams.portablemegachest.component.PackedStorageNetwork.Kind;
import com.wjsams.portablemegachest.component.PackedStorageNetwork.PackedBlock;
import com.wjsams.portablemegachest.config.MegaChestConfig;
import com.wjsams.portablemegachest.fabric.network.MegaChestNetwork;
import com.wjsams.portablemegachest.fabric.util.MegaChestPlacement;
import com.wjsams.portablemegachest.furnace.MegaFurnaceStates;
import com.wjsams.portablemegachest.util.NetworkTransform;
import com.wjsams.portablemegachest.util.WrenchCapacity;
import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Portable Mega Wrench: sneak + right-click a storage network to pack the whole footprint
 * (chests, shulker boxes, and connected crafting tables and Mega Furnaces) into the wrench, then right-click to
 * place it again rotated to the player's facing. Metal tier sets the carry limit.
 */
public class PortableMegaWrenchItem extends Item {
    public PortableMegaWrenchItem(Item.Properties properties) {
        super(properties);
    }

    /** Result of a pack or place attempt: the interaction result plus an optional overlay message. */
    public record Outcome(InteractionResult result, @Nullable Component message) {
        static Outcome pass() {
            return new Outcome(InteractionResult.PASS, null);
        }

        static Outcome ok(Component message) {
            return new Outcome(InteractionResult.SUCCESS, message);
        }

        static Outcome fail(Component message) {
            return new Outcome(InteractionResult.FAIL, message);
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModRegistries.PACKED_NETWORK) || super.isFoil(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(translationKey(tierFromStack(stack)));
    }

    public static String translationKey(MegaChestTier tier) {
        return "item.portablemegachest.mega_wrench." + tier.getSerializedName();
    }

    public static MegaChestTier tierFromStack(ItemStack stack) {
        return stack.getOrDefault(ModRegistries.MEGA_WRENCH_TIER, MegaChestTier.GOLD);
    }

    /** Storage blocks this tier can carry, from the configured network cap. */
    public static int carryLimit(MegaChestTier tier) {
        return WrenchCapacity.limit(
                tier.chestEquivalent(),
                MegaChestTier.NETHERITE.chestEquivalent(),
                MegaChestConfig.maxNetworkSize());
    }

    @Override
    public void appendHoverText(
            ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable(
                        "item.portablemegachest.mega_wrench.tooltip.capacity", carryLimit(tierFromStack(stack)))
                .withStyle(ChatFormatting.GRAY));
        PackedStorageNetwork packed = stack.get(ModRegistries.PACKED_NETWORK);
        if (packed == null) {
            tooltip.accept(Component.translatable("item.portablemegachest.mega_wrench.tooltip.pack")
                    .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        Component summary = packed.furnaceCount() > 0
                ? Component.translatable("item.portablemegachest.mega_wrench.tooltip.packed_furnaces",
                        packed.storageCount(), packed.tableCount(), packed.furnaceCount(), packed.totalItems())
                : Component.translatable("item.portablemegachest.mega_wrench.tooltip.packed",
                        packed.storageCount(), packed.tableCount(), packed.totalItems());
        tooltip.accept(summary.copy().withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("item.portablemegachest.mega_wrench.tooltip.place")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Packed wrench places; empty wrench packs only while sneaking (so normal use still opens blocks). */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        ItemStack wrench = context.getItemInHand();
        boolean packed = wrench.has(ModRegistries.PACKED_NETWORK);
        if (!packed && !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }

        Outcome outcome = packed
                ? place(serverLevel, new BlockPlaceContext(context).getClickedPos(), player.getDirection(), wrench)
                : pack(serverLevel, context.getClickedPos(), player.getDirection(), player, wrench);
        if (outcome.message() != null && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendOverlayMessage(outcome.message());
        }
        return outcome.result();
    }

    // --- Pickup -------------------------------------------------------------

    /**
     * Packs the network containing {@code clicked} into {@code wrench}. {@code facing} is the player's
     * horizontal facing, stored so placement can rotate the layout relative to it.
     */
    public static Outcome pack(ServerLevel level, BlockPos clicked, Direction facing, Player player, ItemStack wrench) {
        BlockState clickedState = level.getBlockState(clicked);
        boolean table = clickedState.is(Blocks.CRAFTING_TABLE);
        boolean storage = clickedState.is(ModRegistries.MEGA_CHEST)
                || clickedState.is(ModRegistries.MEGA_SHULKER_BOX);
        boolean furnace = clickedState.is(ModRegistries.MEGA_FURNACE);
        if (!table && !storage && !furnace) {
            return Outcome.pass();
        }
        if (storage && isLocked(level, clicked)) {
            return Outcome.fail(message("locked"));
        }
        if (furnace && level.getBlockEntity(clicked) instanceof MegaFurnaceBlockEntity be && be.isLocked()) {
            return Outcome.fail(message("locked_furnace"));
        }

        // Uncapped discovery: the tier limit below decides, so a network larger than the cap is refused whole.
        MegaChestNetwork.Footprint footprint = MegaChestNetwork.discoverFootprint(level, clicked, Integer.MAX_VALUE);
        if (footprint.storage().isEmpty()) {
            return Outcome.fail(message("no_network"));
        }
        int limit = carryLimit(tierFromStack(wrench));
        if (footprint.storage().size() > limit) {
            return Outcome.fail(message("too_large", footprint.storage().size(), limit));
        }

        int minY = clicked.getY();
        for (BlockPos pos : footprint.storage()) {
            minY = Math.min(minY, pos.getY());
        }
        for (BlockPos pos : footprint.tables()) {
            minY = Math.min(minY, pos.getY());
        }
        for (BlockPos pos : footprint.furnaces()) {
            minY = Math.min(minY, pos.getY());
        }
        BlockPos anchor = new BlockPos(clicked.getX(), minY, clicked.getZ());

        List<PackedBlock> blocks = new ArrayList<>();
        int totalItems = 0;
        for (BlockPos pos : footprint.storage()) {
            BlockState state = level.getBlockState(pos);
            boolean chest = state.is(ModRegistries.MEGA_CHEST);
            ItemStack stack = cloneStack(level, pos, state, chest);
            totalItems += countItems(stack);
            Direction blockFacing = chest
                    ? state.getValue(MegaChestBlock.FACING)
                    : state.getValue(MegaShulkerBoxBlock.FACING);
            blocks.add(new PackedBlock(relative(pos, anchor), chest ? Kind.MEGA_CHEST : Kind.MEGA_SHULKER_BOX,
                    blockFacing, stack));
        }
        for (BlockPos pos : footprint.tables()) {
            blocks.add(new PackedBlock(relative(pos, anchor), Kind.CRAFTING_TABLE, Direction.NORTH, ItemStack.EMPTY));
        }
        for (BlockPos pos : footprint.furnaces()) {
            BlockState state = level.getBlockState(pos);
            if (!(level.getBlockEntity(pos) instanceof MegaFurnaceBlockEntity be)) {
                continue;
            }
            ItemStack stack = be.toItemStack(ModRegistries.MEGA_FURNACE_ITEM);
            totalItems += countItems(stack);
            blocks.add(new PackedBlock(relative(pos, anchor), Kind.MEGA_FURNACE,
                    state.getValue(MegaFurnaceStates.FACING), stack));
        }

        for (BlockPos pos : footprint.storage()) {
            level.removeBlock(pos, false);
        }
        for (BlockPos pos : footprint.tables()) {
            level.removeBlock(pos, false);
        }
        for (BlockPos pos : footprint.furnaces()) {
            level.removeBlock(pos, false);
        }

        wrench.set(ModRegistries.PACKED_NETWORK, new PackedStorageNetwork(facing, totalItems, blocks));
        level.playSound(null, clicked, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6F, 1.4F);
        if (player instanceof ServerPlayer serverPlayer) {
            ModTriggers.PACK_NETWORK.trigger(serverPlayer);
        }
        return Outcome.ok(footprint.furnaces().isEmpty()
                ? message("packed", footprint.storage().size(), footprint.tables().size())
                : message("packed_furnaces", footprint.storage().size(), footprint.tables().size(), footprint.furnaces().size()));
    }

    // --- Placement ----------------------------------------------------------

    /**
     * Places the packed network with its pickup anchor on {@code anchor}, rotated from the pickup
     * facing to {@code facing}. Validates every target first; a partial placement is rolled back.
     */
    public static Outcome place(ServerLevel level, BlockPos anchor, Direction facing, ItemStack wrench) {
        PackedStorageNetwork packed = wrench.get(ModRegistries.PACKED_NETWORK);
        if (packed == null) {
            return Outcome.pass();
        }
        int turns = NetworkTransform.quarterTurns(horizontalIndex(packed.pickupFacing()), horizontalIndex(facing));
        Rotation rotation = Rotation.values()[turns];

        int yLift = packed.yLift();
        List<PlannedBlock> plan = new ArrayList<>(packed.blocks().size());
        for (PackedBlock block : packed.blocks()) {
            BlockPos target = anchor.offset(block.offset().rotate(rotation)).above(yLift);
            BlockState newState = stateFor(block.kind());
            if (!canOccupy(level, target, newState)) {
                return Outcome.fail(message("blocked", target.getX(), target.getY(), target.getZ()));
            }
            plan.add(new PlannedBlock(target, block.kind(), rotation.rotate(block.facing()), block.stack()));
        }

        List<BlockPos> placed = new ArrayList<>(plan.size());
        for (PlannedBlock step : plan) {
            boolean ok = switch (step.kind()) {
                case MEGA_CHEST -> MegaChestPlacement.placeFromItem(level, step.pos(), step.stack(), step.facing());
                case MEGA_SHULKER_BOX -> MegaChestPlacement.placeShulkerFromItem(
                        level, step.pos(), step.stack(), step.facing());
                case CRAFTING_TABLE -> level.setBlock(
                        step.pos(), Blocks.CRAFTING_TABLE.defaultBlockState(), Block.UPDATE_ALL);
                case MEGA_FURNACE -> MegaChestPlacement.placeFurnaceFromItem(level, step.pos(), step.stack(), step.facing());
            };
            if (!ok) {
                // Roll back so the network never ends up half placed; the wrench stays packed.
                for (BlockPos done : placed) {
                    level.removeBlock(done, false);
                }
                return Outcome.fail(message("place_failed"));
            }
            placed.add(step.pos());
        }

        wrench.remove(ModRegistries.PACKED_NETWORK);
        level.playSound(null, anchor, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
        return Outcome.ok(packed.furnaceCount() == 0
                ? message("placed", packed.storageCount(), packed.tableCount())
                : message("placed_furnaces", packed.storageCount(), packed.tableCount(), packed.furnaceCount()));
    }

    // --- Helpers ------------------------------------------------------------

    private static Component message(String key, Object... args) {
        return Component.translatable("message.portablemegachest.wrench." + key, args);
    }

    private record PlannedBlock(BlockPos pos, Kind kind, Direction facing, ItemStack stack) {}

    private static boolean canOccupy(ServerLevel level, BlockPos target, BlockState newState) {
        return level.isInValidBounds(target)
                && level.isLoaded(target)
                && level.getBlockState(target).canBeReplaced()
                && level.isUnobstructed(newState, target, CollisionContext.empty());
    }

    private static BlockState stateFor(Kind kind) {
        return switch (kind) {
            case MEGA_CHEST -> ModRegistries.MEGA_CHEST.defaultBlockState();
            case MEGA_SHULKER_BOX -> ModRegistries.MEGA_SHULKER_BOX.defaultBlockState();
            case CRAFTING_TABLE -> Blocks.CRAFTING_TABLE.defaultBlockState();
            case MEGA_FURNACE -> ModRegistries.MEGA_FURNACE.defaultBlockState();
        };
    }

    private static int horizontalIndex(Direction direction) {
        return NetworkTransform.horizontalIndex(direction.getStepX(), direction.getStepZ());
    }

    private static BlockPos relative(BlockPos pos, BlockPos anchor) {
        return new BlockPos(pos.getX() - anchor.getX(), pos.getY() - anchor.getY(), pos.getZ() - anchor.getZ());
    }

    /**
     * Same stack a sneak-pickup would produce: block state plus the block entity's contents and lock.
     * Built directly because Fabric's chest and shulker clone overrides are protected.
     */
    private static ItemStack cloneStack(ServerLevel level, BlockPos pos, BlockState state, boolean chest) {
        if (chest) {
            ItemStack stack = ModRegistries.MEGA_CHEST_ITEM.getDefaultInstance();
            MegaChestBlock.applyStateToItem(stack, state);
            if (level.getBlockEntity(pos) instanceof MegaChestBlockEntity be) {
                be.writeToItem(stack);
            }
            return stack;
        }
        ItemStack stack = ModRegistries.MEGA_SHULKER_BOX_ITEM.getDefaultInstance();
        MegaShulkerBoxBlock.applyStateToItem(stack, state);
        if (level.getBlockEntity(pos) instanceof MegaShulkerBoxBlockEntity be) {
            be.writeToItem(stack);
        }
        return stack;
    }

    private static boolean isLocked(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof MegaStorageBlockEntity mega && mega.isLocked();
    }

    private static int countItems(ItemStack stack) {
        int total = 0;
        for (MegaContents.SlotStack entry : stack.getOrDefault(ModRegistries.MEGA_CONTENTS, MegaContents.EMPTY).items()) {
            total += entry.stack().getCount();
        }
        for (ItemStackTemplate item : stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems()) {
            total += item.count();
        }
        return total;
    }
}
