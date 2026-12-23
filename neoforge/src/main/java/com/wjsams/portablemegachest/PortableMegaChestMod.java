package com.wjsams.portablemegachest;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaEnderChestBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaFurnaceBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaShulkerBoxBlockEntity;
import com.wjsams.portablemegachest.config.ModConfig;
import com.wjsams.portablemegachest.gametest.ModGameTests;
import com.wjsams.portablemegachest.network.NetworkInputHandler;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;

@Mod(PortableMegaChestMod.MOD_ID)
public class PortableMegaChestMod {
    public static final String MOD_ID = "portablemegachest";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PortableMegaChestMod(IEventBus modEventBus, ModContainer modContainer) {
        ModRegistries.register(modEventBus);
        ModGameTests.register(modEventBus);
        modEventBus.addListener(this::registerCapabilities);
        modContainer.registerConfig(Type.SYNCED, ModConfig.SPEC);
        LOGGER.info("Portable Mega Chest loaded");
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Hoppers / pipes insert and extract through this capability.
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                ModRegistries.MEGA_CHEST_BE.get(),
                (MegaChestBlockEntity be, @Nullable Direction side) -> be.isLocked() ? null : be.getInventory()
        );
        event.registerBlock(
                Capabilities.Item.BLOCK,
                (level, pos, state, be, side) -> {
                    if (be instanceof MegaChestBlockEntity mega && !mega.isLocked()) {
                        return mega.getInventory();
                    }
                    return null;
                },
                ModRegistries.MEGA_CHEST.get()
        );

        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                ModRegistries.MEGA_ENDER_CHEST_BE.get(),
                (MegaEnderChestBlockEntity be, @Nullable Direction side) ->
                        be.isLocked() ? null : be.getOwnerInventory()
        );
        event.registerBlock(
                Capabilities.Item.BLOCK,
                (level, pos, state, be, side) -> {
                    if (be instanceof MegaEnderChestBlockEntity ender && !ender.isLocked()) {
                        return ender.getOwnerInventory();
                    }
                    return null;
                },
                ModRegistries.MEGA_ENDER_CHEST.get()
        );

        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                ModRegistries.MEGA_SHULKER_BOX_BE.get(),
                (MegaShulkerBoxBlockEntity be, @Nullable Direction side) -> be.isLocked() ? null : be.getInventory()
        );
        event.registerBlock(
                Capabilities.Item.BLOCK,
                (level, pos, state, be, side) -> {
                    if (be instanceof MegaShulkerBoxBlockEntity shulker && !shulker.isLocked()) {
                        return shulker.getInventory();
                    }
                    return null;
                },
                ModRegistries.MEGA_SHULKER_BOX.get()
        );

        // Hoppers / pipes pointed at a networked crafting table fill the whole network (insert only).
        event.registerBlock(
                Capabilities.Item.BLOCK,
                (level, pos, state, be, side) -> NetworkInputHandler.forTable(level, pos, side),
                Blocks.CRAFTING_TABLE
        );

        // Sided like a vanilla furnace: top = lane inputs, sides = fuel, bottom = output.
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                ModRegistries.MEGA_FURNACE_BE.get(),
                (MegaFurnaceBlockEntity be, @Nullable Direction side) ->
                        be.isLocked() ? null : new WorldlyContainerWrapper(be, side)
        );
    }
}
