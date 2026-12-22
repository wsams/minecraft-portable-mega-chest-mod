package com.wjsams.portablemegachest.fabric.client;

import java.lang.reflect.Field;
import java.util.List;

import com.mojang.serialization.MapCodec;
import com.wjsams.portablemegachest.Constants;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.fabric.block.MegaChestBlock;
import com.wjsams.portablemegachest.fabric.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.fabric.block.MegaEnderChestBlock;
import com.wjsams.portablemegachest.fabric.blockentity.MegaEnderChestBlockEntity;
import com.wjsams.portablemegachest.fabric.blockentity.MegaFurnaceBlockEntity;
import com.wjsams.portablemegachest.fabric.blockentity.MegaShulkerBoxBlockEntity;
import com.wjsams.portablemegachest.fabric.menu.MegaCraftingConsoleMenu;
import com.wjsams.portablemegachest.fabric.network.ConsoleStockPacket;
import com.wjsams.portablemegachest.furnace.MegaFurnaceStates;
import com.wjsams.portablemegachest.furnace.client.SmeltingFilterScreen;
import com.wjsams.portablemegachest.guide.MegaHandbookItem;
import com.wjsams.portablemegachest.guide.client.MegaHandbookScreen;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.state.BlockState;

public class PortableMegaChestFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModRegistries.MEGA_CHEST_MENU, MegaChestScreen::new);
        MenuScreens.register(ModRegistries.MEGA_CRAFTING_CONSOLE, MegaCraftingConsoleScreen::new);
        MenuScreens.register(ModRegistries.MEGA_FURNACE_MENU, FabricMegaFurnaceScreen::new);
        MenuScreens.register(ModRegistries.SMELTING_FILTER_MENU, SmeltingFilterScreen::new);

        MegaHandbookItem.setClientOpener(MegaHandbookScreen::open);

        registerBlockColors();
        registerItemTintSources();
        WrenchGhostClient.register();
        registerLidRenderers();

        ClientPlayNetworking.registerGlobalReceiver(ConsoleStockPacket.TYPE, (packet, context) -> {
            context.client().execute(() -> {
                if (context.player().containerMenu instanceof MegaCraftingConsoleMenu menu) {
                    menu.setClientCraftingStock(packet.stacks());
                    context.player().getInventory().setChanged();
                }
            });
        });
    }

    private void registerLidRenderers() {
        MegaLidModels.register();
        BlockEntityRenderers.register(ModRegistries.MEGA_CHEST_BE, context -> new MegaLidRenderer<MegaChestBlockEntity>(
                be -> MegaLidModels.get(MegaLidModels.chestLid(be.getBlockState().getValue(MegaChestBlock.WOOD))),
                be -> new int[] {be.getTintColor()}));
        BlockEntityRenderers.register(ModRegistries.MEGA_ENDER_CHEST_BE, context -> new MegaLidRenderer<MegaEnderChestBlockEntity>(
                be -> MegaLidModels.get(MegaLidModels.ENDER_LID),
                be -> new int[] {be.getTintColor()}));
        // tintindex 0 = trim, tintindex 1 = shell
        BlockEntityRenderers.register(ModRegistries.MEGA_SHULKER_BOX_BE, context -> new MegaLidRenderer<MegaShulkerBoxBlockEntity>(
                be -> MegaLidModels.get(MegaLidModels.SHULKER_LID),
                be -> new int[] {be.getTrimTintColor(), be.getShellTintColor()}));
    }

    private void registerBlockColors() {
        BlockTintSource chestTint = new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return state.getValue(MegaChestBlock.TIER).defaultColor();
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                if (level.getBlockEntity(pos) instanceof MegaChestBlockEntity be) {
                    return be.getTintColor();
                }
                return state.getValue(MegaChestBlock.TIER).defaultColor();
            }
        };
        BlockColorRegistry.register(List.of(chestTint), ModRegistries.MEGA_CHEST);

        BlockTintSource enderTint = new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return state.getValue(MegaEnderChestBlock.TIER).defaultColor();
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                if (level.getBlockEntity(pos) instanceof MegaEnderChestBlockEntity be) {
                    return be.getTintColor();
                }
                return state.getValue(MegaEnderChestBlock.TIER).defaultColor();
            }
        };
        BlockColorRegistry.register(List.of(enderTint), ModRegistries.MEGA_ENDER_CHEST);

        BlockTintSource shulkerTrimTint = new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return state.getValue(com.wjsams.portablemegachest.fabric.block.MegaShulkerBoxBlock.TIER).defaultColor();
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                if (level.getBlockEntity(pos) instanceof MegaShulkerBoxBlockEntity be) {
                    return be.getTrimTintColor();
                }
                return state.getValue(com.wjsams.portablemegachest.fabric.block.MegaShulkerBoxBlock.TIER).defaultColor();
            }
        };
        BlockTintSource shulkerShellTint = new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return net.minecraft.util.ARGB.opaque(net.minecraft.world.item.DyeColor.PURPLE.getTextureDiffuseColor());
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                if (level.getBlockEntity(pos) instanceof MegaShulkerBoxBlockEntity be) {
                    return be.getShellTintColor();
                }
                return net.minecraft.util.ARGB.opaque(net.minecraft.world.item.DyeColor.PURPLE.getTextureDiffuseColor());
            }
        };
        BlockColorRegistry.register(List.of(shulkerTrimTint, shulkerShellTint), ModRegistries.MEGA_SHULKER_BOX);

        BlockTintSource furnaceTrimTint = new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return state.getValue(MegaFurnaceStates.TIER).defaultColor();
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                if (level.getBlockEntity(pos) instanceof MegaFurnaceBlockEntity be) {
                    return be.getTrimTintColor();
                }
                return state.getValue(MegaFurnaceStates.TIER).defaultColor();
            }
        };
        BlockColorRegistry.register(List.of(furnaceTrimTint), ModRegistries.MEGA_FURNACE);
    }

    @SuppressWarnings("unchecked")
    private void registerItemTintSources() {
        try {
            Class<?> clazz = Class.forName("net.minecraft.client.color.item.ItemTintSources");
            Field mapperField = clazz.getDeclaredField("ID_MAPPER");
            mapperField.setAccessible(true);
            ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ItemTintSource>> mapper =
                    (ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ItemTintSource>>) mapperField.get(null);
            mapper.put(
                    Identifier.fromNamespaceAndPath(Constants.MOD_ID, "tier_or_dye"),
                    MegaChestItemTint.MAP_CODEC);
            mapper.put(
                    Identifier.fromNamespaceAndPath(Constants.MOD_ID, "ender_diamond_or_dye"),
                    MegaEnderChestItemTint.MAP_CODEC);
            mapper.put(
                    Identifier.fromNamespaceAndPath(Constants.MOD_ID, "shulker_trim_or_tier"),
                    MegaShulkerTrimItemTint.MAP_CODEC);
            mapper.put(
                    Identifier.fromNamespaceAndPath(Constants.MOD_ID, "shulker_shell_or_purple"),
                    MegaShulkerShellItemTint.MAP_CODEC);
            mapper.put(
                    Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_wrench_tier"),
                    MegaWrenchItemTint.MAP_CODEC);
        } catch (ReflectiveOperationException e) {
            Constants.LOG.warn("Failed to register item tint sources", e);
        }
    }
}
