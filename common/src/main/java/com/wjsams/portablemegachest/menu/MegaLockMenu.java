package com.wjsams.portablemegachest.menu;

/** A menu whose host can be locked with a passcode from the GUI (lock and clear packets). */
public interface MegaLockMenu {
    void lockChest(String code);

    void clearLock();
}
