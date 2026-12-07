package com.wjsams.portablemegachest.client;

import java.util.List;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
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

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.BlockTintSources event) {
        BlockTintSource tint = new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return MegaChestBlockEntity.DEFAULT_COLOR;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                if (level.getBlockEntity(pos) instanceof MegaChestBlockEntity be) {
                    return be.getTintColor();
                }
                return MegaChestBlockEntity.DEFAULT_COLOR;
            }
        };
        event.register(List.of(tint), ModRegistries.MEGA_CHEST.get());
    }
}
