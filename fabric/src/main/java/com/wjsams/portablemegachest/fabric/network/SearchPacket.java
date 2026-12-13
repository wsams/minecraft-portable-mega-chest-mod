package com.wjsams.portablemegachest.fabric.network;

import com.wjsams.portablemegachest.Constants;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SearchPacket(String query) implements CustomPacketPayload {
    public static final Type<SearchPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "search"));
    public static final StreamCodec<FriendlyByteBuf, SearchPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SearchPacket::query, SearchPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
