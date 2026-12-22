package com.wjsams.portablemegachest.event;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.advancement.ModTriggers;
import com.wjsams.portablemegachest.config.ModConfig;
import com.wjsams.portablemegachest.item.MegaChestMapItem;
import com.wjsams.portablemegachest.util.MegaChestPlacement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * On death: place carried Mega Chests near the death site, put packed Mega Wrenches in a
 * vanilla chest nearby, keep other drops normal, and restore one bound map per placed chest
 * into the player's inventory when they respawn (so they leave the bed with maps to find them).
 */
@EventBusSubscriber(modid = PortableMegaChestMod.MOD_ID)
public final class MegaChestDeathEvents {
    /** Maps waiting to be granted on respawn, keyed by player UUID. */
    private static final Map<UUID, List<ItemStack>> PENDING_RESPAWN_MAPS = new ConcurrentHashMap<>();
    /** One vanilla chest's slots. */
    private static final int WRENCHES_PER_CACHE = 27;

    private MegaChestDeathEvents() {}

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!ModConfig.deathPlaceChests()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        List<ItemStack> chestStacks = new ArrayList<>();
        List<ItemStack> wrenchStacks = new ArrayList<>();
        Iterator<ItemEntity> it = event.getDrops().iterator();
        while (it.hasNext()) {
            ItemEntity drop = it.next();
            ItemStack stack = drop.getItem();
            if (stack.is(ModRegistries.MEGA_CHEST_ITEM.get())
                    || stack.is(ModRegistries.MEGA_ENDER_CHEST_ITEM.get())
                    || stack.is(ModRegistries.MEGA_SHULKER_BOX_ITEM.get())) {
                chestStacks.add(stack.copy());
                it.remove();
            } else if (isPackedWrench(stack)) {
                wrenchStacks.add(stack.copy());
                it.remove();
            }
        }
        if (chestStacks.isEmpty() && wrenchStacks.isEmpty()) {
            return;
        }

        BlockPos origin = player.blockPosition().immutable();
        Direction facing = player.getDirection().getOpposite();
        double dropX = player.getX();
        double dropY = player.getY();
        double dropZ = player.getZ();

        List<ItemStack> mapsForRespawn = new ArrayList<>();
        Set<BlockPos> occupied = new HashSet<>();

        for (ItemStack chestStack : chestStacks) {
            BlockPos placePos = null;
            for (BlockPos candidate : MegaChestPlacement.safeSpotsNear(level, origin, occupied)) {
                boolean placed;
                if (chestStack.is(ModRegistries.MEGA_ENDER_CHEST_ITEM.get())) {
                    placed = MegaChestPlacement.placeEnderFromItem(
                            level, candidate, chestStack, facing, player.getUUID());
                } else if (chestStack.is(ModRegistries.MEGA_SHULKER_BOX_ITEM.get())) {
                    placed = MegaChestPlacement.placeShulkerFromItem(level, candidate, chestStack, facing);
                } else {
                    placed = MegaChestPlacement.placeFromItem(level, candidate, chestStack, facing);
                }
                if (placed) {
                    placePos = candidate;
                    occupied.add(candidate.immutable());
                    break;
                }
            }

            if (placePos == null) {
                // Fall back: chest item at death site, no map (nothing to point at).
                spawnItem(level, dropX, dropY, dropZ, chestStack);
                player.sendSystemMessage(Component.translatable("message.portablemegachest.death.place_failed"));
                PortableMegaChestMod.LOGGER.warn(
                        "Death-place failed for Mega Chest near {}; dropped as item", origin);
                continue;
            }

            ItemStack map = new ItemStack(ModRegistries.MEGA_CHEST_MAP_ITEM.get());
            try {
                MegaChestMapItem.bindMapData(level, placePos, map);
            } catch (RuntimeException ex) {
                PortableMegaChestMod.LOGGER.error("Failed to bind death map at {}", placePos, ex);
            }
            mapsForRespawn.add(map);
            player.sendSystemMessage(Component.translatable(
                    "message.portablemegachest.death.placed",
                    placePos.getX(),
                    placePos.getY(),
                    placePos.getZ()));
            PortableMegaChestMod.LOGGER.info(
                    "Death-placed Mega Chest at {}; map queued for respawn inventory", placePos);
        }

