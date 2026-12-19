package com.wjsams.portablemegachest.storage;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.PortableMegaChestMod;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.inventory.NeoForgeInventories;
import com.wjsams.portablemegachest.config.ModConfig;

import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jspecify.annotations.Nullable;

/**
 * Per-player Portable Mega Ender Chest inventories (vanilla ender style).
 * Stored in the server's global saved data so contents span dimensions.
 */
public final class MegaEnderInventories extends SavedData {
    public static final Codec<MegaEnderInventories> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, MegaContents.CODEC)
                    .fieldOf("players")
                    .forGetter(MegaEnderInventories::snapshotContents)
    ).apply(instance, MegaEnderInventories::new));

    public static final SavedDataType<MegaEnderInventories> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(PortableMegaChestMod.MOD_ID, "mega_ender_inventories"),
            MegaEnderInventories::new,
            CODEC);

    private final Map<UUID, ItemStacksResourceHandler> live = new HashMap<>();
    private final Map<UUID, Integer> revisions = new HashMap<>();

    public MegaEnderInventories() {}

    private MegaEnderInventories(Map<UUID, MegaContents> players) {
        for (Map.Entry<UUID, MegaContents> entry : players.entrySet()) {
            live.put(entry.getKey(), createHandler(entry.getKey(), entry.getValue()));
        }
    }

    public static MegaEnderInventories get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public static MegaEnderInventories get(ServerLevel level) {
        return get(level.getServer());
    }

    public static @Nullable MegaEnderInventories getIfServer(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            return get(serverLevel);
        }
        return null;
    }

    public static int slotCount() {
        return ModConfig.slotsFor(MegaChestTier.DIAMOND);
    }

    public ItemStacksResourceHandler getInventory(UUID playerId) {
        return live.computeIfAbsent(playerId, id -> createHandler(id, MegaContents.EMPTY));
    }

    public int contentRevision(UUID playerId) {
        return revisions.getOrDefault(playerId, 0);
    }

    private Map<UUID, MegaContents> snapshotContents() {
        Map<UUID, MegaContents> out = new HashMap<>(live.size());
        for (Map.Entry<UUID, ItemStacksResourceHandler> entry : live.entrySet()) {
            out.put(entry.getKey(), NeoForgeInventories.fromHandler(entry.getValue()));
        }
        return out;
    }

    private ItemStacksResourceHandler createHandler(UUID playerId, MegaContents contents) {
        int size = Math.max(slotCount(), contents.size() > 0 ? contents.size() : slotCount());
        ItemStacksResourceHandler handler = new ItemStacksResourceHandler(size) {
            @Override
            protected void onContentsChanged(int index, ItemStack previousStack) {
                revisions.merge(playerId, 1, Integer::sum);
                setDirty();
            }

            @Override
            public boolean isValid(int index, ItemResource resource) {
                if (resource.isEmpty()) {
                    return true;
                }
                return !resource.is(ModRegistries.MEGA_CHEST_ITEM.get())
                        && !resource.is(ModRegistries.MEGA_ENDER_CHEST_ITEM.get())
                        && !resource.is(ModRegistries.MEGA_SHULKER_BOX_ITEM.get())
                        && !resource.is(ModRegistries.MEGA_WRENCH_ITEM.get());
            }
        };
        if (contents.size() > 0) {
            // Grow if saved size is larger than current config; never shrink occupied data away.
            if (contents.size() != handler.size()) {
                ItemStacksResourceHandler resized = resizeCopy(handler, Math.max(handler.size(), contents.size()), playerId);
                NeoForgeInventories.applyTo(contents, resized);
                return resized;
            }
            NeoForgeInventories.applyTo(contents, handler);
        }
        return handler;
    }

    private ItemStacksResourceHandler resizeCopy(ItemStacksResourceHandler old, int newSize, UUID playerId) {
        ItemStacksResourceHandler resized = new ItemStacksResourceHandler(newSize) {
            @Override
            protected void onContentsChanged(int index, ItemStack previousStack) {
                revisions.merge(playerId, 1, Integer::sum);
                setDirty();
            }

            @Override
            public boolean isValid(int index, ItemResource resource) {
                if (resource.isEmpty()) {
                    return true;
                }
                return !resource.is(ModRegistries.MEGA_CHEST_ITEM.get())
                        && !resource.is(ModRegistries.MEGA_ENDER_CHEST_ITEM.get())
                        && !resource.is(ModRegistries.MEGA_SHULKER_BOX_ITEM.get())
                        && !resource.is(ModRegistries.MEGA_WRENCH_ITEM.get());
            }
        };
        int copy = Math.min(old.size(), resized.size());
        for (int i = 0; i < copy; i++) {
            ItemStack stack = ItemUtil.getStack(old, i);
            if (!stack.isEmpty()) {
                resized.set(i, ItemResource.of(stack), stack.getCount());
            }
        }
        return resized;
    }
}
