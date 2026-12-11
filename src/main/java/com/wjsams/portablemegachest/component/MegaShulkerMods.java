package com.wjsams.portablemegachest.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Optional stackable upgrades on a Portable Mega Shulker Box. */
public record MegaShulkerMods(boolean vacuum, boolean nesting) {
    public static final MegaShulkerMods NONE = new MegaShulkerMods(false, false);

    public static final Codec<MegaShulkerMods> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("vacuum", false).forGetter(MegaShulkerMods::vacuum),
            Codec.BOOL.optionalFieldOf("nesting", false).forGetter(MegaShulkerMods::nesting)
    ).apply(instance, MegaShulkerMods::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MegaShulkerMods> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, MegaShulkerMods::vacuum,
            ByteBufCodecs.BOOL, MegaShulkerMods::nesting,
            MegaShulkerMods::new
    );

    public MegaShulkerMods withVacuum(boolean value) {
        return new MegaShulkerMods(value, nesting);
    }

    public MegaShulkerMods withNesting(boolean value) {
        return new MegaShulkerMods(vacuum, value);
    }

    public boolean hasAny() {
        return vacuum || nesting;
    }
}
