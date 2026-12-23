package com.wjsams.portablemegachest.fabric;

import com.wjsams.portablemegachest.Constants;
import com.wjsams.portablemegachest.fabric.config.FabricModConfig;
import com.wjsams.portablemegachest.fabric.event.CraftingTableConsoleEvents;
import com.wjsams.portablemegachest.fabric.event.MegaChestDeathEvents;
import com.wjsams.portablemegachest.fabric.network.ModNetworking;
import com.wjsams.portablemegachest.fabric.network.NetworkInputStorage;
import com.wjsams.portablemegachest.fabric.recipe.ModRecipes;
import com.wjsams.portablemegachest.fabric.storage.MegaEnderInventories;
import com.wjsams.portablemegachest.guide.HandbookGift;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.SimpleContainer;

public class PortableMegaChestFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        FabricModConfig.init();
        ModRegistries.register();
        ModRecipes.register();
        ModNetworking.registerServer();
        CraftingTableConsoleEvents.register();
        MegaChestDeathEvents.register();
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                HandbookGift.onJoin(handler.getPlayer(), ModRegistries.MEGA_HANDBOOK));
        registerItemStorage();
        Constants.LOG.info("Portable Mega Chest (Fabric) loaded");
    }

    private void registerItemStorage() {
        ItemStorage.SIDED.registerForBlockEntity(
                (be, side) -> {
                    if (be.isLocked()) return null;
                    return ContainerStorage.of(be.getContainer(), side);
                },
                ModRegistries.MEGA_CHEST_BE);

        ItemStorage.SIDED.registerForBlockEntity(
                (be, side) -> {
                    if (be.isLocked()) return null;
                    if (!(be.getLevel() instanceof ServerLevel serverLevel)) return null;
                    java.util.UUID owner = be.getOwner();
                    if (owner == null) return null;
                    SimpleContainer container = MegaEnderInventories.get(serverLevel).getContainer(owner);
                    return ContainerStorage.of(container, side);
                },
                ModRegistries.MEGA_ENDER_CHEST_BE);

        ItemStorage.SIDED.registerForBlockEntity(
                (be, side) -> {
                    if (be.isLocked()) return null;
                    return ContainerStorage.of(be.getContainer(), side);
                },
                ModRegistries.MEGA_SHULKER_BOX_BE);

        // Hoppers / pipes pointed at a networked crafting table fill the whole network (insert only).
        ItemStorage.SIDED.registerForBlocks(
                (world, pos, state, be, side) -> NetworkInputStorage.forTable(world, pos, side),
                Blocks.CRAFTING_TABLE);

        // Sided like a vanilla furnace: top = lane inputs, sides = fuel, bottom = output.
        ItemStorage.SIDED.registerForBlockEntity(
                (be, side) -> be.isLocked() ? null : ContainerStorage.of(be, side),
                ModRegistries.MEGA_FURNACE_BE);
    }
}
