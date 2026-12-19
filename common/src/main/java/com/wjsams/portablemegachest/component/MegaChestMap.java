package com.wjsams.portablemegachest.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Bound location stored on a Mega Chest Map item. {@code wrenchCache} marks a death map that
 * points at the vanilla chest holding packed Mega Wrenches; only the death handler sets it.
 */
public record MegaChestMap(GlobalPos target, boolean wrenchCache) {
    public static final Codec<MegaChestMap> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.fieldOf("target").forGetter(MegaChestMap::target),
            Codec.BOOL.optionalFieldOf("wrench_cache", false).forGetter(MegaChestMap::wrenchCache)
    ).apply(instance, MegaChestMap::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MegaChestMap> STREAM_CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, MegaChestMap::target,
            ByteBufCodecs.BOOL, MegaChestMap::wrenchCache,
            MegaChestMap::new
    );

    public MegaChestMap(GlobalPos target) {
        this(target, false);
    }
}
