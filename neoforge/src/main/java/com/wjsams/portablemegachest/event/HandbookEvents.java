package com.wjsams.portablemegachest.event;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.guide.HandbookGift;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = PortableMegaChestMod.MOD_ID)
public final class HandbookEvents {
    private HandbookEvents() {}

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HandbookGift.onJoin(player, ModRegistries.MEGA_HANDBOOK.get());
        }
    }
}
