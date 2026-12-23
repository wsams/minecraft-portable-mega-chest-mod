package com.wjsams.portablemegachest.fabric.event;

import java.util.List;

import com.wjsams.portablemegachest.advancement.ModTriggers;
import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.fabric.blockentity.MegaEnderChestBlockEntity;
import com.wjsams.portablemegachest.fabric.inventory.ContainerMegaInventory;
import com.wjsams.portablemegachest.fabric.menu.MegaCraftingConsoleMenu;
import com.wjsams.portablemegachest.fabric.network.HandlerConsoleStorage;
import com.wjsams.portablemegachest.fabric.network.MegaChestNetwork;
import com.wjsams.portablemegachest.fabric.network.NetworkInventory;
import com.wjsams.portablemegachest.fabric.storage.MegaEnderInventories;
import com.wjsams.portablemegachest.inventory.MegaInventory;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class CraftingTableConsoleEvents {
    private CraftingTableConsoleEvents() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClientSide()) return InteractionResult.PASS;
            if (hand != net.minecraft.world.InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            // Like vanilla, sneaking with anything in hand skips the block's own use so the held item
            // can be placed against the table (Mega Chests, hoppers) or used on it (Mega Wrench packing).
            if (player.isSecondaryUseActive()
                    && (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty())) {
                return InteractionResult.PASS;
            }
            BlockPos pos = hitResult.getBlockPos();
            BlockState state = world.getBlockState(pos);
            if (!state.is(Blocks.CRAFTING_TABLE)) return InteractionResult.PASS;

            MegaChestNetwork network = MegaChestNetwork.discoverFrom(world, pos);
            if (!network.isEmpty()) {
                if (player instanceof ServerPlayer sp) {
                    openPmcConsole(sp, world, pos, network);
                }
                return InteractionResult.SUCCESS;
            }
            if (!(world instanceof ServerLevel serverLevel)) return InteractionResult.PASS;
            if (!hasAdjacentUnlockedEnder(serverLevel, pos)) return InteractionResult.PASS;
            if (player instanceof ServerPlayer sp) {
                openEnderConsole(sp, serverLevel, pos);
            }
            return InteractionResult.SUCCESS;
        });
    }

    private static void openPmcConsole(ServerPlayer serverPlayer, Level level, BlockPos pos, MegaChestNetwork network) {
        ModTriggers.OPEN_CONSOLE.trigger(serverPlayer);
        NetworkInventory storage = new NetworkInventory(network);
        var chests = network.chestPositions();
        MegaCraftingConsoleMenu.OpenData data = new MegaCraftingConsoleMenu.OpenData(
                pos, false, chests.size(), chests, List.of());
        serverPlayer.openMenu(new ExtendedMenuProvider<MegaCraftingConsoleMenu.OpenData>() {
            @Override
            public MegaCraftingConsoleMenu.OpenData getScreenOpeningData(ServerPlayer player) {
                return data;
            }

            @Override
            public Component getDisplayName() {
                return Component.translatable("container.portablemegachest.console");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory playerInv, Player player) {
                return new MegaCraftingConsoleMenu(containerId, playerInv, storage,
                        ContainerLevelAccess.create(level, pos), false);
            }
        });
    }

    private static void openEnderConsole(ServerPlayer serverPlayer, ServerLevel level, BlockPos pos) {
        ModTriggers.OPEN_CONSOLE.trigger(serverPlayer);
        SimpleContainer container = MegaEnderInventories.get(level).getContainer(serverPlayer.getUUID());
        MegaInventory inv = new ContainerMegaInventory(container);
        HandlerConsoleStorage storage = new HandlerConsoleStorage(
                inv,
                () -> MegaEnderInventories.get(level).contentRevision(serverPlayer.getUUID()),
                1);
        ContainerLevelAccess access = ContainerLevelAccess.create(level, pos);
        MegaCraftingConsoleMenu.OpenData data = new MegaCraftingConsoleMenu.OpenData(
                pos, true, container.getContainerSize(), List.of(), List.of());
        serverPlayer.openMenu(new ExtendedMenuProvider<MegaCraftingConsoleMenu.OpenData>() {
            @Override
            public MegaCraftingConsoleMenu.OpenData getScreenOpeningData(ServerPlayer player) {
                return data;
            }

            @Override
            public Component getDisplayName() {
                return Component.translatable("container.portablemegachest.ender_console");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory playerInv, Player player) {
                return new MegaCraftingConsoleMenu(containerId, playerInv, storage, access, true);
            }
        });
    }

    private static boolean hasAdjacentUnlockedEnder(ServerLevel level, BlockPos tablePos) {
        for (Direction dir : Direction.values()) {
            BlockPos neighbor = tablePos.relative(dir);
            if (!level.isLoaded(neighbor)) continue;
            if (!level.getBlockState(neighbor).is(ModRegistries.MEGA_ENDER_CHEST)) continue;
            BlockEntity be = level.getBlockEntity(neighbor);
            if (be instanceof MegaEnderChestBlockEntity ender && !ender.isLocked()) {
                return true;
            }
        }
        return false;
    }
}
