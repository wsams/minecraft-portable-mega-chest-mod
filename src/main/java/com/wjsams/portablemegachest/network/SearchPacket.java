package com.wjsams.portablemegachest.network;

import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.menu.MegaChestMenu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SearchPacket(String query) implements CustomPacketPayload {
    public static final Type<SearchPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PortableMegaChestMod.MOD_ID, "search"));

    public static final StreamCodec<FriendlyByteBuf, SearchPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SearchPacket::query,
            SearchPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SearchPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player.containerMenu instanceof MegaChestMenu menu) {
                menu.setSearchQuery(packet.query());
            }
        });
    }
}
