package com.wjsams.portablemegachest.block;

import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Viewer counting + lid sync for a placed Mega storage block, built on vanilla
 * {@link ContainerOpenersCounter}. Open/close sounds play once on the first viewer / last viewer.
 * The owning block must call {@link #recheck()} from its scheduled {@code tick}.
 */
public final class MegaLidTracker {
    private final BlockEntity blockEntity;
    private final MegaLidAnimation lid;
    private final ContainerOpenersCounter counter;

    public MegaLidTracker(
            BlockEntity blockEntity,
            MegaLidAnimation.Style style,
            SoundEvent openSound,
            SoundEvent closeSound,
            Predicate<Player> isViewing) {
        this.blockEntity = blockEntity;
        this.lid = new MegaLidAnimation(style);
        this.counter = new ContainerOpenersCounter() {
            @Override
            protected void onOpen(Level level, BlockPos pos, BlockState state) {
                playSound(level, pos, openSound);
            }

            @Override
            protected void onClose(Level level, BlockPos pos, BlockState state) {
                playSound(level, pos, closeSound);
            }

            @Override
            protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int previous, int current) {
                level.blockEvent(pos, state.getBlock(), MegaLidHost.LID_EVENT, current);
            }

            @Override
            public boolean isOwnContainer(Player player) {
                return isViewing.test(player);
            }
        };
    }

    private static void playSound(Level level, BlockPos pos, SoundEvent sound) {
        level.playSound(
                null,
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                sound,
                SoundSource.BLOCKS,
                0.5F,
                level.getRandom().nextFloat() * 0.1F + 0.9F);
    }

    public MegaLidAnimation lid() {
        return lid;
    }

    public int openerCount() {
        return counter.getOpenerCount();
    }

    public void startOpen(Player player) {
        Level level = blockEntity.getLevel();
        if (level != null && !blockEntity.isRemoved() && !player.isSpectator()) {
            counter.incrementOpeners(
                    player, level, blockEntity.getBlockPos(), blockEntity.getBlockState(),
                    player.getContainerInteractionRange());
        }
    }

    public void stopOpen(Player player) {
        Level level = blockEntity.getLevel();
        if (level != null && !blockEntity.isRemoved() && !player.isSpectator()) {
            counter.decrementOpeners(player, level, blockEntity.getBlockPos(), blockEntity.getBlockState());
        }
    }

    /** Server: drop viewers that disconnected or walked away. */
    public void recheck() {
        Level level = blockEntity.getLevel();
        if (level != null && !blockEntity.isRemoved()) {
            counter.recheckOpeners(level, blockEntity.getBlockPos(), blockEntity.getBlockState());
        }
    }

    /** Client: handle the synced viewer count; returns true when the event was ours. */
    public boolean triggerEvent(int id, int data) {
        if (id != MegaLidHost.LID_EVENT) {
            return false;
        }
        lid.setOpen(data > 0);
        return true;
    }
}
