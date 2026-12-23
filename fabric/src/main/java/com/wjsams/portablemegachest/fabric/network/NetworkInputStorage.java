package com.wjsams.portablemegachest.fabric.network;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.wjsams.portablemegachest.fabric.blockentity.MegaStorageBlockEntity;

import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Insert-only view over every member of a crafting table's storage network, exposed as the
 * table's item storage so hoppers and pipes can fill the whole network.
 * Merges into existing stacks across the network before using empty slots; never extracts.
 */
public final class NetworkInputStorage {
    private NetworkInputStorage() {}

    /**
     * Null when the table has no network (so hoppers keep their items), on the client, or for the
     * bottom face: a hopper underneath pulls through it every tick, and nothing should drain the network.
     */
    public static @Nullable Storage<ItemVariant> forTable(Level level, BlockPos tablePos, @Nullable Direction side) {
        if (level.isClientSide() || side == Direction.DOWN) {
            return null;
        }
        List<MegaStorageBlockEntity> chests = MegaChestNetwork.discoverFrom(level, tablePos).chests();
        if (chests.isEmpty()) {
            return null;
        }
        List<SingleSlotStorage<ItemVariant>> slots = new ArrayList<>();
        for (MegaStorageBlockEntity chest : chests) {
            slots.addAll(ContainerStorage.of(chest.getContainer(), null).getSlots());
        }
        Storage<ItemVariant> combined = new CombinedStorage<>(slots) {
            @Override
            public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
                return StorageUtil.insertStacking(parts, resource, maxAmount, transaction);
            }
        };
        return FilteringStorage.insertOnlyOf(combined);
    }
}
