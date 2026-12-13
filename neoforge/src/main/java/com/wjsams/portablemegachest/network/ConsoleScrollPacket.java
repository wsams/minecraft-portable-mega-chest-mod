package com.wjsams.portablemegachest.network;

import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.menu.MegaCraftingConsoleMenu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ConsoleScrollPacket(int scrollRow) implements CustomPacketPayload {
    public static final Type<ConsoleScrollPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PortableMegaChestMod.MOD_ID, "console_scroll"));

    public static final StreamCodec<FriendlyByteBuf, ConsoleScrollPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ConsoleScrollPacket::scrollRow,
            ConsoleScrollPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ConsoleScrollPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player.containerMenu instanceof MegaCraftingConsoleMenu menu) {
                menu.setScrollRow(packet.scrollRow());
            }
        });
    }
}
