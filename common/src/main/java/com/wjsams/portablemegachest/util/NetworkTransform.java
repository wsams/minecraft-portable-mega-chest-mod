package com.wjsams.portablemegachest.util;

/**
 * Pure quarter-turn math for rotating a packed storage network around its anchor.
 *
 * <p>Horizontal directions are indexed clockwise as seen from above:
 * {@code NORTH=0, EAST=1, SOUTH=2, WEST=3}. A single clockwise quarter turn maps
 * {@code (x, z) -> (-z, x)}, which matches vanilla {@code BlockPos.rotate(CLOCKWISE_90)}
 * and {@code Direction.getClockWise()}. Loader code converts to vanilla {@code Rotation}
 * by index (0..3 = NONE, CLOCKWISE_90, CLOCKWISE_180, COUNTERCLOCKWISE_90).
 *
 * <p>Kept free of Minecraft types so the rotation rules stay unit-testable.
 */
public final class NetworkTransform {
    private NetworkTransform() {}

    /** Clockwise index of a horizontal step vector, or {@code -1} for non-horizontal steps. */
    public static int horizontalIndex(int stepX, int stepZ) {
        if (stepX == 0 && stepZ == -1) {
            return 0; // north
        }
        if (stepX == 1 && stepZ == 0) {
            return 1; // east
        }
        if (stepX == 0 && stepZ == 1) {
            return 2; // south
        }
        if (stepX == -1 && stepZ == 0) {
            return 3; // west
        }
        return -1;
    }

    /** Clockwise quarter turns (0..3) needed to rotate {@code fromIndex} onto {@code toIndex}. */
    public static int quarterTurns(int fromIndex, int toIndex) {
        return Math.floorMod(toIndex - fromIndex, 4);
    }

    /** X component of {@code (x, z)} after {@code turns} clockwise quarter turns. */
    public static int rotatedX(int x, int z, int turns) {
        int rx = x;
        int rz = z;
        for (int i = 0; i < Math.floorMod(turns, 4); i++) {
            int nx = -rz;
            int nz = rx;
            rx = nx;
            rz = nz;
        }
        return rx;
    }

    /** Z component of {@code (x, z)} after {@code turns} clockwise quarter turns. */
    public static int rotatedZ(int x, int z, int turns) {
        int rx = x;
        int rz = z;
        for (int i = 0; i < Math.floorMod(turns, 4); i++) {
            int nx = -rz;
            int nz = rx;
            rx = nx;
            rz = nz;
        }
        return rz;
    }

    /** Horizontal index after {@code turns} clockwise quarter turns. */
    public static int rotatedIndex(int index, int turns) {
        return Math.floorMod(index + turns, 4);
    }
}
