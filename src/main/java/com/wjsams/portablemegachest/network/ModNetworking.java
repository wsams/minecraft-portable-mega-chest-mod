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
    }
}
