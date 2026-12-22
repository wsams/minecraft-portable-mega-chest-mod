package com.wjsams.portablemegachest.item;

import java.util.Optional;
import java.util.function.Consumer;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.advancement.ModTriggers;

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
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Lodestone-style compass that points at a bound Mega Chest.
 * Uses {@link DataComponents#LODESTONE_TRACKER} so the vanilla needle model works,
 * but validates Mega Chests instead of lodestone POIs.
 */
public class MegaChestCompassItem extends Item {
    private static final Component BOUND_NAME = Component.translatable("item.portablemegachest.mega_chest_compass.bound");

    public MegaChestCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(DataComponents.LODESTONE_TRACKER) || super.isFoil(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        return stack.has(DataComponents.LODESTONE_TRACKER) ? BOUND_NAME : super.getName(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
        if (tracker == null || tracker.target().isEmpty()) {
            return;
        }
        GlobalPos target = tracker.target().get();
        if (target.dimension() != level.dimension()) {
            return;
        }
        BlockPos pos = target.pos();
        if (!level.isInWorldBounds(pos) || !level.isLoaded(pos)) {
            return;
        }
        BlockState at = level.getBlockState(pos);
        if (!at.is(ModRegistries.MEGA_CHEST.get())
                && !at.is(ModRegistries.MEGA_ENDER_CHEST.get())
                && !at.is(ModRegistries.MEGA_SHULKER_BOX.get())) {
            stack.remove(DataComponents.LODESTONE_TRACKER);
        }
    }

    @Override
    public void appendHoverText(
            ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
        if (tracker == null || tracker.target().isEmpty()) {
            tooltip.accept(Component.translatable("item.portablemegachest.mega_chest_compass.tooltip.unbound")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        GlobalPos target = tracker.target().get();
        BlockPos pos = target.pos();
        tooltip.accept(Component.translatable(
                        "item.portablemegachest.mega_chest_compass.tooltip.bound",
                        target.dimension().identifier().toString(),
                        pos.getX(),
                        pos.getY(),
                        pos.getZ())
                .withStyle(ChatFormatting.GRAY));
    }

    /** Bind this compass to a Mega Chest. Called from the block interaction path. */
    public static InteractionResult bindToChest(Level level, BlockPos pos, BlockState state, Player player, ItemStack stack) {
        if (!state.is(ModRegistries.MEGA_CHEST.get())
                && !state.is(ModRegistries.MEGA_ENDER_CHEST.get())
                && !state.is(ModRegistries.MEGA_SHULKER_BOX.get())) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel)) {
            return InteractionResult.SUCCESS;
        }
        LodestoneTracker target = new LodestoneTracker(Optional.of(GlobalPos.of(level.dimension(), pos.immutable())), true);
        stack.set(DataComponents.LODESTONE_TRACKER, target);
        level.playSound(null, pos, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendOverlayMessage(Component.translatable("message.portablemegachest.compass.bound"));
            ModTriggers.BIND_LOCATOR.trigger(serverPlayer);
        }
        return InteractionResult.SUCCESS;
    }
}
