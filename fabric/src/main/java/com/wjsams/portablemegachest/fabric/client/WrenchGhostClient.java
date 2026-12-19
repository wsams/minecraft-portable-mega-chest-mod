package com.wjsams.portablemegachest.fabric.client;

import com.wjsams.portablemegachest.component.PackedStorageNetwork;
import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.util.NetworkTransform;
import com.wjsams.portablemegachest.util.WrenchGhostPreview;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Draws the 3D placement ghost of a packed Portable Mega Wrench. Gizmos are drained every client
 * tick, so the preview is submitted from the tick callback rather than from a render callback.
 */
public final class WrenchGhostClient {
    private WrenchGhostClient() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(WrenchGhostClient::tick);
    }

    private static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null) {
            return;
        }
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        PackedStorageNetwork packed = packedInHand(player);
        if (packed == null) {
            return;
        }

        // Same anchor rule as placement: replaceable targets (grass, snow) take the block itself.
        BlockPos anchor = hit.getBlockPos();
        if (!level.getBlockState(anchor).canBeReplaced()) {
            anchor = anchor.relative(hit.getDirection());
        }
        Direction facing = player.getDirection();
        int turns = NetworkTransform.quarterTurns(
                horizontalIndex(packed.pickupFacing()), horizontalIndex(facing));

        WrenchGhostPreview.draw(packed, anchor, turns, pos -> level.getBlockState(pos).canBeReplaced());
    }

    private static PackedStorageNetwork packedInHand(LocalPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(ModRegistries.MEGA_WRENCH_ITEM)) {
                PackedStorageNetwork packed = stack.get(ModRegistries.PACKED_NETWORK);
                if (packed != null) {
                    return packed;
                }
            }
        }
        return null;
    }

    private static int horizontalIndex(Direction direction) {
        return NetworkTransform.horizontalIndex(direction.getStepX(), direction.getStepZ());
    }
}
