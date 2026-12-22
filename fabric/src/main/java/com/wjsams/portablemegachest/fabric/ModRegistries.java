package com.wjsams.portablemegachest.fabric;

import com.wjsams.portablemegachest.Constants;
import com.wjsams.portablemegachest.advancement.ModTriggers;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaChestWood;
import com.wjsams.portablemegachest.component.MegaChestMap;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.component.MegaShulkerMods;
import com.wjsams.portablemegachest.component.MegaTrimColor;
import com.wjsams.portablemegachest.component.PackedStorageNetwork;
import com.wjsams.portablemegachest.component.SmeltingFilter;
import com.wjsams.portablemegachest.fabric.block.MegaChestBlock;
import com.wjsams.portablemegachest.fabric.block.MegaEnderChestBlock;
import com.wjsams.portablemegachest.fabric.block.MegaFurnaceBlock;
import com.wjsams.portablemegachest.fabric.block.MegaShulkerBoxBlock;
import com.wjsams.portablemegachest.fabric.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.fabric.blockentity.MegaEnderChestBlockEntity;
import com.wjsams.portablemegachest.fabric.blockentity.MegaFurnaceBlockEntity;
import com.wjsams.portablemegachest.fabric.blockentity.MegaShulkerBoxBlockEntity;
import com.wjsams.portablemegachest.fabric.item.MegaChestCompassItem;
import com.wjsams.portablemegachest.fabric.item.MegaChestItem;
import com.wjsams.portablemegachest.fabric.item.MegaChestMapItem;
import com.wjsams.portablemegachest.fabric.item.MegaEnderChestItem;
import com.wjsams.portablemegachest.fabric.item.MegaShulkerBoxItem;
import com.wjsams.portablemegachest.fabric.item.PortableMegaWrenchItem;
import com.wjsams.portablemegachest.fabric.menu.MegaChestMenu;
import com.wjsams.portablemegachest.fabric.menu.MegaCraftingConsoleMenu;
import com.wjsams.portablemegachest.furnace.MegaFurnaceItem;
import com.wjsams.portablemegachest.furnace.MegaFurnaceMenu;
import com.wjsams.portablemegachest.furnace.MegaFurnaceStates;
import com.wjsams.portablemegachest.furnace.SmeltingFilterItem;
import com.wjsams.portablemegachest.furnace.SmeltingFilterMenu;
import com.wjsams.portablemegachest.guide.MegaHandbookItem;
import com.wjsams.portablemegachest.util.MegaItemProtection;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.inventory.MenuType;

public final class ModRegistries {
    private ModRegistries() {}

    private static final StreamCodec<ByteBuf, MegaChestTier> MEGA_CHEST_TIER_STREAM =
            ByteBufCodecs.VAR_INT.map(i -> MegaChestTier.values()[i], MegaChestTier::ordinal);

    // --- Data Components ---
    public static DataComponentType<MegaContents> MEGA_CONTENTS;
    public static DataComponentType<MegaLock> MEGA_LOCK;
    public static DataComponentType<MegaChestMap> MEGA_CHEST_MAP;
    public static DataComponentType<MegaShulkerMods> MEGA_SHULKER_MODS;
    public static DataComponentType<MegaTrimColor> MEGA_TRIM_COLOR;
    public static DataComponentType<MegaChestTier> MEGA_WRENCH_TIER;
    public static DataComponentType<PackedStorageNetwork> PACKED_NETWORK;
    public static DataComponentType<SmeltingFilter> SMELTING_FILTER;

    // --- Blocks ---
    public static MegaChestBlock MEGA_CHEST;
    public static MegaEnderChestBlock MEGA_ENDER_CHEST;
    public static MegaShulkerBoxBlock MEGA_SHULKER_BOX;
    public static MegaFurnaceBlock MEGA_FURNACE;

