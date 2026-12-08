package com.wjsams.portablemegachest.event;

import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.menu.MegaCraftingConsoleMenu;
import com.wjsams.portablemegachest.network.MegaChestNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.TriState;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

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
        MegaChestNetwork network = MegaChestNetwork.discoverFrom(level, pos);
        if (network.isEmpty()) {
            return;
        }
        event.setCanceled(true);
        event.setUseBlock(TriState.FALSE);
        event.setUseItem(TriState.FALSE);
        event.setCancellationResult(InteractionResult.SUCCESS);

        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(
                    new SimpleMenuProvider(
                            (id, inv, player) -> new MegaCraftingConsoleMenu(id, inv, network),
                            Component.translatable("container.portablemegachest.console")),
                    buf -> {
                        buf.writeBlockPos(pos);
                        // Sync exact membership so the client meter matches face-adjacent discovery.
                        var chests = network.chestPositions();
                        buf.writeVarInt(chests.size());
                        for (BlockPos chestPos : chests) {
                            buf.writeBlockPos(chestPos);
                        }
                    });
        }
    }
}
