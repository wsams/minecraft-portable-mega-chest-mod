package com.wjsams.portablemegachest.network;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.wjsams.portablemegachest.blockentity.MegaStorageBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.DelegatingResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Insert-only view over every member of a crafting table's storage network, exposed as the
 * table's item capability so hoppers and pipes can fill the whole network.
 * Merges into existing stacks across the network before using empty slots; never extracts.
 */
public final class NetworkInputHandler extends DelegatingResourceHandler<ItemResource> {
    private NetworkInputHandler(ResourceHandler<ItemResource> combined) {
        super(combined);
    }

    /**
     * Null when the table has no network (so hoppers keep their items), on the client, or for the
     * bottom face: a hopper underneath pulls through it every tick, and nothing should drain the network.
     */
    public static @Nullable ResourceHandler<ItemResource> forTable(
            Level level, BlockPos tablePos, @Nullable Direction side) {
        if (level.isClientSide() || side == Direction.DOWN) {
            return null;
        }
        List<MegaStorageBlockEntity> chests = MegaChestNetwork.discoverFrom(level, tablePos).chests();
        if (chests.isEmpty()) {
            return null;
        }
        List<ResourceHandler<ItemResource>> handlers = new ArrayList<>(chests.size());
        for (MegaStorageBlockEntity chest : chests) {
            handlers.add(chest.getInventory());
        }
        return new NetworkInputHandler(new CombinedResourceHandler<>(handlers));
    }

    @Override
    public int insert(ItemResource resource, int amount, TransactionContext transaction) {
        return ResourceHandlerUtil.insertStacking(getDelegate(), resource, amount, transaction);
    }

    @Override
    public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
        return 0;
    }

    @Override
    public int extract(ItemResource resource, int amount, TransactionContext transaction) {
        return 0;
    }
}