    // --- Items ---
    public static MegaChestItem MEGA_CHEST_ITEM;
    public static MegaEnderChestItem MEGA_ENDER_CHEST_ITEM;
    public static MegaShulkerBoxItem MEGA_SHULKER_BOX_ITEM;
    public static MegaChestCompassItem MEGA_CHEST_COMPASS;
    public static MegaChestMapItem MEGA_CHEST_MAP_ITEM;
    public static PortableMegaWrenchItem MEGA_WRENCH_ITEM;
    public static MegaFurnaceItem MEGA_FURNACE_ITEM;
    public static SmeltingFilterItem SMELTING_FILTER_ITEM;
    public static MegaHandbookItem MEGA_HANDBOOK;

    // --- Block Entities ---
    public static BlockEntityType<MegaChestBlockEntity> MEGA_CHEST_BE;
    public static BlockEntityType<MegaEnderChestBlockEntity> MEGA_ENDER_CHEST_BE;
    public static BlockEntityType<MegaShulkerBoxBlockEntity> MEGA_SHULKER_BOX_BE;
    public static BlockEntityType<MegaFurnaceBlockEntity> MEGA_FURNACE_BE;

    // --- Menus ---
    public static MenuType<MegaChestMenu> MEGA_CHEST_MENU;
    public static MenuType<MegaCraftingConsoleMenu> MEGA_CRAFTING_CONSOLE;
    public static MenuType<MegaFurnaceMenu> MEGA_FURNACE_MENU;
    public static MenuType<SmeltingFilterMenu> SMELTING_FILTER_MENU;

    // --- Creative Tab ---
    public static CreativeModeTab TAB;

