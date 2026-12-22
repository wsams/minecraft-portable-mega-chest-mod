package com.wjsams.portablemegachest;

import java.util.function.Supplier;
import com.wjsams.portablemegachest.advancement.ModTriggers;
import com.wjsams.portablemegachest.block.MegaChestBlock;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaChestWood;
import com.wjsams.portablemegachest.block.MegaEnderChestBlock;
import com.wjsams.portablemegachest.block.MegaFurnaceBlock;
import com.wjsams.portablemegachest.block.MegaShulkerBoxBlock;
import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaEnderChestBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaFurnaceBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaShulkerBoxBlockEntity;
import com.wjsams.portablemegachest.component.MegaChestMap;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.component.MegaShulkerMods;
import com.wjsams.portablemegachest.component.MegaTrimColor;
import com.wjsams.portablemegachest.component.PackedStorageNetwork;
import com.wjsams.portablemegachest.component.SmeltingFilter;
import com.wjsams.portablemegachest.furnace.MegaFurnaceItem;
import com.wjsams.portablemegachest.furnace.MegaFurnaceMenu;
import com.wjsams.portablemegachest.furnace.MegaFurnaceStates;
import com.wjsams.portablemegachest.furnace.SmeltingFilterItem;
import com.wjsams.portablemegachest.furnace.SmeltingFilterMenu;
import com.wjsams.portablemegachest.guide.MegaHandbookItem;
import com.wjsams.portablemegachest.item.PortableMegaWrenchItem;
import com.wjsams.portablemegachest.item.MegaChestCompassItem;
import com.wjsams.portablemegachest.item.MegaChestItem;
import com.wjsams.portablemegachest.item.MegaChestMapItem;
import com.wjsams.portablemegachest.item.MegaEnderChestItem;
import com.wjsams.portablemegachest.item.MegaShulkerBoxItem;
import com.wjsams.portablemegachest.menu.MegaChestMenu;
import com.wjsams.portablemegachest.menu.MegaCraftingConsoleMenu;
import com.wjsams.portablemegachest.recipe.ModRecipes;
import com.wjsams.portablemegachest.util.MegaItemProtection;

