package com.wjsams.portablemegachest.event;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.advancement.ModTriggers;
import com.wjsams.portablemegachest.blockentity.MegaEnderChestBlockEntity;
import com.wjsams.portablemegachest.menu.MegaCraftingConsoleMenu;
import com.wjsams.portablemegachest.network.HandlerConsoleStorage;
import com.wjsams.portablemegachest.network.MegaChestNetwork;
import com.wjsams.portablemegachest.network.NetworkInventory;
import com.wjsams.portablemegachest.storage.MegaEnderInventories;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.TriState;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

@EventBusSubscriber(modid = PortableMegaChestMod.MOD_ID)
public final class CraftingTableConsoleEvents {
    private CraftingTableConsoleEvents() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.CRAFTING_TABLE)) {
            return;
        }
        // Like vanilla, sneaking with anything in hand skips the block's own use so the held item
        // can be placed against the table (Mega Chests, hoppers) or used on it (Mega Wrench packing).
        Player player = event.getEntity();
        if (player.isSecondaryUseActive()
                && (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty())) {
            return;
        }
        MegaChestNetwork network = MegaChestNetwork.discoverFrom(level, pos);
        if (!network.isEmpty()) {
            openPmcConsole(event, level, pos, network);
            return;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!hasAdjacentUnlockedEnder(serverLevel, pos)) {
            return;
        }
        openEnderConsole(event, serverLevel, pos);
    }

    private static void openPmcConsole(
            PlayerInteractEvent.RightClickBlock event, Level level, BlockPos pos, MegaChestNetwork network) {
        event.setCanceled(true);
        event.setUseBlock(TriState.FALSE);
        event.setUseItem(TriState.FALSE);
        event.setCancellationResult(InteractionResult.SUCCESS);

        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            ModTriggers.OPEN_CONSOLE.trigger(serverPlayer);
            NetworkInventory storage = new NetworkInventory(network);
            serverPlayer.openMenu(new MenuProvider() {
                @Override
                public Component getDisplayName() {
                    return Component.translatable("container.portablemegachest.console");
                }

                @Override
                public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
                    return new MegaCraftingConsoleMenu(
                            id, inv, storage, ContainerLevelAccess.create(level, pos), false);
                }

                @Override
                public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buf) {
                    buf.writeBlockPos(pos);
                    buf.writeBoolean(false);
                    var chests = network.chestPositions();
                    buf.writeVarInt(chests.size());
                    for (BlockPos chestPos : chests) {
                        buf.writeBlockPos(chestPos);
                    }
                    // Initial recipe-book stock in the open payload so it cannot race ConsoleStockPacket.
                    ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, storage.craftingStock());
                }
            });
        }
    }

    private static void openEnderConsole(
            PlayerInteractEvent.RightClickBlock event, ServerLevel level, BlockPos pos) {
        event.setCanceled(true);
        event.setUseBlock(TriState.FALSE);
        event.setUseItem(TriState.FALSE);
        event.setCancellationResult(InteractionResult.SUCCESS);

        if (!(event.getEntity() instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ModTriggers.OPEN_CONSOLE.trigger(serverPlayer);
        ItemStacksResourceHandler handler = MegaEnderInventories.get(level).getInventory(serverPlayer.getUUID());
        HandlerConsoleStorage storage = new HandlerConsoleStorage(
                handler,
                () -> MegaEnderInventories.get(level).contentRevision(serverPlayer.getUUID()),
                1);
        ContainerLevelAccess access = ContainerLevelAccess.create(level, pos);
        serverPlayer.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.translatable("container.portablemegachest.ender_console");
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
                return new MegaCraftingConsoleMenu(id, inv, storage, access, true);
            }

            @Override
            public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buf) {
                buf.writeBlockPos(pos);
                buf.writeBoolean(true);
                buf.writeVarInt(handler.size());
                // Initial recipe-book stock in the open payload so it cannot race ConsoleStockPacket.
                ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, storage.craftingStock());
            }
        });
    }

    private static boolean hasAdjacentUnlockedEnder(ServerLevel level, BlockPos tablePos) {
        for (Direction dir : Direction.values()) {
            BlockPos neighbor = tablePos.relative(dir);
            if (!level.isLoaded(neighbor)) {
                continue;
            }
            if (!level.getBlockState(neighbor).is(ModRegistries.MEGA_ENDER_CHEST.get())) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(neighbor);
            if (be instanceof MegaEnderChestBlockEntity ender && !ender.isLocked()) {
                return true;
            }
        }
        return false;
    }
}
