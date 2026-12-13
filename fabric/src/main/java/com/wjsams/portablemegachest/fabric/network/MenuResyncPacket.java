package com.wjsams.portablemegachest.fabric.network;

import com.wjsams.portablemegachest.Constants;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client asks the server to re-send the open menu's full slot/data state.
 * Works around ExtendedMenuType open races where the initial inventory sync
 * can arrive before the client menu exists, leaving remoteSlots stuck "in sync"
 * while the client still shows empty scrolling slots.
 */
public record MenuResyncPacket() implements CustomPacketPayload {
    public static final Type<MenuResyncPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "menu_resync"));
    public static final StreamCodec<FriendlyByteBuf, MenuResyncPacket> STREAM_CODEC =
            StreamCodec.unit(new MenuResyncPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
