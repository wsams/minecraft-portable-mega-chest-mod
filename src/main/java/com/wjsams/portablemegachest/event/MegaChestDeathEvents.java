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
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * On death: place carried Mega Chests near the death site, keep other drops normal,
 * and restore one bound Mega Chest Map per placed chest into the player's inventory
 * when they respawn (so they leave the bed with maps to find their chests).
 */
@EventBusSubscriber(modid = PortableMegaChestMod.MOD_ID)
public final class MegaChestDeathEvents {
    /** Maps waiting to be granted on respawn, keyed by player UUID. */
    private static final Map<UUID, List<ItemStack>> PENDING_RESPAWN_MAPS = new ConcurrentHashMap<>();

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
        Iterator<ItemEntity> it = event.getDrops().iterator();
        while (it.hasNext()) {
            ItemEntity drop = it.next();
            ItemStack stack = drop.getItem();
            if (stack.is(ModRegistries.MEGA_CHEST_ITEM.get())
                    || stack.is(ModRegistries.MEGA_ENDER_CHEST_ITEM.get())
                    || stack.is(ModRegistries.MEGA_SHULKER_BOX_ITEM.get())) {
                chestStacks.add(stack.copy());
                it.remove();
            }
        }
        if (chestStacks.isEmpty()) {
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

        if (!mapsForRespawn.isEmpty()) {
            PENDING_RESPAWN_MAPS
                    .computeIfAbsent(player.getUUID(), id -> new ArrayList<>())
                    .addAll(mapsForRespawn);
        }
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
    }

    private static void spawnItem(ServerLevel level, double x, double y, double z, ItemStack stack) {
        ItemEntity entity = new ItemEntity(level, x, y, z, stack);
        entity.setDefaultPickUpDelay();
        level.addFreshEntity(entity);
    }
}
