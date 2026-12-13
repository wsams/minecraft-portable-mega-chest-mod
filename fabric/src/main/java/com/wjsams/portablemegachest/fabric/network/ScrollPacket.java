package com.wjsams.portablemegachest.fabric.network;

import com.wjsams.portablemegachest.Constants;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ScrollPacket(int scrollRow) implements CustomPacketPayload {
    public static final Type<ScrollPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "scroll"));
    public static final StreamCodec<FriendlyByteBuf, ScrollPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ScrollPacket::scrollRow, ScrollPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