        for (int start = 0; start < wrenchStacks.size(); start += WRENCHES_PER_CACHE) {
            List<ItemStack> batch = wrenchStacks.subList(start, Math.min(start + WRENCHES_PER_CACHE, wrenchStacks.size()));
            BlockPos cachePos = placeWrenchCache(level, origin, facing, batch, occupied);
            if (cachePos == null) {
                for (ItemStack wrench : batch) {
                    spawnItem(level, dropX, dropY, dropZ, wrench);
                }
                player.sendSystemMessage(Component.translatable("message.portablemegachest.death.wrench_place_failed"));
                PortableMegaChestMod.LOGGER.warn(
                        "Death-cache failed for packed Mega Wrench near {}; dropped as item", origin);
                continue;
            }
            ItemStack map = new ItemStack(ModRegistries.MEGA_CHEST_MAP_ITEM.get());
            try {
                MegaChestMapItem.bindWrenchCacheMap(level, cachePos, map);
            } catch (RuntimeException ex) {
                PortableMegaChestMod.LOGGER.error("Failed to bind wrench cache map at {}", cachePos, ex);
            }
            mapsForRespawn.add(map);
            player.sendSystemMessage(Component.translatable(
                    "message.portablemegachest.death.wrench_placed",
                    cachePos.getX(),
                    cachePos.getY(),
                    cachePos.getZ()));
        }

        if (!mapsForRespawn.isEmpty()) {
            PENDING_RESPAWN_MAPS
                    .computeIfAbsent(player.getUUID(), id -> new ArrayList<>())
                    .addAll(mapsForRespawn);
        }
    }

    /** A wrench only needs death protection while it carries a storage network. */
    public static boolean isPackedWrench(ItemStack stack) {
        return stack.is(ModRegistries.MEGA_WRENCH_ITEM.get()) && stack.has(ModRegistries.PACKED_NETWORK.get());
    }

    /**
     * Put packed wrenches (at most one chest's worth) into a vanilla chest on the closest safe
     * spot near {@code origin}.
     *
     * @return the chest position, or {@code null} when no safe spot accepted a chest
     */
    public static @Nullable BlockPos placeWrenchCache(
            ServerLevel level, BlockPos origin, Direction facing, List<ItemStack> wrenches, Set<BlockPos> occupied) {
        for (BlockPos candidate : MegaChestPlacement.safeSpotsNear(level, origin, occupied)) {
            if (MegaChestPlacement.placeVanillaChestWith(level, candidate, facing, wrenches)) {
                occupied.add(candidate.immutable());
                return candidate;
            }
        }
        return null;
    }

    /** Give queued maps to the new player entity after a death respawn. */
    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) {
            return;
        }
        givePendingMaps(event.getEntity());
    }

    /** Backup if clone did not run with our pending list still present. */
    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        givePendingMaps(event.getEntity());
    }

    private static void givePendingMaps(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        List<ItemStack> maps = PENDING_RESPAWN_MAPS.remove(serverPlayer.getUUID());
        if (maps == null || maps.isEmpty()) {
            return;
        }
        for (ItemStack map : maps) {
            if (!serverPlayer.addItem(map)) {
                serverPlayer.drop(map, false, Prediction.SERVER_ONLY);
            }
        }
        serverPlayer.sendSystemMessage(Component.translatable(
                "message.portablemegachest.death.maps_restored", maps.size()));
        ModTriggers.DEATH_RECOVERY.trigger(serverPlayer);
    }

    private static void spawnItem(ServerLevel level, double x, double y, double z, ItemStack stack) {
        ItemEntity entity = new ItemEntity(level, x, y, z, stack);
        entity.setDefaultPickUpDelay();
        level.addFreshEntity(entity);
    }
}
