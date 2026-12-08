package com.wjsams.portablemegachest.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import com.wjsams.portablemegachest.PortableMegaChestMod;

@EventBusSubscriber(modid = PortableMegaChestMod.MOD_ID)
public final class ModNetworking {
    private ModNetworking() {}

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ScrollPacket.TYPE, ScrollPacket.STREAM_CODEC, ScrollPacket::handle);
        registrar.playToServer(SortPacket.TYPE, SortPacket.STREAM_CODEC, SortPacket::handle);
        registrar.playToServer(SearchPacket.TYPE, SearchPacket.STREAM_CODEC, SearchPacket::handle);
        registrar.playToServer(LockPacket.TYPE, LockPacket.STREAM_CODEC, LockPacket::handle);
        registrar.playToServer(ClearLockPacket.TYPE, ClearLockPacket.STREAM_CODEC, ClearLockPacket::handle);
        registrar.playToServer(ConsoleScrollPacket.TYPE, ConsoleScrollPacket.STREAM_CODEC, ConsoleScrollPacket::handle);
        registrar.playToServer(ConsoleSearchPacket.TYPE, ConsoleSearchPacket.STREAM_CODEC, ConsoleSearchPacket::handle);
        registrar.playToClient(ConsoleStockPacket.TYPE, ConsoleStockPacket.STREAM_CODEC, ConsoleStockPacket::handle);
    }
}
