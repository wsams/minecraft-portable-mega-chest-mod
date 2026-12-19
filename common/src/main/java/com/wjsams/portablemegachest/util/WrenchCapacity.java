package com.wjsams.portablemegachest.util;

/**
 * Carry limit for a Portable Mega Wrench tier.
 *
 * <p>Tier weights follow the Mega Chest Fibonacci ladder ({@code chestEquivalent} = 10, 20, 30,
 * 50, 80, 130). The top tier (netherite, 130) carries the full configured network cap. Every other
 * tier carries its proportional share, rounded to the nearest chest, and never less than one.
 * With the default cap of 32 this gives copper 2, iron 5, gold 7, emerald 12, diamond 20, netherite 32.
 */
public final class WrenchCapacity {
    private WrenchCapacity() {}

    /**
     * @param tierWeight     tier's {@code chestEquivalent}
     * @param topWeight      largest tier weight on the ladder (netherite, 130) that maps to the full cap
     * @param maxNetworkSize configured network cap in storage blocks
     */
    public static int limit(int tierWeight, int topWeight, int maxNetworkSize) {
        if (topWeight <= 0) {
            return Math.max(1, maxNetworkSize);
        }
        long scaled = (long) maxNetworkSize * tierWeight;
        long rounded = (scaled + topWeight / 2L) / topWeight;
        return (int) Math.max(1L, Math.min(maxNetworkSize, rounded));
    }
}
