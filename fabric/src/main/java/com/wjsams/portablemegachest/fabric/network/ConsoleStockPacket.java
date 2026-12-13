package com.wjsams.portablemegachest.fabric.network;

import java.util.List;

import com.wjsams.portablemegachest.Constants;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public record ConsoleStockPacket(List<ItemStack> stacks) implements CustomPacketPayload {
    public static final Type<ConsoleStockPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "console_stock"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConsoleStockPacket> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_LIST_STREAM_CODEC, ConsoleStockPacket::stacks, ConsoleStockPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
