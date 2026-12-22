package com.wjsams.portablemegachest.fabric.event;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.wjsams.portablemegachest.Constants;
import com.wjsams.portablemegachest.advancement.ModTriggers;
import com.wjsams.portablemegachest.config.MegaChestConfig;
import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.fabric.item.MegaChestMapItem;
import com.wjsams.portablemegachest.fabric.util.MegaChestPlacement;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class MegaChestDeathEvents {
    private static final Map<UUID, List<ItemStack>> PENDING_RESPAWN_MAPS = new ConcurrentHashMap<>();
    /** One vanilla chest's slots. */
    private static final int WRENCHES_PER_CACHE = 27;

    private MegaChestDeathEvents() {}

    public static void register() {
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!MegaChestConfig.deathPlaceChests()) return true;
            if (!(entity instanceof ServerPlayer player)) return true;
            if (Boolean.TRUE.equals(player.level().getGameRules().get(
                    net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY))) {
                return true;
            }
            if (!(player.level() instanceof ServerLevel level)) return true;

            NonNullList<ItemStack> mainInv = player.getInventory().getNonEquipmentItems();
            List<ItemStack> chestStacks = new ArrayList<>();
            List<ItemStack> wrenchStacks = new ArrayList<>();
            for (int i = 0; i < mainInv.size(); i++) {
                ItemStack stack = mainInv.get(i);
                if (stack.is(ModRegistries.MEGA_CHEST_ITEM)
                        || stack.is(ModRegistries.MEGA_ENDER_CHEST_ITEM)
                        || stack.is(ModRegistries.MEGA_SHULKER_BOX_ITEM)) {
                    chestStacks.add(stack.copy());
                    mainInv.set(i, ItemStack.EMPTY);
                } else if (isPackedWrench(stack)) {
                    wrenchStacks.add(stack.copy());
                    mainInv.set(i, ItemStack.EMPTY);
                }
            }
            ItemStack offhand = player.getItemBySlot(EquipmentSlot.OFFHAND);
            if (isPackedWrench(offhand)) {
                wrenchStacks.add(offhand.copy());
                player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
            if (chestStacks.isEmpty() && wrenchStacks.isEmpty()) return true;

            BlockPos origin = player.blockPosition().immutable();
            Direction facing = player.getDirection().getOpposite();
            List<ItemStack> mapsForRespawn = new ArrayList<>();
            Set<BlockPos> occupied = new HashSet<>();

            for (ItemStack chestStack : chestStacks) {
                BlockPos placePos = null;
                for (BlockPos candidate : MegaChestPlacement.safeSpotsNear(level, origin, occupied)) {
                    boolean placed;
                    if (chestStack.is(ModRegistries.MEGA_ENDER_CHEST_ITEM)) {
                        placed = MegaChestPlacement.placeEnderFromItem(
                                level, candidate, chestStack, facing, player.getUUID());
                    } else if (chestStack.is(ModRegistries.MEGA_SHULKER_BOX_ITEM)) {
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
                    ItemEntity ie = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), chestStack);
                    ie.setDefaultPickUpDelay();
                    level.addFreshEntity(ie);
                    player.sendSystemMessage(Component.translatable("message.portablemegachest.death.place_failed"));
                    Constants.LOG.warn("Death-place failed for Mega Chest near {}; dropped as item", origin);
                    continue;
                }
                ItemStack map = new ItemStack(ModRegistries.MEGA_CHEST_MAP_ITEM);
                try {
                    MegaChestMapItem.bindMapData(level, placePos, map);
                } catch (RuntimeException ex) {
                    Constants.LOG.error("Failed to bind death map at {}", placePos, ex);
                }
                mapsForRespawn.add(map);
                player.sendSystemMessage(Component.translatable(
                        "message.portablemegachest.death.placed",
                        placePos.getX(), placePos.getY(), placePos.getZ()));
            }

            for (int start = 0; start < wrenchStacks.size(); start += WRENCHES_PER_CACHE) {
                List<ItemStack> batch =
                        wrenchStacks.subList(start, Math.min(start + WRENCHES_PER_CACHE, wrenchStacks.size()));
                BlockPos cachePos = placeWrenchCache(level, origin, facing, batch, occupied);
                if (cachePos == null) {
                    for (ItemStack wrench : batch) {
                        ItemEntity ie = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), wrench);
                        ie.setDefaultPickUpDelay();
                        level.addFreshEntity(ie);
                    }
                    player.sendSystemMessage(
                            Component.translatable("message.portablemegachest.death.wrench_place_failed"));
                    Constants.LOG.warn("Death-cache failed for packed Mega Wrench near {}; dropped as item", origin);
                    continue;
                }
                ItemStack map = new ItemStack(ModRegistries.MEGA_CHEST_MAP_ITEM);
                try {
                    MegaChestMapItem.bindWrenchCacheMap(level, cachePos, map);
                } catch (RuntimeException ex) {
                    Constants.LOG.error("Failed to bind wrench cache map at {}", cachePos, ex);
                }
                mapsForRespawn.add(map);
                player.sendSystemMessage(Component.translatable(
                        "message.portablemegachest.death.wrench_placed",
                        cachePos.getX(), cachePos.getY(), cachePos.getZ()));
            }

            if (!mapsForRespawn.isEmpty()) {
                PENDING_RESPAWN_MAPS
                        .computeIfAbsent(player.getUUID(), id -> new ArrayList<>())
                        .addAll(mapsForRespawn);
            }
            return true;
        });

        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            if (alive) return;
            givePendingMaps(newPlayer);
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            givePendingMaps(newPlayer);
        });
    }

    /** A wrench only needs death protection while it carries a storage network. */
    public static boolean isPackedWrench(ItemStack stack) {
        return stack.is(ModRegistries.MEGA_WRENCH_ITEM) && stack.has(ModRegistries.PACKED_NETWORK);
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

    private static void givePendingMaps(ServerPlayer player) {
        List<ItemStack> maps = PENDING_RESPAWN_MAPS.remove(player.getUUID());
        if (maps == null || maps.isEmpty()) return;
        for (ItemStack map : maps) {
            if (!player.addItem(map)) {
                player.drop(map, false, Prediction.SERVER_ONLY);
            }
        }
        player.sendSystemMessage(Component.translatable(
                "message.portablemegachest.death.maps_restored", maps.size()));
        ModTriggers.DEATH_RECOVERY.trigger(player);
    }
}
