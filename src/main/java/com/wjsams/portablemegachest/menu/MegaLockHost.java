package com.wjsams.portablemegachest.menu;

/**
 * Lock/passcode surface shared by Mega Chest and Mega Ender Chest menus.
 */
public interface MegaLockHost {
    boolean hasPasscode();

    boolean lockWith(String newCode);

    void clearLock();

    void markStorageChanged();
}