    public static void register() {
        // Data Components
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_contents");
        MEGA_CONTENTS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id,
                DataComponentType.<MegaContents>builder()
                        .persistent(MegaContents.CODEC)
                        .networkSynchronized(MegaContents.STREAM_CODEC)
                        .cacheEncoding()
                        .build());

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_lock");
        MEGA_LOCK = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id,
                DataComponentType.<MegaLock>builder()
                        .persistent(MegaLock.CODEC)
                        .networkSynchronized(MegaLock.STREAM_CODEC)
                        .cacheEncoding()
                        .build());

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_chest_map");
        MEGA_CHEST_MAP = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id,
                DataComponentType.<MegaChestMap>builder()
                        .persistent(MegaChestMap.CODEC)
                        .networkSynchronized(MegaChestMap.STREAM_CODEC)
                        .cacheEncoding()
                        .build());

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_shulker_mods");
        MEGA_SHULKER_MODS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id,
                DataComponentType.<MegaShulkerMods>builder()
                        .persistent(MegaShulkerMods.CODEC)
                        .networkSynchronized(MegaShulkerMods.STREAM_CODEC)
                        .cacheEncoding()
                        .build());

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_trim_color");
        MEGA_TRIM_COLOR = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id,
                DataComponentType.<MegaTrimColor>builder()
                        .persistent(MegaTrimColor.CODEC)
                        .networkSynchronized(MegaTrimColor.STREAM_CODEC)
                        .cacheEncoding()
                        .build());

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_wrench_tier");
        MEGA_WRENCH_TIER = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id,
                DataComponentType.<MegaChestTier>builder()
                        .persistent(StringRepresentable.fromEnum(MegaChestTier::values))
                        .networkSynchronized(MEGA_CHEST_TIER_STREAM)
                        .cacheEncoding()
                        .build());

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "packed_network");
        PACKED_NETWORK = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id,
                DataComponentType.<PackedStorageNetwork>builder()
                        .persistent(PackedStorageNetwork.CODEC)
                        .networkSynchronized(PackedStorageNetwork.STREAM_CODEC)
                        .cacheEncoding()
                        .build());

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "smelting_filter");
        SMELTING_FILTER = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id,
                DataComponentType.<SmeltingFilter>builder()
                        .persistent(SmeltingFilter.CODEC)
                        .networkSynchronized(SmeltingFilter.STREAM_CODEC)
                        .cacheEncoding()
                        .build());

        // Blocks
        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_chest");
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        MEGA_CHEST = new MegaChestBlock(Block.Properties.of()
                .setId(blockKey)
                .mapColor(MapColor.WOOD)
                .instrument(NoteBlockInstrument.BASS)
                .strength(2.5F, MegaChestBlock.BLAST_RESISTANCE)
                .sound(BlockSoundSets.WOOD)
                .pushReaction(PushReaction.IMMOVEABLE)
                .noOcclusion());
        Registry.register(BuiltInRegistries.BLOCK, id, MEGA_CHEST);

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_ender_chest");
        blockKey = ResourceKey.create(Registries.BLOCK, id);
        MEGA_ENDER_CHEST = new MegaEnderChestBlock(Block.Properties.of()
                .setId(blockKey)
                .mapColor(MapColor.COLOR_BLACK)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .strength(2.5F, MegaEnderChestBlock.BLAST_RESISTANCE)
                .sound(BlockSoundSets.STONE)
                .pushReaction(PushReaction.IMMOVEABLE)
                .noOcclusion());
        Registry.register(BuiltInRegistries.BLOCK, id, MEGA_ENDER_CHEST);

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_shulker_box");
        blockKey = ResourceKey.create(Registries.BLOCK, id);
        MEGA_SHULKER_BOX = new MegaShulkerBoxBlock(Block.Properties.of()
                .setId(blockKey)
                .mapColor(MapColor.COLOR_PURPLE)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .strength(2.5F, MegaShulkerBoxBlock.BLAST_RESISTANCE)
                .sound(BlockSoundSets.STONE)
                .pushReaction(PushReaction.IMMOVEABLE)
                .noOcclusion());
        Registry.register(BuiltInRegistries.BLOCK, id, MEGA_SHULKER_BOX);

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_furnace");
        blockKey = ResourceKey.create(Registries.BLOCK, id);
        MEGA_FURNACE = new MegaFurnaceBlock(Block.Properties.of()
                .setId(blockKey)
                .mapColor(MapColor.STONE)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .strength(2.5F, MegaFurnaceBlock.BLAST_RESISTANCE)
                .sound(BlockSoundSets.STONE)
                .lightLevel(state -> state.getValue(MegaFurnaceStates.LIT) ? 13 : 0)
                .pushReaction(PushReaction.IMMOVEABLE)
                .noOcclusion());
        Registry.register(BuiltInRegistries.BLOCK, id, MEGA_FURNACE);

        // Items
        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_chest");
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        MEGA_CHEST_ITEM = new MegaChestItem(MEGA_CHEST, MegaItemProtection.protect(new Item.Properties()
                .setId(itemKey)
                .stacksTo(1))
                .component(MEGA_CONTENTS, MegaContents.EMPTY)
                .component(MEGA_LOCK, MegaLock.EMPTY)
                .component(DataComponents.BLOCK_STATE,
                        MegaChestItem.stateFor(MegaChestWood.OAK, MegaChestTier.GOLD)));
        Registry.register(BuiltInRegistries.ITEM, id, MEGA_CHEST_ITEM);

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_ender_chest");
        itemKey = ResourceKey.create(Registries.ITEM, id);
        MEGA_ENDER_CHEST_ITEM = new MegaEnderChestItem(MEGA_ENDER_CHEST, MegaItemProtection.protect(new Item.Properties()
                .setId(itemKey)
                .stacksTo(1))
                .component(MEGA_LOCK, MegaLock.EMPTY)
                .component(DataComponents.BLOCK_STATE, MegaEnderChestItem.stateFor(MegaChestTier.DIAMOND)));
        Registry.register(BuiltInRegistries.ITEM, id, MEGA_ENDER_CHEST_ITEM);

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_shulker_box");
        itemKey = ResourceKey.create(Registries.ITEM, id);
        MEGA_SHULKER_BOX_ITEM = new MegaShulkerBoxItem(MEGA_SHULKER_BOX, MegaItemProtection.protect(new Item.Properties()
                .setId(itemKey)
                .stacksTo(1))
                .component(MEGA_CONTENTS, MegaContents.EMPTY)
                .component(MEGA_LOCK, MegaLock.EMPTY)
                .component(DataComponents.BLOCK_STATE,
                        MegaShulkerBoxItem.stateFor(MegaChestTier.GOLD)));
        Registry.register(BuiltInRegistries.ITEM, id, MEGA_SHULKER_BOX_ITEM);

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_chest_compass");
        itemKey = ResourceKey.create(Registries.ITEM, id);
        MEGA_CHEST_COMPASS = new MegaChestCompassItem(new Item.Properties()
                .setId(itemKey)
                .stacksTo(1));
        Registry.register(BuiltInRegistries.ITEM, id, MEGA_CHEST_COMPASS);

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_chest_map");
        itemKey = ResourceKey.create(Registries.ITEM, id);
        MEGA_CHEST_MAP_ITEM = new MegaChestMapItem(new Item.Properties()
                .setId(itemKey)
                .stacksTo(1)
                .component(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY));
        Registry.register(BuiltInRegistries.ITEM, id, MEGA_CHEST_MAP_ITEM);

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_wrench");
        itemKey = ResourceKey.create(Registries.ITEM, id);
        MEGA_WRENCH_ITEM = new PortableMegaWrenchItem(MegaItemProtection.protect(new Item.Properties()
                .setId(itemKey)
                .stacksTo(1))
                .component(MEGA_WRENCH_TIER, MegaChestTier.GOLD));
        Registry.register(BuiltInRegistries.ITEM, id, MEGA_WRENCH_ITEM);

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_furnace");
        itemKey = ResourceKey.create(Registries.ITEM, id);
        MEGA_FURNACE_ITEM = new MegaFurnaceItem(MEGA_FURNACE, MegaItemProtection.protect(new Item.Properties()
                .setId(itemKey)
                .stacksTo(1))
                .component(DataComponents.BLOCK_STATE, MegaFurnaceStates.stateFor(MegaChestTier.GOLD)));
        Registry.register(BuiltInRegistries.ITEM, id, MEGA_FURNACE_ITEM);

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "smelting_filter");
        itemKey = ResourceKey.create(Registries.ITEM, id);
        SMELTING_FILTER_ITEM = new SmeltingFilterItem(new Item.Properties()
                .setId(itemKey)
                .stacksTo(16), () -> SMELTING_FILTER, () -> SMELTING_FILTER_MENU);
        Registry.register(BuiltInRegistries.ITEM, id, SMELTING_FILTER_ITEM);

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_handbook");
        itemKey = ResourceKey.create(Registries.ITEM, id);
        MEGA_HANDBOOK = new MegaHandbookItem(new Item.Properties()
                .setId(itemKey)
                .stacksTo(1));
        Registry.register(BuiltInRegistries.ITEM, id, MEGA_HANDBOOK);

        // Advancement triggers
        ModTriggers.ALL.forEach((name, trigger) -> Registry.register(BuiltInRegistries.TRIGGER_TYPES,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name), trigger));

        // Block Entities
        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_chest");
        MEGA_CHEST_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                id, new BlockEntityType<>(MegaChestBlockEntity::new, java.util.Set.of(MEGA_CHEST)));

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_ender_chest");
        MEGA_ENDER_CHEST_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                id, new BlockEntityType<>(MegaEnderChestBlockEntity::new, java.util.Set.of(MEGA_ENDER_CHEST)));

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_shulker_box");
        MEGA_SHULKER_BOX_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                id, new BlockEntityType<>(MegaShulkerBoxBlockEntity::new, java.util.Set.of(MEGA_SHULKER_BOX)));

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_furnace");
        MEGA_FURNACE_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                id, new BlockEntityType<>(MegaFurnaceBlockEntity::new, java.util.Set.of(MEGA_FURNACE)));

        // Menus
        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_chest");
        MEGA_CHEST_MENU = Registry.register(BuiltInRegistries.MENU,
                id, new ExtendedMenuType<>(MegaChestMenu::fromNetwork, MegaChestMenu.OpenData.STREAM_CODEC));

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_crafting_console");
        MEGA_CRAFTING_CONSOLE = Registry.register(BuiltInRegistries.MENU,
                id, new ExtendedMenuType<>(MegaCraftingConsoleMenu::fromNetwork, MegaCraftingConsoleMenu.OpenData.STREAM_CODEC));

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_furnace");
        MEGA_FURNACE_MENU = Registry.register(BuiltInRegistries.MENU, id, new MenuType<>(
                (containerId, inv) -> new MegaFurnaceMenu(MEGA_FURNACE_MENU, containerId, inv, ModRegistries::isSmeltingFilter),
                FeatureFlags.VANILLA_SET));

        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "smelting_filter");
        SMELTING_FILTER_MENU = Registry.register(BuiltInRegistries.MENU, id, new MenuType<>(
                (containerId, inv) -> new SmeltingFilterMenu(SMELTING_FILTER_MENU, containerId, inv, ModRegistries::isSmeltingFilter),
                FeatureFlags.VANILLA_SET));

        // Creative Tab
        id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "main");
        ResourceKey<CreativeModeTab> tabKey = ResourceKey.create(Registries.CREATIVE_MODE_TAB, id);
        TAB = net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.portablemegachest"))
                .icon(() -> MEGA_CHEST_ITEM.getDefaultInstance())
                .displayItems((params, output) -> {
                    output.accept(MEGA_HANDBOOK.getDefaultInstance());
                    output.accept(MEGA_CHEST_COMPASS.getDefaultInstance());
                    output.accept(MEGA_CHEST_MAP_ITEM.getDefaultInstance());
                    for (MegaChestTier tier : MegaChestTier.values()) {
                        output.accept(enderStack(tier));
                    }
                    for (MegaChestTier tier : MegaChestTier.values()) {
                        output.accept(shulkerStack(tier));
                    }
                    for (MegaChestTier tier : MegaChestTier.values()) {
                        output.accept(wrenchStack(tier));
                    }
                    for (MegaChestTier tier : MegaChestTier.values()) {
                        output.accept(furnaceStack(tier));
                    }
                    output.accept(SMELTING_FILTER_ITEM.getDefaultInstance());
                    for (MegaChestTier tier : MegaChestTier.values()) {
                        output.accept(stack(MegaChestWood.OAK, tier));
                    }
                    for (MegaChestWood wood : MegaChestWood.values()) {
                        if (wood == MegaChestWood.OAK) continue;
                        output.accept(stack(wood, MegaChestTier.GOLD));
                    }
                })
                .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, tabKey, TAB);
    }

    private static ItemStack stack(MegaChestWood wood, MegaChestTier tier) {
        ItemStack s = MEGA_CHEST_ITEM.getDefaultInstance();
        s.set(DataComponents.BLOCK_STATE, MegaChestItem.stateFor(wood, tier));
        return s;
    }

    private static ItemStack enderStack(MegaChestTier tier) {
        ItemStack s = MEGA_ENDER_CHEST_ITEM.getDefaultInstance();
        s.set(DataComponents.BLOCK_STATE, MegaEnderChestItem.stateFor(tier));
        return s;
    }

    private static ItemStack wrenchStack(MegaChestTier tier) {
        ItemStack s = MEGA_WRENCH_ITEM.getDefaultInstance();
        s.set(MEGA_WRENCH_TIER, tier);
        return s;
    }

    private static ItemStack furnaceStack(MegaChestTier tier) {
        ItemStack s = MEGA_FURNACE_ITEM.getDefaultInstance();
        s.set(DataComponents.BLOCK_STATE, MegaFurnaceStates.stateFor(tier));
        return s;
    }

    public static boolean isSmeltingFilter(ItemStack stack) {
        return stack.is(SMELTING_FILTER_ITEM);
    }

    private static ItemStack shulkerStack(MegaChestTier tier) {
        ItemStack s = MEGA_SHULKER_BOX_ITEM.getDefaultInstance();
        s.set(DataComponents.BLOCK_STATE, MegaShulkerBoxItem.stateFor(tier));
        return s;
    }
}
