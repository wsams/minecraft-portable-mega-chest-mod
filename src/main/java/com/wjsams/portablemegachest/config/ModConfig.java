package com.wjsams.portablemegachest.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ModConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue SLOT_COUNT = BUILDER
            .comment("Number of inventory slots in a Mega Chest. 27 = one chest, 2700 = 100 chests.")
            .defineInRange("slotCount", 2700, 27, 5400);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private ModConfig() {}

    public static int slotCount() {
        return SLOT_COUNT.getAsInt();
    }
}
