package com.wjsams.portablemegachest.item;

import java.util.function.Consumer;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.advancement.ModTriggers;
import com.wjsams.portablemegachest.component.MegaChestMap;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;

/**
 * Treasure-map-style tracker that marks a bound Mega Chest with a red X.
 * Extends {@link MapItem} so NeoForge map data lookup and held-map rendering work.
 */
public class MegaChestMapItem extends MapItem {
    private static final byte ZOOM = 2;
    private static final Component BOUND_NAME = Component.translatable("item.portablemegachest.mega_chest_map.bound");
    private static final Component WRENCH_CACHE_NAME =
            Component.translatable("item.portablemegachest.mega_chest_map.wrench_cache");

    public MegaChestMapItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModRegistries.MEGA_CHEST_MAP.get()) || super.isFoil(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        MegaChestMap bound = stack.get(ModRegistries.MEGA_CHEST_MAP.get());
        if (bound == null) {
            return super.getName(stack);
        }
        return bound.wrenchCache() ? WRENCH_CACHE_NAME : BOUND_NAME;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        MegaChestMap bound = stack.get(ModRegistries.MEGA_CHEST_MAP.get());
        if (bound != null) {
            GlobalPos target = bound.target();
            if (target.dimension() == level.dimension()) {
                BlockPos pos = target.pos();
                if (level.isInWorldBounds(pos) && level.isLoaded(pos)) {
                    if (!stillTargets(bound, level.getBlockState(pos))) {
                        clearBinding(stack);
                    }
                }
            }
        }
        super.inventoryTick(stack, level, owner, slot);
    }

    @Override
    public void appendHoverText(
            ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        MegaChestMap bound = stack.get(ModRegistries.MEGA_CHEST_MAP.get());
        if (bound == null) {
            tooltip.accept(Component.translatable("item.portablemegachest.mega_chest_map.tooltip.unbound")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        GlobalPos target = bound.target();
        BlockPos pos = target.pos();
        tooltip.accept(Component.translatable(
                        "item.portablemegachest.mega_chest_map.tooltip.bound",
                        target.dimension().identifier().toString(),
                        pos.getX(),
                        pos.getY(),
                        pos.getZ())
                .withStyle(ChatFormatting.GRAY));
        if (bound.wrenchCache()) {
            tooltip.accept(Component.translatable("item.portablemegachest.mega_chest_map.tooltip.wrench_cache")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /** Wrench-cache maps follow the vanilla chest holding the wrenches; normal maps follow Mega blocks. */
    private static boolean stillTargets(MegaChestMap bound, BlockState at) {
        if (bound.wrenchCache()) {
            return at.is(Blocks.CHEST);
        }
        return at.is(ModRegistries.MEGA_CHEST.get())
                || at.is(ModRegistries.MEGA_ENDER_CHEST.get())
                || at.is(ModRegistries.MEGA_SHULKER_BOX.get());
    }

    /** Bind this map to a Mega Chest. Called from the block interaction path. */
    public static InteractionResult bindToChest(Level level, BlockPos pos, BlockState state, Player player, ItemStack stack) {
        if (!state.is(ModRegistries.MEGA_CHEST.get())
                && !state.is(ModRegistries.MEGA_ENDER_CHEST.get())
                && !state.is(ModRegistries.MEGA_SHULKER_BOX.get())) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        bindMapData(serverLevel, pos, stack);
        level.playSound(null, pos, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendOverlayMessage(Component.translatable("message.portablemegachest.map.bound"));
            ModTriggers.BIND_LOCATOR.trigger(serverPlayer);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Programmatic bind (no sound / overlay). Used when creating death-drop maps
     * after a Mega Chest has already been placed in the world.
     */
    public static void bindMapData(ServerLevel level, BlockPos pos, ItemStack stack) {
        MapItem.applyNewSavedData(level, stack, pos.getX(), pos.getZ(), ZOOM, true, true);
        MapItem.renderBiomePreviewMap(level, stack);
        MapItemSavedData.addTargetDecoration(stack, pos, "+", MapDecorationTypes.RED_X);
        lockMap(stack, level);
        stack.set(ModRegistries.MEGA_CHEST_MAP.get(), new MegaChestMap(GlobalPos.of(level.dimension(), pos.immutable())));
    }

    /**
     * Death-only bind for the vanilla chest that caches packed Mega Wrenches. There is no
     * manual path to this binding: {@link #bindToChest} only accepts Mega blocks.
     */
    public static void bindWrenchCacheMap(ServerLevel level, BlockPos pos, ItemStack stack) {
        bindMapData(level, pos, stack);
        stack.set(ModRegistries.MEGA_CHEST_MAP.get(), new MegaChestMap(GlobalPos.of(level.dimension(), pos.immutable()), true));
    }

    private static void lockMap(ItemStack map, ServerLevel level) {
        MapItemSavedData mapData = MapItem.getSavedData(map, level);
        if (mapData == null) {
            return;
        }
        MapId id = level.getFreeMapId();
        level.setMapData(id, mapData.locked());
        map.set(DataComponents.MAP_ID, id);
    }

    private static void clearBinding(ItemStack stack) {
        stack.remove(ModRegistries.MEGA_CHEST_MAP.get());
        stack.remove(DataComponents.MAP_ID);
        stack.set(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY);
    }
}
