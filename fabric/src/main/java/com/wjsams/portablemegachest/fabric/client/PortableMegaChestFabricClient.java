package com.wjsams.portablemegachest.fabric.client;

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
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.CommonColors;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.state.BlockState;

public class PortableMegaChestFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        registerMenuScreen(ModRegistries.MEGA_CHEST_MENU, MegaChestScreen::new);
        registerMenuScreen(ModRegistries.MEGA_CRAFTING_CONSOLE, MegaCraftingConsoleScreen::new);
        registerMenuScreen(ModRegistries.MEGA_FURNACE_MENU, FabricMegaFurnaceScreen::new);
        registerMenuScreen(ModRegistries.SMELTING_FILTER_MENU, SmeltingFilterScreen::new);

        MegaHandbookItem.setClientOpener(MegaHandbookScreen::open);

        registerBlockColors();
        registerItemTintSources();
        registerLidRenderers();
        WrenchGhostClient.register();

        ClientPlayNetworking.registerGlobalReceiver(ConsoleStockPacket.TYPE, (packet, context) -> {
            context.client().execute(() -> {
                if (context.player().containerMenu instanceof MegaCraftingConsoleMenu menu) {
                    menu.setClientCraftingStock(packet.stacks());
                    context.player().getInventory().setChanged();
                }
            });
        });
    }

    /**
     * Vanilla 26.4 removed the public two-arg {@code MenuScreens.register}; screen constructors now
     * live in the {@code BuiltInClientRegistries.MENU_SCREEN} registry keyed by the menu type's id.
     * Fabric keeps that registry writable through client init, so we register directly here,
     * mirroring the (now private) vanilla {@code MenuScreens.register} logic.
     */
    @SuppressWarnings("unchecked")
    private static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void registerMenuScreen(
            MenuType<? extends M> menuType, MenuScreens.ScreenConstructor<M, U> constructor) {
        ResourceKey<MenuScreens.ScreenConstructor<?, ?>> key = ResourceKey.create(
                ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(menuType));
        Registry.register(
                (WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN,
                key, constructor);
    }

    /**
     * Vanilla 26.4 replaced {@code BlockEntityRenderers.register} with the
     * {@code BuiltInClientRegistries.BLOCK_ENTITY_RENDERER} registry keyed by the block entity type's id.
     */
    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity, S extends BlockEntityRenderState> void registerBlockEntityRenderer(
            BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
        ResourceKey<BlockEntityRendererProvider<?, ?>> key = ResourceKey.create(
                ClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type));
        Registry.register(
                (WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                key, provider);
    }

    private void registerLidRenderers() {
        MegaLidModels.register();
        registerBlockEntityRenderer(ModRegistries.MEGA_CHEST_BE, context -> new MegaLidRenderer<MegaChestBlockEntity>(
                be -> MegaLidModels.get(MegaLidModels.chestLid(be.getBlockState().getValue(MegaChestBlock.WOOD))),
                be -> new int[] {be.getTintColor()}));
        registerBlockEntityRenderer(ModRegistries.MEGA_ENDER_CHEST_BE, context -> new MegaLidRenderer<MegaEnderChestBlockEntity>(
                be -> MegaLidModels.get(MegaLidModels.ENDER_LID),
                be -> new int[] {be.getTintColor()}));
        // tintindex 0 = trim, tintindex 1 = shell
        registerBlockEntityRenderer(ModRegistries.MEGA_SHULKER_BOX_BE, context -> new MegaLidRenderer<MegaShulkerBoxBlockEntity>(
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
                return net.minecraft.util.ARGB.opaque(CommonColors.TEXTURE_TINT_COLORS.pick(net.minecraft.world.item.DyeColor.PURPLE));
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                if (level.getBlockEntity(pos) instanceof MegaShulkerBoxBlockEntity be) {
                    return be.getShellTintColor();
                }
                return net.minecraft.util.ARGB.opaque(CommonColors.TEXTURE_TINT_COLORS.pick(net.minecraft.world.item.DyeColor.PURPLE));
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

    /**
     * 26.4 moved item tint source codecs into {@code BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE}
     * (NeoForge uses DeferredRegister on the same key). Register before resource reload so
     * {@code assets/.../items/*.json} tint types like {@code portablemegachest:tier_or_dye} resolve.
     */
    private void registerItemTintSources() {
        registerItemTintSource("tier_or_dye", MegaChestItemTint.MAP_CODEC);
        registerItemTintSource("ender_diamond_or_dye", MegaEnderChestItemTint.MAP_CODEC);
        registerItemTintSource("shulker_trim_or_tier", MegaShulkerTrimItemTint.MAP_CODEC);
        registerItemTintSource("shulker_shell_or_purple", MegaShulkerShellItemTint.MAP_CODEC);
        registerItemTintSource("mega_wrench_tier", MegaWrenchItemTint.MAP_CODEC);
    }

    @SuppressWarnings("unchecked")
    private static void registerItemTintSource(String path, MapCodec<? extends ItemTintSource> codec) {
        ResourceKey<MapCodec<? extends ItemTintSource>> key = ResourceKey.create(
                ClientRegistries.ITEM_TINT_SOURCE_TYPE,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, path));
        Registry.register(
                (WritableRegistry<MapCodec<? extends ItemTintSource>>) BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE,
                key,
                codec);
    }
}
