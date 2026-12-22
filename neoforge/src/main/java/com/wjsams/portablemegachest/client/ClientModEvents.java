package com.wjsams.portablemegachest.client;

import java.util.List;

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
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = PortableMegaChestMod.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = PortableMegaChestMod.MOD_ID, value = Dist.CLIENT)
public class ClientModEvents {
    public ClientModEvents(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        MegaHandbookItem.setClientOpener(MegaHandbookScreen::open);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModRegistries.MEGA_CHEST_MENU.get(), MegaChestScreen::new);
        event.register(ModRegistries.MEGA_CRAFTING_CONSOLE.get(), MegaCraftingConsoleScreen::new);
        event.register(ModRegistries.MEGA_FURNACE_MENU.get(), NeoForgeMegaFurnaceScreen::new);
        event.register(ModRegistries.SMELTING_FILTER_MENU.get(), SmeltingFilterScreen::new);
    }

    @SubscribeEvent
    public static void registerLidModels(ModelEvent.RegisterStandalone event) {
        MegaLidModels.register(event);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModRegistries.MEGA_CHEST_BE.get(), context -> new MegaLidRenderer<MegaChestBlockEntity>(
                be -> MegaLidModels.get(MegaLidModels.chestLid(be.getBlockState().getValue(MegaChestBlock.WOOD))),
                be -> new int[] {be.getTintColor()}));
        event.registerBlockEntityRenderer(ModRegistries.MEGA_ENDER_CHEST_BE.get(), context -> new MegaLidRenderer<MegaEnderChestBlockEntity>(
                be -> MegaLidModels.get(MegaLidModels.ENDER_LID),
                be -> new int[] {be.getTintColor()}));
        // tintindex 0 = trim, tintindex 1 = shell
        event.registerBlockEntityRenderer(ModRegistries.MEGA_SHULKER_BOX_BE.get(), context -> new MegaLidRenderer<MegaShulkerBoxBlockEntity>(
                be -> MegaLidModels.get(MegaLidModels.SHULKER_LID),
                be -> new int[] {be.getTrimTintColor(), be.getShellTintColor()}));
    }

    @SubscribeEvent
    public static void registerItemTintSources(RegisterColorHandlersEvent.ItemTintSources event) {
        event.register(
                Identifier.fromNamespaceAndPath(PortableMegaChestMod.MOD_ID, "tier_or_dye"),
                MegaChestItemTint.MAP_CODEC);
        event.register(
                Identifier.fromNamespaceAndPath(PortableMegaChestMod.MOD_ID, "ender_diamond_or_dye"),
                MegaEnderChestItemTint.MAP_CODEC);
        event.register(
                Identifier.fromNamespaceAndPath(PortableMegaChestMod.MOD_ID, "shulker_trim_or_tier"),
                MegaShulkerTrimItemTint.MAP_CODEC);
        event.register(
                Identifier.fromNamespaceAndPath(PortableMegaChestMod.MOD_ID, "shulker_shell_or_purple"),
                MegaShulkerShellItemTint.MAP_CODEC);
        event.register(
                Identifier.fromNamespaceAndPath(PortableMegaChestMod.MOD_ID, "mega_wrench_tier"),
                MegaWrenchItemTint.MAP_CODEC);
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
                return net.minecraft.util.ARGB.opaque(
                        net.minecraft.world.item.DyeColor.PURPLE.getTextureDiffuseColor());
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                if (level.getBlockEntity(pos) instanceof MegaShulkerBoxBlockEntity be) {
                    return be.getShellTintColor();
                }
                return net.minecraft.util.ARGB.opaque(
                        net.minecraft.world.item.DyeColor.PURPLE.getTextureDiffuseColor());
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
