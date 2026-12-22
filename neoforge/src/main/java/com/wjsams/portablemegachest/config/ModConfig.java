package com.wjsams.portablemegachest.config;

import com.wjsams.portablemegachest.block.MegaChestTier;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ModConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static {
        BUILDER.comment("Inventory size per Mega Chest tier (slots). 27 = one vanilla chest.")
                .push("tiers");
    }

    public static final ModConfigSpec.IntValue COPPER_SLOTS = BUILDER
            .comment("Copper Mega Chest slots (default 270 = 10 chests).")
            .defineInRange("copperSlots", MegaChestTier.COPPER.defaultSlots(), 27, 5400);
    public static final ModConfigSpec.IntValue IRON_SLOTS = BUILDER
            .comment("Iron Mega Chest slots (default 540 = 20 chests).")
            .defineInRange("ironSlots", MegaChestTier.IRON.defaultSlots(), 27, 5400);
    public static final ModConfigSpec.IntValue GOLD_SLOTS = BUILDER
            .comment("Gold Mega Chest slots (default 810 = 30 chests).")
            .defineInRange("goldSlots", MegaChestTier.GOLD.defaultSlots(), 27, 5400);
    public static final ModConfigSpec.IntValue EMERALD_SLOTS = BUILDER
            .comment("Emerald Mega Chest slots (default 1350 = 50 chests).")
            .defineInRange("emeraldSlots", MegaChestTier.EMERALD.defaultSlots(), 27, 5400);
    public static final ModConfigSpec.IntValue DIAMOND_SLOTS = BUILDER
            .comment("Diamond Mega Chest slots (default 2160 = 80 chests).")
            .defineInRange("diamondSlots", MegaChestTier.DIAMOND.defaultSlots(), 27, 5400);
    public static final ModConfigSpec.IntValue NETHERITE_SLOTS = BUILDER
            .comment("Netherite Mega Chest slots (default 3510 = 130 chests).")
            .defineInRange("netheriteSlots", MegaChestTier.NETHERITE.defaultSlots(), 27, 5400);

    static {
        BUILDER.pop();
        BUILDER.comment("Storage network (crafting-table console).").push("network");
    }

    public static final ModConfigSpec.IntValue MAX_NETWORK_SIZE = BUILDER
            .comment("Max Mega Chests in one network (crafting tables bridge but do not count). Default 32.")
            .defineInRange("maxNetworkSize", 32, 1, 64);

    static {
        BUILDER.pop();
        BUILDER.comment("Death behavior.").push("death");
    }

    public static final ModConfigSpec.BooleanValue DEATH_PLACE_CHESTS = BUILDER
            .comment(
                    "When a player dies carrying Mega Chests, place them on a safe nearby block and put one bound Mega Chest Map per chest into their inventory on respawn. Other death drops are unchanged. If no safe spot is found, that chest still drops as an item. Default true.")
            .define("deathPlaceChests", true);

    static {
        BUILDER.pop();
        BUILDER.comment("Portable Mega Handbook.").push("guide");
    }

    public static final ModConfigSpec.BooleanValue GIVE_HANDBOOK_ON_FIRST_JOIN = BUILDER
            .comment(
                    "Give each player one Portable Mega Handbook the first time they join a world. Players can always craft another (book + chest). Default true.")
            .define("giveHandbookOnFirstJoin", true);

    static {
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    static {
        MegaChestConfig.setAccess(new MegaChestConfig.Access() {
            @Override
            public int slotsFor(MegaChestTier tier) {
                return ModConfig.slotsFor(tier);
            }

            @Override
            public int maxNetworkSize() {
                return ModConfig.maxNetworkSize();
            }

            @Override
            public boolean deathPlaceChests() {
                return ModConfig.deathPlaceChests();
            }

            @Override
            public boolean giveHandbookOnFirstJoin() {
                return ModConfig.giveHandbookOnFirstJoin();
            }
        });
    }

    private ModConfig() {}

    public static int slotsFor(MegaChestTier tier) {
        return switch (tier) {
            case COPPER -> COPPER_SLOTS.getAsInt();
            case IRON -> IRON_SLOTS.getAsInt();
            case GOLD -> GOLD_SLOTS.getAsInt();
            case EMERALD -> EMERALD_SLOTS.getAsInt();
            case DIAMOND -> DIAMOND_SLOTS.getAsInt();
            case NETHERITE -> NETHERITE_SLOTS.getAsInt();
        };
    }

    public static int maxNetworkSize() {
        return MAX_NETWORK_SIZE.getAsInt();
    }

    public static boolean deathPlaceChests() {
        return DEATH_PLACE_CHESTS.getAsBoolean();
    }

    public static boolean giveHandbookOnFirstJoin() {
        return GIVE_HANDBOOK_ON_FIRST_JOIN.getAsBoolean();
    }
}
