package com.wjsams.portablemegachest.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Spec: lock-passcode.md — MegaLock normalize / empty / locked rules. */
class MegaLockTest {
    @Test
    void emptyConstantIsUnlocked() {
        assertEquals("", MegaLock.EMPTY.passcode());
        assertFalse(MegaLock.EMPTY.locked());
        assertFalse(MegaLock.EMPTY.hasPasscode());
    }

    @Test
    void normalizeTrimsAndCapsLength() {
        assertEquals("", MegaLock.normalize(null));
        assertEquals("", MegaLock.normalize("   "));
        assertEquals("abc", MegaLock.normalize("  abc  "));
        assertEquals("x".repeat(MegaLock.MAX_PASSCODE_LENGTH),
                MegaLock.normalize("x".repeat(MegaLock.MAX_PASSCODE_LENGTH + 10)));
    }

    @Test
    void emptyPasscodeForcesUnlocked() {
        MegaLock lock = new MegaLock("", true);
        assertFalse(lock.locked());
        assertFalse(lock.hasPasscode());
    }

    @Test
    void nonEmptyPasscodeCanBeLocked() {
        MegaLock lock = new MegaLock("secret", true);
        assertTrue(lock.hasPasscode());
        assertTrue(lock.locked());
        assertEquals("secret", lock.passcode());
    }

    @Test
    void constructorNormalizesPasscode() {
        MegaLock lock = new MegaLock("  pin  ", false);
        assertEquals("pin", lock.passcode());
        assertFalse(lock.locked());
    }

    @Test
    void maxPasscodeLengthIsThirtyTwo() {
        assertEquals(32, MegaLock.MAX_PASSCODE_LENGTH);
    }

    @Test
    void unlockedWithPasscodeStillHasPasscode() {
        MegaLock lock = new MegaLock("pin", false);
        assertTrue(lock.hasPasscode());
        assertFalse(lock.locked());
    }
}
