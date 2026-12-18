package com.wjsams.portablemegachest.block;

import net.minecraft.world.entity.player.Player;

/**
 * Placed Mega storage block entity with an animated lid. Server side counts viewers of the
 * block's own GUI; client side advances {@link #lid()} from the synced viewer count.
 */
public interface MegaLidHost {
    /** Block event id carrying the viewer count, same as vanilla chests and shulker boxes. */
    int LID_EVENT = 1;

    MegaLidTracker lidTracker();

    default void startOpen(Player player) {
        lidTracker().startOpen(player);
    }

    default void stopOpen(Player player) {
        lidTracker().stopOpen(player);
    }

    default MegaLidAnimation lid() {
        return lidTracker().lid();
    }
}
