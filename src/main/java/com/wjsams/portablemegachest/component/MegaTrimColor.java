package com.wjsams.portablemegachest.component;

import com.mojang.serialization.Codec;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/** RGB trim dye for Mega Shulker metal/lock (separate from shell {@code DYED_COLOR}). */
public record MegaTrimColor(int rgb) {
    public static final Codec<MegaTrimColor> CODEC = ExtraCodecs.RGB_COLOR_CODEC.xmap(MegaTrimColor::new, MegaTrimColor::rgb);
    public static final StreamCodec<RegistryFriendlyByteBuf, MegaTrimColor> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, MegaTrimColor::rgb,
            MegaTrimColor::new
    );
}
