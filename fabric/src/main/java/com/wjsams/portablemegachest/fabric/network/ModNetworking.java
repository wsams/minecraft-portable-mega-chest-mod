package com.wjsams.portablemegachest.fabric.network;

import com.wjsams.portablemegachest.advancement.ModTriggers;
import com.wjsams.portablemegachest.fabric.menu.MegaChestMenu;
import com.wjsams.portablemegachest.fabric.menu.MegaCraftingConsoleMenu;
import com.wjsams.portablemegachest.menu.MegaLockMenu;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class ModNetworking {
    private ModNetworking() {}

    public static void registerServer() {
        PayloadTypeRegistry.serverboundPlay().register(ScrollPacket.TYPE, ScrollPacket.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SearchPacket.TYPE, SearchPacket.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SortPacket.TYPE, SortPacket.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(LockPacket.TYPE, LockPacket.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ClearLockPacket.TYPE, ClearLockPacket.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ConsoleScrollPacket.TYPE, ConsoleScrollPacket.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ConsoleSearchPacket.TYPE, ConsoleSearchPacket.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(MenuResyncPacket.TYPE, MenuResyncPacket.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ConsoleStockPacket.TYPE, ConsoleStockPacket.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ScrollPacket.TYPE, (packet, context) -> {
            context.server().execute(() -> {
                if (context.player().containerMenu instanceof MegaChestMenu menu) {
                    menu.setScrollRow(packet.scrollRow());
                }
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(SearchPacket.TYPE, (packet, context) -> {
            context.server().execute(() -> {
                if (context.player().containerMenu instanceof MegaChestMenu menu) {
                    menu.setSearchQuery(packet.query());
                }
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(SortPacket.TYPE, (packet, context) -> {
            context.server().execute(() -> {
                if (context.player().containerMenu instanceof MegaChestMenu menu) {
                    menu.sortInventory();
                }
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(LockPacket.TYPE, (packet, context) -> {
            context.server().execute(() -> {
                if (context.player().containerMenu instanceof MegaLockMenu menu) {
                    menu.lockChest(packet.code());
                    if (!packet.code().isBlank()) {
                        ModTriggers.LOCK_STORAGE.trigger(context.player());
                    }
                }
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(ClearLockPacket.TYPE, (packet, context) -> {
            context.server().execute(() -> {
                if (context.player().containerMenu instanceof MegaLockMenu menu) {
                    menu.clearLock();
                }
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(ConsoleScrollPacket.TYPE, (packet, context) -> {
            context.server().execute(() -> {
                if (context.player().containerMenu instanceof MegaCraftingConsoleMenu menu) {
                    menu.setScrollRow(packet.scrollRow());
                }
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(ConsoleSearchPacket.TYPE, (packet, context) -> {
            context.server().execute(() -> {
                if (context.player().containerMenu instanceof MegaCraftingConsoleMenu menu) {
                    menu.setSearchQuery(packet.query());
                }
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(MenuResyncPacket.TYPE, (packet, context) -> {
            context.server().execute(() -> {
                var menu = context.player().containerMenu;
                if (menu instanceof MegaChestMenu || menu instanceof MegaCraftingConsoleMenu) {
                    menu.sendAllDataToRemote();
                }
            });
        });
    }
}
