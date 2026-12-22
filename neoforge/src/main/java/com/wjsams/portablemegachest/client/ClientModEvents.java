package com.wjsams.portablemegachest.client;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.block.MegaChestBlock;
import com.wjsams.portablemegachest.block.MegaEnderChestBlock;
import com.wjsams.portablemegachest.block.MegaShulkerBoxBlock;
import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaEnderChestBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaFurnaceBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaShulkerBoxBlockEntity;
import com.wjsams.portablemegachest.furnace.MegaFurnaceStates;
import com.wjsams.portablemegachest.furnace.client.SmeltingFilterScreen;
import com.wjsams.portablemegachest.guide.MegaHandbookItem;
import com.wjsams.portablemegachest.guide.client.MegaHandbookScreen;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.CommonColors;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(value = PortableMegaChestMod.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = PortableMegaChestMod.MOD_ID, value = Dist.CLIENT)
public class ClientModEvents {
    private static final DependentDeferredRegister.MenuScreen MENU_SCREENS =
            DependentDeferredRegister.createMenuScreens(PortableMegaChestMod.MOD_ID);

    private static final DependentDeferredRegister.BlockEntityRenderers BLOCK_ENTITY_RENDERERS =
            DependentDeferredRegister.createBlockEntityRenderers(PortableMegaChestMod.MOD_ID);

    private static final DeferredRegister<MapCodec<? extends ItemTintSource>> ITEM_TINT_SOURCES =
            DeferredRegister.create(ClientRegistries.ITEM_TINT_SOURCE_TYPE, PortableMegaChestMod.MOD_ID);

    public ClientModEvents(IEventBus modEventBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        MegaHandbookItem.setClientOpener(MegaHandbookScreen::open);

        MENU_SCREENS.register(modEventBus);
        BLOCK_ENTITY_RENDERERS.register(modEventBus);
        ITEM_TINT_SOURCES.register(modEventBus);

        MENU_SCREENS.registerScreen(ModRegistries.MEGA_CHEST_MENU, MegaChestScreen::new);
        MENU_SCREENS.registerScreen(ModRegistries.MEGA_CRAFTING_CONSOLE, MegaCraftingConsoleScreen::new);
        MENU_SCREENS.registerScreen(ModRegistries.MEGA_FURNACE_MENU, NeoForgeMegaFurnaceScreen::new);
        MENU_SCREENS.registerScreen(ModRegistries.SMELTING_FILTER_MENU, SmeltingFilterScreen::new);
        ITEM_TINT_SOURCES.register("tier_or_dye", () -> MegaChestItemTint.MAP_CODEC);
        ITEM_TINT_SOURCES.register("ender_diamond_or_dye", () -> MegaEnderChestItemTint.MAP_CODEC);
        ITEM_TINT_SOURCES.register("shulker_trim_or_tier", () -> MegaShulkerTrimItemTint.MAP_CODEC);
        ITEM_TINT_SOURCES.register("shulker_shell_or_purple", () -> MegaShulkerShellItemTint.MAP_CODEC);
        ITEM_TINT_SOURCES.register("mega_wrench_tier", () -> MegaWrenchItemTint.MAP_CODEC);

        BLOCK_ENTITY_RENDERERS.registerRenderer(ModRegistries.MEGA_CHEST_BE, context -> new MegaLidRenderer<MegaChestBlockEntity>(
                be -> MegaLidModels.get(MegaLidModels.chestLid(be.getBlockState().getValue(MegaChestBlock.WOOD))),
                be -> new int[] {be.getTintColor()}));
        BLOCK_ENTITY_RENDERERS.registerRenderer(ModRegistries.MEGA_ENDER_CHEST_BE, context -> new MegaLidRenderer<MegaEnderChestBlockEntity>(
                be -> MegaLidModels.get(MegaLidModels.ENDER_LID),
                be -> new int[] {be.getTintColor()}));
        // tintindex 0 = trim, tintindex 1 = shell
        BLOCK_ENTITY_RENDERERS.registerRenderer(ModRegistries.MEGA_SHULKER_BOX_BE, context -> new MegaLidRenderer<MegaShulkerBoxBlockEntity>(
                be -> MegaLidModels.get(MegaLidModels.SHULKER_LID),
                be -> new int[] {be.getTrimTintColor(), be.getShellTintColor()}));
    }

    @SubscribeEvent
    public static void registerLidModels(ModelEvent.RegisterStandalone event) {
        MegaLidModels.register(event);
    }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.BlockTintSources event) {
        BlockTintSource tint = new BlockTintSource() {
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
        event.register(List.of(tint), ModRegistries.MEGA_CHEST.get());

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
        event.register(List.of(enderTint), ModRegistries.MEGA_ENDER_CHEST.get());

        BlockTintSource shulkerTrim = new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return state.getValue(MegaShulkerBoxBlock.TIER).defaultColor();
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                if (level.getBlockEntity(pos) instanceof MegaShulkerBoxBlockEntity be) {
                    return be.getTrimTintColor();
                }
                return state.getValue(MegaShulkerBoxBlock.TIER).defaultColor();
            }
        };
        BlockTintSource shulkerShell = new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return ARGB.opaque(CommonColors.TEXTURE_TINT_COLORS.pick(DyeColor.PURPLE));
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                if (level.getBlockEntity(pos) instanceof MegaShulkerBoxBlockEntity be) {
                    return be.getShellTintColor();
                }
                return ARGB.opaque(CommonColors.TEXTURE_TINT_COLORS.pick(DyeColor.PURPLE));
            }
        };
        // tintindex 0 = trim, tintindex 1 = shell
        event.register(List.of(shulkerTrim, shulkerShell), ModRegistries.MEGA_SHULKER_BOX.get());

        BlockTintSource furnaceTrim = new BlockTintSource() {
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
        event.register(List.of(furnaceTrim), ModRegistries.MEGA_FURNACE.get());
    }
}
