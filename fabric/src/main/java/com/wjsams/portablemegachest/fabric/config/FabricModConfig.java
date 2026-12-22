package com.wjsams.portablemegachest.fabric.config;

import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.config.MegaChestConfig;

/**
 * Fabric config: uses defaults from MegaChestConfig.Access.DEFAULTS.
 * A JSON config file could be added later; for now this wires the defaults.
 */
public final class FabricModConfig {
    private FabricModConfig() {}

    public static void init() {
        MegaChestConfig.setAccess(new MegaChestConfig.Access() {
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

            @Override
            public boolean giveHandbookOnFirstJoin() {
                return true;
            }
        });
    }
}
