package com.wjsams.portablemegachest.config;

import com.wjsams.portablemegachest.block.MegaChestTier;

/**
 * Loader-agnostic config façade. NeoForge backs this with ModConfigSpec; Fabric with its own file.
 */
public final class MegaChestConfig {
    private static Access ACCESS = Access.DEFAULTS;

    private MegaChestConfig() {}

    public static void setAccess(Access access) {
        ACCESS = access == null ? Access.DEFAULTS : access;
    }

    public static int slotsFor(MegaChestTier tier) {
        return ACCESS.slotsFor(tier);
    }

    public static int maxNetworkSize() {
        return ACCESS.maxNetworkSize();
    }

    public static boolean deathPlaceChests() {
        return ACCESS.deathPlaceChests();
    }

    public static boolean giveHandbookOnFirstJoin() {
        return ACCESS.giveHandbookOnFirstJoin();
    }

    public interface Access {
        Access DEFAULTS = new Access() {
            @Override
            public int slotsFor(MegaChestTier tier) {
                return tier.defaultSlots();
            }

            @Override
            public int maxNetworkSize() {
                return 32;
            }

            @Override
            public boolean deathPlaceChests() {
                return true;
            }
        };

        int slotsFor(MegaChestTier tier);

        int maxNetworkSize();

        boolean deathPlaceChests();

        default boolean giveHandbookOnFirstJoin() {
            return true;
        }
    }
}
