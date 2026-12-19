package com.wjsams.portablemegachest.client;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.component.PackedStorageNetwork;
import com.wjsams.portablemegachest.util.NetworkTransform;
import com.wjsams.portablemegachest.util.WrenchGhostPreview;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Draws the 3D placement ghost of a packed Portable Mega Wrench. Gizmos are drained every client
 * tick, so the preview is submitted from the tick event rather than from a render callback.
 */
@EventBusSubscriber(modid = PortableMegaChestMod.MOD_ID, value = Dist.CLIENT)
public final class WrenchGhostClient {
    private WrenchGhostClient() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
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
            if (stack.is(ModRegistries.MEGA_WRENCH_ITEM.get())) {
                PackedStorageNetwork packed = stack.get(ModRegistries.PACKED_NETWORK.get());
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
