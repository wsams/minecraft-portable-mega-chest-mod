package com.wjsams.portablemegachest.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Passcode + locked flag stored on the Mega Chest item when picked up. */
public record MegaLock(String passcode, boolean locked) {
    public static final MegaLock EMPTY = new MegaLock("", false);
    public static final int MAX_PASSCODE_LENGTH = 32;

    public static final Codec<MegaLock> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("passcode", "").forGetter(MegaLock::passcode),
            Codec.BOOL.optionalFieldOf("locked", false).forGetter(MegaLock::locked)
    ).apply(instance, MegaLock::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MegaLock> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, MegaLock::passcode,
            ByteBufCodecs.BOOL, MegaLock::locked,
            MegaLock::new
    );

    public MegaLock {
        passcode = normalize(passcode);
        if (passcode.isEmpty()) {
            locked = false;
        }
    }

    public boolean hasPasscode() {
        return !passcode.isEmpty();
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.length() > MAX_PASSCODE_LENGTH) {
            return trimmed.substring(0, MAX_PASSCODE_LENGTH);
        }
        return trimmed;
    }
}
