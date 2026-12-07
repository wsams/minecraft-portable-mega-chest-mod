package com.wjsams.portablemegachest.network;

import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.menu.MegaChestMenu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SortPacket() implements CustomPacketPayload {
    public static final Type<SortPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PortableMegaChestMod.MOD_ID, "sort"));

    public static final StreamCodec<FriendlyByteBuf, SortPacket> STREAM_CODEC = StreamCodec.unit(new SortPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SortPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player.containerMenu instanceof MegaChestMenu menu) {
                menu.sortInventory();
            }
        });
    }
}
