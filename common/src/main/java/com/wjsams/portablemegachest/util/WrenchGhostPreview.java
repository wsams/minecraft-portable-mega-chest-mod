package com.wjsams.portablemegachest.util;

import java.util.function.Predicate;

import com.wjsams.portablemegachest.component.PackedStorageNetwork;
import com.wjsams.portablemegachest.component.PackedStorageNetwork.PackedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;

/**
 * Client-side ghost of a packed network: one translucent box per target block, rotated to the
 * player's facing. Uses vanilla gizmos, which the client drains every tick, so callers must invoke
 * this from client tick code (NeoForge {@code ClientTickEvent.Post} / Fabric {@code END_CLIENT_TICK}).
 */
public final class WrenchGhostPreview {
    private static final int VALID_STROKE = 0xFF66FF66;
    private static final int VALID_FILL = 0x2266FF66;
    private static final int BLOCKED_STROKE = 0xFFFF5555;
    private static final int BLOCKED_FILL = 0x33FF5555;
    private static final float STROKE_WIDTH = 2.0F;

    private WrenchGhostPreview() {}

    /**
     * @param anchor   block that the network's offset {@code (0,0,0)} lands on
     * @param turns    clockwise quarter turns from the pickup facing to the current facing
     * @param canPlace true when the target position can accept the block (client-side estimate)
     */
    public static void draw(PackedStorageNetwork packed, BlockPos anchor, int turns, Predicate<BlockPos> canPlace) {
        int yLift = packed.yLift();
        for (PackedBlock block : packed.blocks()) {
            BlockPos offset = block.offset();
            int x = NetworkTransform.rotatedX(offset.getX(), offset.getZ(), turns);
            int z = NetworkTransform.rotatedZ(offset.getX(), offset.getZ(), turns);
            BlockPos target = anchor.offset(x, offset.getY() + yLift, z);
            boolean ok = canPlace.test(target);
            Gizmos.cuboid(
                    new AABB(target),
                    ok
                            ? GizmoStyle.strokeAndFill(VALID_STROKE, STROKE_WIDTH, VALID_FILL)
                            : GizmoStyle.strokeAndFill(BLOCKED_STROKE, STROKE_WIDTH, BLOCKED_FILL));
        }
    }
}
