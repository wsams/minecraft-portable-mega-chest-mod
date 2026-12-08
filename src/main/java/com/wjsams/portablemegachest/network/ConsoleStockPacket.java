package com.wjsams.portablemegachest.network;

import java.util.List;

import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.menu.MegaCraftingConsoleMenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Full network crafting totals, so the recipe book can see more than the player inventory. */
public record ConsoleStockPacket(List<ItemStack> stacks) implements CustomPacketPayload {
    public static final Type<ConsoleStockPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PortableMegaChestMod.MOD_ID, "console_stock"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConsoleStockPacket> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_LIST_STREAM_CODEC, ConsoleStockPacket::stacks,
            ConsoleStockPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ConsoleStockPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player.containerMenu instanceof MegaCraftingConsoleMenu menu) {
                menu.setClientCraftingStock(packet.stacks());
                // Recipe book rescans on the next tick when this counter changes.
                player.getInventory().setChanged();
            }
        });
    }
}
