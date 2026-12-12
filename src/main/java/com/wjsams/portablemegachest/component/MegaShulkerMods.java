package com.wjsams.portablemegachest.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Optional stackable upgrades on a Portable Mega Shulker Box. */
public record MegaShulkerMods(boolean vacuum, boolean nesting, boolean vacuumEnabled, boolean nestingEnabled) {
    public static final MegaShulkerMods NONE = new MegaShulkerMods(false, false, true, true);

    public static final Codec<MegaShulkerMods> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("vacuum", false).forGetter(MegaShulkerMods::vacuum),
            Codec.BOOL.optionalFieldOf("nesting", false).forGetter(MegaShulkerMods::nesting),
            Codec.BOOL.optionalFieldOf("vacuum_enabled", true).forGetter(MegaShulkerMods::vacuumEnabled),
            Codec.BOOL.optionalFieldOf("nesting_enabled", true).forGetter(MegaShulkerMods::nestingEnabled)
    ).apply(instance, MegaShulkerMods::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MegaShulkerMods> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, MegaShulkerMods::vacuum,
            ByteBufCodecs.BOOL, MegaShulkerMods::nesting,
            ByteBufCodecs.BOOL, MegaShulkerMods::vacuumEnabled,
            ByteBufCodecs.BOOL, MegaShulkerMods::nestingEnabled,
            MegaShulkerMods::new
    );

    /** Install or clear vacuum; newly installing enables it. */
    public MegaShulkerMods withVacuum(boolean value) {
        if (!value) {
            return new MegaShulkerMods(false, nesting, vacuumEnabled, nestingEnabled);
        }
        return new MegaShulkerMods(true, nesting, vacuum ? vacuumEnabled : true, nestingEnabled);
    }

    /** Install or clear nesting; newly installing enables it. */
    public MegaShulkerMods withNesting(boolean value) {
        if (!value) {
            return new MegaShulkerMods(vacuum, false, vacuumEnabled, nestingEnabled);
        }
        return new MegaShulkerMods(vacuum, true, vacuumEnabled, nesting ? nestingEnabled : true);
    }

    public MegaShulkerMods toggleVacuumEnabled() {
        if (!vacuum) {
            return this;
        }
        return new MegaShulkerMods(vacuum, nesting, !vacuumEnabled, nestingEnabled);
    }

    public MegaShulkerMods toggleNestingEnabled() {
        if (!nesting) {
            return this;
        }
        return new MegaShulkerMods(vacuum, nesting, vacuumEnabled, !nestingEnabled);
    }

    public boolean vacuumActive() {
        return vacuum && vacuumEnabled;
    }

    public boolean nestingActive() {
        return nesting && nestingEnabled;
    }

    public boolean hasAny() {
        return vacuum || nesting;
    }
}
