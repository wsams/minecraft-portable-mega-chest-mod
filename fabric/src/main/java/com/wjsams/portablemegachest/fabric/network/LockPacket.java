package com.wjsams.portablemegachest.fabric.network;

import com.wjsams.portablemegachest.Constants;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record LockPacket(String code) implements CustomPacketPayload {
    public static final Type<LockPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "lock"));
    public static final StreamCodec<FriendlyByteBuf, LockPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, LockPacket::code, LockPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
