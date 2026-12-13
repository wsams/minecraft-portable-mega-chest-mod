package com.wjsams.portablemegachest.block;

import net.minecraft.util.StringRepresentable;

/**
 * Plank species used for the Mega Chest wood body. Matches {@code #minecraft:planks}.
 */
public enum MegaChestWood implements StringRepresentable {
    OAK("oak"),
    SPRUCE("spruce"),
    BIRCH("birch"),
    JUNGLE("jungle"),
    ACACIA("acacia"),
    DARK_OAK("dark_oak"),
    MANGROVE("mangrove"),
    CHERRY("cherry"),
    BAMBOO("bamboo"),
    CRIMSON("crimson"),
    WARPED("warped"),
    PALE_OAK("pale_oak"),
    POPLAR("poplar");

    private final String name;

    MegaChestWood(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    /** Vanilla plank block/item id path, e.g. {@code cherry_planks}. */
    public String plankId() {
        return this.name + "_planks";
    }
}
