package com.wjsams.portablemegachest.furnace;

/**
 * Slot layout, lane ladder, and network top-up targets for the Portable Mega Furnace.
 * Pure Java so unit tests can cover it without Minecraft on the classpath.
 */
public final class MegaFurnaceLayout {
    /** Netherite lanes; the container always reserves this many input slots. */
    public static final int MAX_LANES = 13;
    public static final int OUTPUT_SLOTS = 9;

    public static final int SLOT_INPUT_START = 0;
    public static final int SLOT_FUEL = SLOT_INPUT_START + MAX_LANES;
    public static final int SLOT_OUTPUT_START = SLOT_FUEL + 1;
    public static final int SLOT_FILTER = SLOT_OUTPUT_START + OUTPUT_SLOTS;
    public static final int CONTAINER_SIZE = SLOT_FILTER + 1;

    /** Fuel the furnace keeps in its fuel slot when it can pull from a network. */
    public static final int FUEL_TARGET = 16;
    /** Items the furnace keeps in each lane's input slot when it can pull from a network. */
    public static final int INPUT_TARGET = 8;
    /** Ticks between network pull/push passes (each pass rediscovers the network). */
    public static final int NETWORK_INTERVAL_TICKS = 20;

    // Container data indices synced to the menu.
    public static final int DATA_LANES = 0;
    public static final int DATA_LIT_TIME = 1;
    public static final int DATA_LIT_DURATION = 2;
    public static final int DATA_HAS_PASSCODE = 3;
    public static final int DATA_PROGRESS_START = 4;
    public static final int DATA_TOTAL_START = DATA_PROGRESS_START + MAX_LANES;
    public static final int DATA_COUNT = DATA_TOTAL_START + MAX_LANES;

    private MegaFurnaceLayout() {}

    /**
     * Lanes for a metal tier: its Fibonacci chest weight divided by 10
     * (copper 1, iron 2, gold 3, emerald 5, diamond 8, netherite 13).
     */
    public static int lanesFor(int chestEquivalent) {
        return Math.clamp(chestEquivalent / 10, 1, MAX_LANES);
    }

    public static boolean isInputSlot(int slot) {
        return slot >= SLOT_INPUT_START && slot < SLOT_INPUT_START + MAX_LANES;
    }

    public static boolean isOutputSlot(int slot) {
        return slot >= SLOT_OUTPUT_START && slot < SLOT_OUTPUT_START + OUTPUT_SLOTS;
    }
}
