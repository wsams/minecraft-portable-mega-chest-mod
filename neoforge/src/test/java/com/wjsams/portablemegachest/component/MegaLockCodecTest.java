package com.wjsams.portablemegachest.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

/** Spec: lock-passcode.md — MegaLock codec + empty-passcode unlock invariant. */
class MegaLockCodecTest {
    @Test
    void maxPasscodeLengthIsThirtyTwo() {
        assertEquals(32, MegaLock.MAX_PASSCODE_LENGTH);
    }

    @Test
    void codecRoundTrip() {
        MegaLock original = new MegaLock("hunter2", true);
        var encoded = MegaLock.CODEC.encodeStart(JsonOps.INSTANCE, original).getOrThrow();
        MegaLock decoded = MegaLock.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        assertEquals(original, decoded);
        assertTrue(decoded.locked());
    }

    @Test
    void codecEmptyPasscodeForcesUnlockedEvenIfJsonSaysLocked() {
        JsonObject json = new JsonObject();
        json.addProperty("passcode", "");
        json.addProperty("locked", true);
        MegaLock decoded = MegaLock.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertFalse(decoded.locked());
        assertFalse(decoded.hasPasscode());
    }

    @Test
    void codecMissingFieldsDefaultToEmptyUnlocked() {
        JsonObject json = new JsonObject();
        MegaLock decoded = MegaLock.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(MegaLock.EMPTY, decoded);
    }
}