import net.minecraft.advancements.triggers.CriterionTrigger;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import io.netty.buffer.ByteBuf;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRegistries {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PortableMegaChestMod.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PortableMegaChestMod.MOD_ID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, PortableMegaChestMod.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, PortableMegaChestMod.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, PortableMegaChestMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PortableMegaChestMod.MOD_ID);
    public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS =
            DeferredRegister.create(Registries.TRIGGER_TYPE, PortableMegaChestMod.MOD_ID);

    static {
        ModTriggers.ALL.forEach((name, trigger) -> TRIGGERS.register(name, () -> trigger));
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MegaContents>> MEGA_CONTENTS =
            DATA_COMPONENTS.registerComponentType("mega_contents", builder -> builder
                    .persistent(MegaContents.CODEC)
                    .networkSynchronized(MegaContents.STREAM_CODEC)
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MegaLock>> MEGA_LOCK =
            DATA_COMPONENTS.registerComponentType("mega_lock", builder -> builder
                    .persistent(MegaLock.CODEC)
                    .networkSynchronized(MegaLock.STREAM_CODEC)
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MegaChestMap>> MEGA_CHEST_MAP =
            DATA_COMPONENTS.registerComponentType("mega_chest_map", builder -> builder
                    .persistent(MegaChestMap.CODEC)
                    .networkSynchronized(MegaChestMap.STREAM_CODEC)
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MegaShulkerMods>> MEGA_SHULKER_MODS =
            DATA_COMPONENTS.registerComponentType("mega_shulker_mods", builder -> builder
                    .persistent(MegaShulkerMods.CODEC)
                    .networkSynchronized(MegaShulkerMods.STREAM_CODEC)
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MegaTrimColor>> MEGA_TRIM_COLOR =
            DATA_COMPONENTS.registerComponentType("mega_trim_color", builder -> builder
                    .persistent(MegaTrimColor.CODEC)
                    .networkSynchronized(MegaTrimColor.STREAM_CODEC)
                    .cacheEncoding());

    private static final StreamCodec<ByteBuf, MegaChestTier> MEGA_CHEST_TIER_STREAM =
            ByteBufCodecs.VAR_INT.map(i -> MegaChestTier.values()[i], MegaChestTier::ordinal);

    /** Metal tier of a Portable Mega Wrench (sets the carry limit and head tint). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MegaChestTier>> MEGA_WRENCH_TIER =
            DATA_COMPONENTS.registerComponentType("mega_wrench_tier", builder -> builder
                    .persistent(StringRepresentable.fromEnum(MegaChestTier::values))
                    .networkSynchronized(MEGA_CHEST_TIER_STREAM)
                    .cacheEncoding());

    /** Whole storage network packed into a Portable Mega Wrench. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PackedStorageNetwork>> PACKED_NETWORK =
            DATA_COMPONENTS.registerComponentType("packed_network", builder -> builder
                    .persistent(PackedStorageNetwork.CODEC)
                    .networkSynchronized(PackedStorageNetwork.STREAM_CODEC)
                    .cacheEncoding());

    /** Items a Smelting Filter tells a Portable Mega Furnace to pull from its network. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SmeltingFilter>> SMELTING_FILTER =
            DATA_COMPONENTS.registerComponentType("smelting_filter", builder -> builder
                    .persistent(SmeltingFilter.CODEC)
                    .networkSynchronized(SmeltingFilter.STREAM_CODEC)
                    .cacheEncoding());

    // NeoForge 26.3 requires Properties to have the block id set before the Block is constructed.
    // Axe-mineable like a chest, but bedrock-tier blast resist, immobile, and not lava-ignitable.
    public static final DeferredBlock<MegaChestBlock> MEGA_CHEST = BLOCKS.registerBlock(
            "mega_chest",
            MegaChestBlock::new,
            props -> props.mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.5F, MegaChestBlock.BLAST_RESISTANCE)
                    .sound(BlockSoundSets.WOOD)
                    .pushReaction(PushReaction.IMMOVEABLE)
                    // Model is inset 1px; without this, neighbors cull shared faces and you see through floors/walls.
                    .noOcclusion());

    // Default BLOCK_STATE: oak + gold so inventory matches a classic craft.
    public static final DeferredItem<MegaChestItem> MEGA_CHEST_ITEM = ITEMS.registerItem(
            "mega_chest",
            props -> new MegaChestItem(MEGA_CHEST.get(), props),
            props -> MegaItemProtection.protect(props.stacksTo(1))
                    .component(MEGA_CONTENTS.get(), MegaContents.EMPTY)
                    .component(MEGA_LOCK.get(), MegaLock.EMPTY)
                    .component(
                            DataComponents.BLOCK_STATE,
                            MegaChestItem.stateFor(MegaChestWood.OAK, MegaChestTier.GOLD)));

    public static final DeferredBlock<MegaEnderChestBlock> MEGA_ENDER_CHEST = BLOCKS.registerBlock(
            "mega_ender_chest",
            MegaEnderChestBlock::new,
            props -> props.mapColor(MapColor.COLOR_BLACK)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(2.5F, MegaEnderChestBlock.BLAST_RESISTANCE)
                    .sound(BlockSoundSets.STONE)
                    .pushReaction(PushReaction.IMMOVEABLE)
                    .noOcclusion());

    public static final DeferredItem<MegaEnderChestItem> MEGA_ENDER_CHEST_ITEM = ITEMS.registerItem(
            "mega_ender_chest",
            props -> new MegaEnderChestItem(MEGA_ENDER_CHEST.get(), props),
            props -> MegaItemProtection.protect(props.stacksTo(1))
                    .component(MEGA_LOCK.get(), MegaLock.EMPTY)
                    .component(DataComponents.BLOCK_STATE, MegaEnderChestItem.stateFor(MegaChestTier.DIAMOND)));

    public static final DeferredBlock<MegaShulkerBoxBlock> MEGA_SHULKER_BOX = BLOCKS.registerBlock(
            "mega_shulker_box",
            MegaShulkerBoxBlock::new,
            props -> props.mapColor(MapColor.COLOR_PURPLE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(2.5F, MegaShulkerBoxBlock.BLAST_RESISTANCE)
                    .sound(BlockSoundSets.STONE)
                    .pushReaction(PushReaction.IMMOVEABLE)
                    .noOcclusion());

    public static final DeferredItem<MegaShulkerBoxItem> MEGA_SHULKER_BOX_ITEM = ITEMS.registerItem(
            "mega_shulker_box",
            props -> new MegaShulkerBoxItem(MEGA_SHULKER_BOX.get(), props),
            props -> MegaItemProtection.protect(props.stacksTo(1))
                    .component(MEGA_CONTENTS.get(), MegaContents.EMPTY)
                    .component(MEGA_LOCK.get(), MegaLock.EMPTY)
                    .component(
                            DataComponents.BLOCK_STATE,
                            MegaShulkerBoxItem.stateFor(MegaChestTier.GOLD)));

    public static final DeferredBlock<MegaFurnaceBlock> MEGA_FURNACE = BLOCKS.registerBlock(
            "mega_furnace",
            MegaFurnaceBlock::new,
            props -> props.mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(2.5F, MegaFurnaceBlock.BLAST_RESISTANCE)
                    .sound(BlockSoundSets.STONE)
                    .lightLevel(state -> state.getValue(MegaFurnaceStates.LIT) ? 13 : 0)
                    .pushReaction(PushReaction.IMMOVEABLE)
                    .noOcclusion());

    public static final DeferredItem<MegaFurnaceItem> MEGA_FURNACE_ITEM = ITEMS.registerItem(
            "mega_furnace",
            props -> new MegaFurnaceItem(MEGA_FURNACE.get(), props),
            props -> MegaItemProtection.protect(props.stacksTo(1))
                    .component(DataComponents.BLOCK_STATE, MegaFurnaceStates.stateFor(MegaChestTier.GOLD)));

    public static final DeferredHolder<MenuType<?>, MenuType<SmeltingFilterMenu>> SMELTING_FILTER_MENU = MENUS.register(
            "smelting_filter",
            () -> new MenuType<>((id, inv) -> new SmeltingFilterMenu(
                    ModRegistries.SMELTING_FILTER_MENU.get(), id, inv, ModRegistries::isSmeltingFilter), FeatureFlags.VANILLA_SET));

    public static final DeferredItem<SmeltingFilterItem> SMELTING_FILTER_ITEM = ITEMS.registerItem(
            "smelting_filter",
            props -> new SmeltingFilterItem(props, SMELTING_FILTER, SMELTING_FILTER_MENU),
            props -> props.stacksTo(16));

    public static final DeferredItem<PortableMegaWrenchItem> MEGA_WRENCH_ITEM = ITEMS.registerItem(
            "mega_wrench",
            PortableMegaWrenchItem::new,
            props -> MegaItemProtection.protect(props.stacksTo(1))
                    .component(MEGA_WRENCH_TIER.get(), MegaChestTier.GOLD));

    public static final DeferredItem<MegaChestCompassItem> MEGA_CHEST_COMPASS = ITEMS.registerItem(
            "mega_chest_compass",
            MegaChestCompassItem::new,
            props -> props.stacksTo(1));

    public static final DeferredItem<MegaChestMapItem> MEGA_CHEST_MAP_ITEM = ITEMS.registerItem(
            "mega_chest_map",
            MegaChestMapItem::new,
            props -> props.stacksTo(1)
                    .component(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY));

    public static final DeferredItem<MegaHandbookItem> MEGA_HANDBOOK = ITEMS.registerItem(
            "mega_handbook",
            MegaHandbookItem::new,
            props -> props.stacksTo(1));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MegaChestBlockEntity>> MEGA_CHEST_BE =
            BLOCK_ENTITY_TYPES.register("mega_chest",
                    () -> new BlockEntityType<>(MegaChestBlockEntity::new, MEGA_CHEST.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MegaEnderChestBlockEntity>> MEGA_ENDER_CHEST_BE =
            BLOCK_ENTITY_TYPES.register("mega_ender_chest",
                    () -> new BlockEntityType<>(MegaEnderChestBlockEntity::new, MEGA_ENDER_CHEST.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MegaShulkerBoxBlockEntity>> MEGA_SHULKER_BOX_BE =
            BLOCK_ENTITY_TYPES.register("mega_shulker_box",
                    () -> new BlockEntityType<>(MegaShulkerBoxBlockEntity::new, MEGA_SHULKER_BOX.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MegaFurnaceBlockEntity>> MEGA_FURNACE_BE =
            BLOCK_ENTITY_TYPES.register("mega_furnace",
                    () -> new BlockEntityType<>(MegaFurnaceBlockEntity::new, MEGA_FURNACE.get()));

    public static final DeferredHolder<MenuType<?>, MenuType<MegaFurnaceMenu>> MEGA_FURNACE_MENU = MENUS.register(
            "mega_furnace",
            () -> new MenuType<>((id, inv) -> new MegaFurnaceMenu(
                    ModRegistries.MEGA_FURNACE_MENU.get(), id, inv, ModRegistries::isSmeltingFilter), FeatureFlags.VANILLA_SET));

    public static final DeferredHolder<MenuType<?>, MenuType<MegaChestMenu>> MEGA_CHEST_MENU = MENUS.register("mega_chest",
            () -> IMenuTypeExtension.create(MegaChestMenu::fromNetwork));

    public static final DeferredHolder<MenuType<?>, MenuType<MegaCraftingConsoleMenu>> MEGA_CRAFTING_CONSOLE = MENUS.register(
            "mega_crafting_console",
            () -> IMenuTypeExtension.create(MegaCraftingConsoleMenu::fromNetwork));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = CREATIVE_TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.portablemegachest"))
                    .icon(() -> MEGA_CHEST_ITEM.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(MEGA_HANDBOOK.get().getDefaultInstance());
                        output.accept(MEGA_CHEST_COMPASS.get().getDefaultInstance());
                        output.accept(MEGA_CHEST_MAP_ITEM.get().getDefaultInstance());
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
                        output.accept(SMELTING_FILTER_ITEM.get().getDefaultInstance());
                        // Compact tab: each tier in oak, plus every wood in gold.
                        for (MegaChestTier tier : MegaChestTier.values()) {
                            output.accept(stack(MegaChestWood.OAK, tier));
                        }
                        for (MegaChestWood wood : MegaChestWood.values()) {
                            if (wood == MegaChestWood.OAK) {
                                continue; // already added as gold oak above
                            }
                            output.accept(stack(wood, MegaChestTier.GOLD));
                        }
                    })
                    .build());

    private static ItemStack stack(MegaChestWood wood, MegaChestTier tier) {
        ItemStack stack = MEGA_CHEST_ITEM.get().getDefaultInstance();
        stack.set(DataComponents.BLOCK_STATE, MegaChestItem.stateFor(wood, tier));
        return stack;
    }

    private static ItemStack enderStack(MegaChestTier tier) {
        ItemStack stack = MEGA_ENDER_CHEST_ITEM.get().getDefaultInstance();
        stack.set(DataComponents.BLOCK_STATE, MegaEnderChestItem.stateFor(tier));
        return stack;
    }

    private static ItemStack shulkerStack(MegaChestTier tier) {
        ItemStack stack = MEGA_SHULKER_BOX_ITEM.get().getDefaultInstance();
        stack.set(DataComponents.BLOCK_STATE, MegaShulkerBoxItem.stateFor(tier));
        return stack;
    }

    private static ItemStack wrenchStack(MegaChestTier tier) {
        ItemStack stack = MEGA_WRENCH_ITEM.get().getDefaultInstance();
        stack.set(MEGA_WRENCH_TIER.get(), tier);
        return stack;
    }

    private static ItemStack furnaceStack(MegaChestTier tier) {
        ItemStack stack = MEGA_FURNACE_ITEM.get().getDefaultInstance();
        stack.set(DataComponents.BLOCK_STATE, MegaFurnaceStates.stateFor(tier));
        return stack;
    }

    public static boolean isSmeltingFilter(ItemStack stack) {
        return stack.is(SMELTING_FILTER_ITEM.get());
    }

    private ModRegistries() {}

    public static void register(IEventBus bus) {
        DATA_COMPONENTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITY_TYPES.register(bus);
        MENUS.register(bus);
        CREATIVE_TABS.register(bus);
        TRIGGERS.register(bus);
        ModRecipes.register(bus);
    }
}
