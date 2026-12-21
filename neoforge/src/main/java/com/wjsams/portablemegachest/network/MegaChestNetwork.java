package com.wjsams.portablemegachest.network;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.blockentity.MegaStorageBlockEntity;
import com.wjsams.portablemegachest.config.MegaChestConfig;
import com.wjsams.portablemegachest.config.ModConfig;
import com.wjsams.portablemegachest.furnace.AbstractMegaFurnaceBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Face-adjacent network of Mega Chests / Mega Shulkers bridged by crafting tables and Mega Furnaces.
 * Only the six orthogonal faces count (no diagonals). Only storage members count toward
 * {@link ModConfig#maxNetworkSize()}; tables are connectors/terminals.
 */
public final class MegaChestNetwork {
    private final Level level;
    private final List<BlockPos> chestPositions;
    private final BlockPos openedFrom;

    private MegaChestNetwork(Level level, List<BlockPos> chestPositions, BlockPos openedFrom) {
        this.level = level;
        this.chestPositions = List.copyOf(chestPositions);
        this.openedFrom = openedFrom;
    }

    public Level level() {
        return level;
    }

    public BlockPos openedFrom() {
        return openedFrom;
    }

    public List<BlockPos> chestPositions() {
        return chestPositions;
    }

    public int chestCount() {
        return chestPositions.size();
    }

    public boolean isEmpty() {
        return chestPositions.isEmpty();
    }

    /** Build a network from an already-discovered membership list (e.g. synced from server). */
    public static MegaChestNetwork fromMembers(Level level, BlockPos openedFrom, List<BlockPos> chests) {
        List<BlockPos> copy = new ArrayList<>(chests.size());
        for (BlockPos pos : chests) {
            copy.add(pos.immutable());
        }
        copy.sort(Comparator.naturalOrder());
        return new MegaChestNetwork(level, copy, openedFrom.immutable());
    }

    /**
     * Discover the network reachable from a crafting table (or any bridge/chest pos).
     * Walks only face neighbors: north/south/east/west/up/down — never diagonals.
     */
    public static MegaChestNetwork discoverFrom(Level level, BlockPos start) {
        BlockPos origin = start.immutable();
        Footprint footprint = discoverFootprint(level, origin, MegaChestConfig.maxNetworkSize());
        return new MegaChestNetwork(level, footprint.storage(), origin);
    }

    /**
     * Storage members (Mega Chests and Mega Shulker Boxes) plus every crafting table and
     * Portable Mega Furnace in the same face-adjacent BFS. Used by the Portable Mega Wrench to pack a whole network.
     *
     * @param maxStorage soft cap on storage members, the same way {@link #discoverFrom} applies it
     */
    public static Footprint discoverFootprint(Level level, BlockPos start, int maxStorage) {
        List<BlockPos> chests = new ArrayList<>();
        List<BlockPos> tables = new ArrayList<>();
        List<BlockPos> furnaces = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BlockPos origin = start.immutable();
        queue.add(origin);
        visited.add(origin);

        while (!queue.isEmpty()) {
            BlockPos pos = queue.removeFirst();
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            boolean isChest = isNetworkMember(state);
            boolean isTable = state.is(Blocks.CRAFTING_TABLE);
            boolean isFurnace = state.is(ModRegistries.MEGA_FURNACE.get());
            if (!isChest && !isTable && !isFurnace) {
                continue;
            }
            // Locked chests are solid walls: not members and not bridges.
            if (isChest && isLockedChest(level, pos)) {
                continue;
            }
            // A locked furnace still reaches its own neighbors; it only walls off other paths.
            if (isFurnace && !pos.equals(origin) && isLockedFurnace(level, pos)) {
                continue;
            }
            if (isChest && chests.size() < maxStorage) {
                BlockPos immutable = pos.immutable();
                if (!chests.contains(immutable)) {
                    chests.add(immutable);
                }
            }
            if (isTable) {
                tables.add(pos.immutable());
            }
            if (isFurnace) {
                furnaces.add(pos.immutable());
            }
            // Face-adjacent only (Direction has six orthogonal faces; no diagonals).
            for (Direction dir : Direction.values()) {
                BlockPos next = pos.relative(dir).immutable();
                if (!visited.add(next)) {
                    continue;
                }
                if (!level.isLoaded(next)) {
                    continue;
                }
                BlockState nextState = level.getBlockState(next);
                boolean nextChest = isNetworkMember(nextState);
                boolean nextTable = nextState.is(Blocks.CRAFTING_TABLE);
                boolean nextFurnace = nextState.is(ModRegistries.MEGA_FURNACE.get());
                if (!nextChest && !nextTable && !nextFurnace) {
                    continue;
                }
                // Locked chests and furnaces block the path entirely (table|A|locked|B sees only A).
                if ((nextChest && isLockedChest(level, next)) || (nextFurnace && isLockedFurnace(level, next))) {
                    continue;
                }
                // Soft-cap: do not expand into additional chests beyond maxStorage.
                if (nextChest && chests.size() >= maxStorage && !chests.contains(next)) {
                    visited.remove(next);
                    continue;
                }
                queue.add(next);
            }
        }

        chests.sort(Comparator.naturalOrder());
        tables.sort(Comparator.naturalOrder());
        furnaces.sort(Comparator.naturalOrder());
        return new Footprint(List.copyOf(chests), List.copyOf(tables), List.copyOf(furnaces));
    }

    /** Result of a full BFS: storage members plus connecting crafting tables and Mega Furnaces, all sorted. */
    public record Footprint(List<BlockPos> storage, List<BlockPos> tables, List<BlockPos> furnaces) {}

    public List<MegaStorageBlockEntity> chests() {
        List<MegaStorageBlockEntity> list = new ArrayList<>(chestPositions.size());
        for (BlockPos pos : chestPositions) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof MegaStorageBlockEntity mega) {
                list.add(mega);
            }
        }
        return list;
    }

    public int totalSlots() {
        int total = 0;
        for (MegaStorageBlockEntity chest : chests()) {
            total += chest.getSlotCount();
        }
        return total;
    }

    private static boolean isNetworkMember(BlockState state) {
        return state.is(ModRegistries.MEGA_CHEST.get()) || state.is(ModRegistries.MEGA_SHULKER_BOX.get());
    }

    private static boolean isLockedChest(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof MegaStorageBlockEntity mega && mega.isLocked();
    }

    private static boolean isLockedFurnace(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof AbstractMegaFurnaceBlockEntity furnace && furnace.isLocked();
    }
}
