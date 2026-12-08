package com.wjsams.portablemegachest.block;

import net.minecraft.util.StringRepresentable;

/**
 * Metal tier for Mega Chest capacity and undyed trim color.
 * Default slots are multipliers of a single chest (27), matching SPEC Milestone 0.
 */
public enum MegaChestTier implements StringRepresentable {
    COPPER("copper", "copper_ingot", 10, 0xFFB87333),
    IRON("iron", "iron_ingot", 20, 0xFFD8D8D8),
    GOLD("gold", "gold_ingot", 30, 0xFFE6B422),
    EMERALD("emerald", "emerald", 50, 0xFF2ECC71),
    DIAMOND("diamond", "diamond", 80, 0xFF5CDBCD),
    NETHERITE("netherite", "netherite_ingot", 130, 0xFF4C484C);

    public static final int SLOTS_PER_CHEST = 27;

    private final String name;
    private final String ingredientPath;
    private final int chestEquivalent;
    private final int defaultColor;

    MegaChestTier(String name, String ingredientPath, int chestEquivalent, int defaultColor) {
        this.name = name;
        this.ingredientPath = ingredientPath;
        this.chestEquivalent = chestEquivalent;
        this.defaultColor = defaultColor;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    /** Vanilla item id path used in the recipe (e.g. {@code gold_ingot}). */
    public String ingredientPath() {
        return this.ingredientPath;
    }

    /** How many vanilla single chests this tier is worth by default. */
    public int chestEquivalent() {
        return this.chestEquivalent;
    }

    public int defaultSlots() {
        return this.chestEquivalent * SLOTS_PER_CHEST;
    }

    /** Opaque ARGB for undyed metal trim. */
    public int defaultColor() {
        return this.defaultColor;
    }

    public String translationKey() {
        return "block.portablemegachest.mega_chest." + this.name;
    }
}
