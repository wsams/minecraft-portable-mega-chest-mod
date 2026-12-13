package com.wjsams.portablemegachest.fabric.network;

import com.wjsams.portablemegachest.Constants;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SortPacket() implements CustomPacketPayload {
    public static final Type<SortPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "sort"));
    public static final StreamCodec<FriendlyByteBuf, SortPacket> STREAM_CODEC = StreamCodec.unit(new SortPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
