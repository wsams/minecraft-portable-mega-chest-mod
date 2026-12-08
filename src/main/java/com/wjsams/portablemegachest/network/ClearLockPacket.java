package com.wjsams.portablemegachest.network;

import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.menu.MegaChestMenu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Clear the passcode on the open Mega Chest. */
public record ClearLockPacket() implements CustomPacketPayload {
    public static final Type<ClearLockPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PortableMegaChestMod.MOD_ID, "clear_lock"));

    public static final StreamCodec<FriendlyByteBuf, ClearLockPacket> STREAM_CODEC =
            StreamCodec.unit(new ClearLockPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ClearLockPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player.containerMenu instanceof MegaChestMenu menu) {
                menu.clearLock();
            }
        });
    }
}