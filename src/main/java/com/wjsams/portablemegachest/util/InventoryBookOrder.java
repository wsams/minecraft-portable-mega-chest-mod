package com.wjsams.portablemegachest.util;

/**
 * Player inventory traversal that matches the on-screen layout: main storage top-left
 * left-to-right, top-to-bottom, then the hotbar left-to-right.
 *
 * <p>Matches {@code Inventory}: hotbar {@code 0..8}, main 3×9 {@code 9..35}
 * ({@code SELECTION_SIZE=9}, {@code INVENTORY_SIZE=36}). Offhand and armor are excluded.
 */
public final class InventoryBookOrder {
    /** Same as {@code Inventory.SELECTION_SIZE}. */
    public static final int HOTBAR_SIZE = 9;
    /** Same as {@code Inventory.INVENTORY_SIZE}. */
    public static final int MAIN_AND_HOTBAR_SIZE = 36;

    private static final int[] MAIN_THEN_HOTBAR;

    static {
        int[] order = new int[MAIN_AND_HOTBAR_SIZE];
        int i = 0;
        for (int slot = HOTBAR_SIZE; slot < MAIN_AND_HOTBAR_SIZE; slot++) {
            order[i++] = slot;
        }
        for (int slot = 0; slot < HOTBAR_SIZE; slot++) {
            order[i++] = slot;
        }
        MAIN_THEN_HOTBAR = order;
    }

    private InventoryBookOrder() {}

    /** Slots in GUI book order: main inventory (9–35), then hotbar (0–8). */
    public static int[] mainThenHotbar() {
        return MAIN_THEN_HOTBAR.clone();
    }

    /** Same order as {@link #mainThenHotbar()} without allocating a copy. */
    public static int[] mainThenHotbarShared() {
        return MAIN_THEN_HOTBAR;
    }
}
