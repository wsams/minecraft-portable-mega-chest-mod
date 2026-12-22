package com.wjsams.portablemegachest.network;

import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.advancement.ModTriggers;
import com.wjsams.portablemegachest.menu.MegaLockMenu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Lock the open Mega Chest; empty code reuses the existing passcode. */
public record LockPacket(String code) implements CustomPacketPayload {
    public static final Type<LockPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PortableMegaChestMod.MOD_ID, "lock"));

    public static final StreamCodec<FriendlyByteBuf, LockPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, LockPacket::code,
            LockPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LockPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player.containerMenu instanceof MegaLockMenu menu) {
                menu.lockChest(packet.code());
                if (!packet.code().isBlank() && player instanceof ServerPlayer serverPlayer) {
                    ModTriggers.LOCK_STORAGE.trigger(serverPlayer);
                }
            }
        });
    }
}
