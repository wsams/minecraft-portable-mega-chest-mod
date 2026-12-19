package com.wjsams.portablemegachest.fabric.storage;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wjsams.portablemegachest.Constants;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.config.MegaChestConfig;
import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.fabric.inventory.ContainerMegaInventory;
import com.wjsams.portablemegachest.inventory.MegaInventory;

import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/**
 * Per-player Portable Mega Ender Chest inventories (vanilla ender style).
 * Fabric uses {@link SimpleContainer} instead of NeoForge ResourceHandler.
 */
public final class MegaEnderInventories extends SavedData {
    public static final Codec<MegaEnderInventories> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, MegaContents.CODEC)
                    .fieldOf("players")
                    .forGetter(MegaEnderInventories::snapshotContents)
    ).apply(instance, MegaEnderInventories::new));

    public static final SavedDataType<MegaEnderInventories> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_ender_inventories"),
            MegaEnderInventories::new,
            CODEC,
            null);

    private final Map<UUID, SimpleContainer> live = new HashMap<>();
    private final Map<UUID, Integer> revisions = new HashMap<>();

    public MegaEnderInventories() {}

    private MegaEnderInventories(Map<UUID, MegaContents> players) {
        for (Map.Entry<UUID, MegaContents> entry : players.entrySet()) {
            live.put(entry.getKey(), createContainer(entry.getKey(), entry.getValue()));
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
        return MegaChestConfig.slotsFor(MegaChestTier.DIAMOND);
    }

    public SimpleContainer getContainer(UUID playerId) {
        return live.computeIfAbsent(playerId, id -> createContainer(id, MegaContents.EMPTY));
    }

    public MegaInventory getMegaInventory(UUID playerId) {
        return new ContainerMegaInventory(getContainer(playerId));
    }

    public int contentRevision(UUID playerId) {
        return revisions.getOrDefault(playerId, 0);
    }

    private Map<UUID, MegaContents> snapshotContents() {
        Map<UUID, MegaContents> out = new HashMap<>(live.size());
        for (Map.Entry<UUID, SimpleContainer> entry : live.entrySet()) {
            out.put(entry.getKey(), MegaContents.fromInventory(new ContainerMegaInventory(entry.getValue())));
        }
        return out;
    }

    private SimpleContainer createContainer(UUID playerId, MegaContents contents) {
        int size = Math.max(slotCount(), contents.size() > 0 ? contents.size() : slotCount());
        SimpleContainer container = new SimpleContainer(size) {
            @Override
            public void setChanged() {
                super.setChanged();
                revisions.merge(playerId, 1, Integer::sum);
                MegaEnderInventories.this.setDirty();
            }

            @Override
            public boolean canPlaceItem(int index, ItemStack stack) {
                return !stack.is(ModRegistries.MEGA_CHEST_ITEM)
                        && !stack.is(ModRegistries.MEGA_ENDER_CHEST_ITEM)
                        && !stack.is(ModRegistries.MEGA_SHULKER_BOX_ITEM)
                        && !stack.is(ModRegistries.MEGA_WRENCH_ITEM);
            }
        };
        if (contents.size() > 0) {
            MegaInventory inv = new ContainerMegaInventory(container);
            contents.applyTo(inv);
        }
        return container;
    }
}
