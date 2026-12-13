package com.wjsams.portablemegachest.fabric.network;

import com.wjsams.portablemegachest.Constants;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ConsoleScrollPacket(int scrollRow) implements CustomPacketPayload {
    public static final Type<ConsoleScrollPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "console_scroll"));
    public static final StreamCodec<FriendlyByteBuf, ConsoleScrollPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ConsoleScrollPacket::scrollRow, ConsoleScrollPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
