package com.wjsams.portablemegachest.client;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.PortableMegaChestMod;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = PortableMegaChestMod.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = PortableMegaChestMod.MOD_ID, value = Dist.CLIENT)
public class ClientModEvents {
    public ClientModEvents(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModRegistries.MEGA_CHEST_MENU.get(), MegaChestScreen::new);
    }
}
