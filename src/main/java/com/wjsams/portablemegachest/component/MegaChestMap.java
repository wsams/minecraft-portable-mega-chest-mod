package com.wjsams.portablemegachest.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** Bound Mega Chest location stored on a Mega Chest Map item. */
public record MegaChestMap(GlobalPos target) {
    public static final Codec<MegaChestMap> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.fieldOf("target").forGetter(MegaChestMap::target)
    ).apply(instance, MegaChestMap::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MegaChestMap> STREAM_CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, MegaChestMap::target,
            MegaChestMap::new
    );
}
