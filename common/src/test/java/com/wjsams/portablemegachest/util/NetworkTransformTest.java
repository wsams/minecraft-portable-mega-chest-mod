package com.wjsams.portablemegachest.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Spec: specs/mega-wrench.md — quarter-turn rotation of packed network offsets and facings. */
class NetworkTransformTest {
    private static final int NORTH = 0;
    private static final int EAST = 1;
    private static final int SOUTH = 2;
    private static final int WEST = 3;

    @Test
    void horizontalIndexIsClockwise() {
        assertEquals(NORTH, NetworkTransform.horizontalIndex(0, -1));
        assertEquals(EAST, NetworkTransform.horizontalIndex(1, 0));
        assertEquals(SOUTH, NetworkTransform.horizontalIndex(0, 1));
        assertEquals(WEST, NetworkTransform.horizontalIndex(-1, 0));
        assertEquals(-1, NetworkTransform.horizontalIndex(0, 0));
    }

    @Test
    void quarterTurnsCoverAllFacingPairs() {
        for (int from = 0; from < 4; from++) {
            for (int to = 0; to < 4; to++) {
                int turns = NetworkTransform.quarterTurns(from, to);
                assertEquals(to, NetworkTransform.rotatedIndex(from, turns));
            }
        }
    }

    @Test
    void singleClockwiseTurnMatchesVanillaDirection() {
        // North rotated clockwise becomes east, matching Direction.getClockWise().
        assertEquals(1, NetworkTransform.rotatedX(0, -1, 1));
        assertEquals(0, NetworkTransform.rotatedZ(0, -1, 1));
    }

    @Test
    void offsetsRotateAroundOriginForEveryTurn() {
        // An asymmetric offset (chest one block east, two blocks south of the anchor).
        int x = 1;
        int z = 2;
        assertRotation(x, z, 0, 1, 2);
        assertRotation(x, z, 1, -2, 1);
        assertRotation(x, z, 2, -1, -2);
        assertRotation(x, z, 3, 2, -1);
        assertRotation(x, z, 4, 1, 2);
    }

    @Test
    void offsetRotationStaysInStepWithFacingRotation() {
        // Rotating the vector of each horizontal direction must land on the rotated direction.
        int[][] steps = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        for (int index = 0; index < 4; index++) {
            for (int turns = 0; turns < 4; turns++) {
                int rx = NetworkTransform.rotatedX(steps[index][0], steps[index][1], turns);
                int rz = NetworkTransform.rotatedZ(steps[index][0], steps[index][1], turns);
                assertEquals(NetworkTransform.rotatedIndex(index, turns),
                        NetworkTransform.horizontalIndex(rx, rz),
                        "index=" + index + " turns=" + turns);
            }
        }
    }

    private static void assertRotation(int x, int z, int turns, int expectedX, int expectedZ) {
        assertEquals(expectedX, NetworkTransform.rotatedX(x, z, turns), "x turns=" + turns);
        assertEquals(expectedZ, NetworkTransform.rotatedZ(x, z, turns), "z turns=" + turns);
    }
}
