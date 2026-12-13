package com.wjsams.portablemegachest.fabric.network;

import com.wjsams.portablemegachest.Constants;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ClearLockPacket() implements CustomPacketPayload {
    public static final Type<ClearLockPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "clear_lock"));
    public static final StreamCodec<FriendlyByteBuf, ClearLockPacket> STREAM_CODEC = StreamCodec.unit(new ClearLockPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
