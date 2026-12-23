package com.wjsams.portablemegachest.gametest;

import java.util.List;
import java.util.function.Consumer;

import com.wjsams.portablemegachest.PortableMegaChestMod;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * NeoForge GameTests covering automatable checks from the private TESTING-RUNBOOK.
 * Run locally with: {@code ./gradlew :neoforge:runGameTestServer}
 */
public final class ModGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
            DeferredRegister.create(BuiltInRegistries.TEST_FUNCTION, PortableMegaChestMod.MOD_ID);

    private static final Identifier ARENA = id("empty_11x7x11");
    private static final Identifier SMALL = id("empty_7x5x7");

    // --- PMC ---
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMC_PLACE_PICKUP =
            fn("pmc_place_pickup_preserves", PmcGameTests::placePickupPreserves);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMC_HOPPER_LOCK =
            fn("pmc_hopper_lock_capability", PmcGameTests::hopperLockCapability);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMC_NESTING_REJECT =
            fn("pmc_rejects_nested_mega", PmcGameTests::rejectsNestedMega);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMC_SELECTED_SLOT =
            fn("pmc_sneak_pickup_selected_slot", PmcGameTests::sneakPickupSelectedSlot);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMC_IMMUNITY =
            fn("pmc_item_cannot_be_hurt", PmcGameTests::itemCannotBeHurt);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMC_BLAST =
            fn("pmc_blast_resistance", PmcGameTests::blastResistance);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMC_CAPACITY =
            fn("pmc_placed_capacity_matches_tier", PmcGameTests::placedCapacityMatchesTier);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMC_SETBLOCK_CAPACITY =
            fn("pmc_setblock_short_inventory_keeps_capacity", PmcGameTests::setblockShortInventoryKeepsCapacity);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMC_TIER_UPGRADE_RECIPE =
            fn("pmc_tier_upgrade_recipe", PmcGameTests::tierUpgradeRecipe);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMC_LID_VIEWERS =
            fn("pmc_lid_tracks_viewers", PmcGameTests::lidTracksViewers);

    // --- PMEC ---
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMEC_NO_CONTENTS_ON_ITEM =
            fn("pmec_item_carries_no_contents", PmecGameTests::itemCarriesNoContents);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMEC_METAL_TIER =
            fn("pmec_metal_tier_survives_pickup", PmecGameTests::metalTierSurvivesPickup);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMEC_SHARED_INVENTORY =
            fn("pmec_shared_personal_inventory", PmecGameTests::sharedPersonalInventory);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMEC_NOT_IN_NETWORK =
            fn("pmec_excluded_from_network", PmecGameTests::excludedFromNetwork);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMEC_IMMUNITY =
            fn("pmec_item_cannot_be_hurt", PmecGameTests::itemCannotBeHurt);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMEC_HOPPER_LOCK =
            fn("pmec_hopper_lock_capability", PmecGameTests::hopperLockCapability);

    // --- PMSB ---
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMSB_NESTING_GATES =
            fn("pmsb_nesting_gates", PmsbGameTests::nestingGates);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMSB_VACUUM =
            fn("pmsb_vacuum_absorbs_nearby", PmsbGameTests::vacuumAbsorbsNearby);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMSB_VACUUM_DISABLED =
            fn("pmsb_vacuum_disabled_skips", PmsbGameTests::vacuumDisabledSkips);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMSB_UPGRADE_NOOP =
            fn("pmsb_upgrade_recraft_noop", PmsbGameTests::upgradeRecraftNoop);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMSB_JOINS_NETWORK =
            fn("pmsb_joins_craft_network", PmsbGameTests::joinsCraftNetwork);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMSB_PLACE_PICKUP =
            fn("pmsb_place_pickup_preserves", PmsbGameTests::placePickupPreserves);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMSB_HOPPER_LOCK =
            fn("pmsb_hopper_lock_capability", PmsbGameTests::hopperLockCapability);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMSB_IMMUNITY =
            fn("pmsb_item_cannot_be_hurt", PmsbGameTests::itemCannotBeHurt);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMSB_NESTING_CRAFT =
            fn("pmsb_nesting_upgrade_install", PmsbGameTests::nestingUpgradeInstall);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMSB_VACUUM_OFFHAND =
            fn("pmsb_vacuum_skips_offhand", PmsbGameTests::vacuumSkipsOffhandOnly);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PMSB_VACUUM_BOOK =
            fn("pmsb_vacuum_book_order", PmsbGameTests::vacuumBookOrderPrefersMain);

    // --- Network ---
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> NETWORK_BFS =
            fn("network_face_adjacent_unlocked", NetworkGameTests::faceAdjacentUnlocked);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> NETWORK_LOCKED_WALL =
            fn("network_locked_is_wall", NetworkGameTests::lockedIsWall);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> NETWORK_MIXED =
            fn("network_mixed_pmc_pmsb", NetworkGameTests::mixedPmcAndPmsb);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> NETWORK_BRIDGE =
            fn("network_crafting_table_bridge", NetworkGameTests::craftingTableBridge);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> NETWORK_DIAGONAL =
            fn("network_diagonal_does_not_join", NetworkGameTests::diagonalDoesNotJoin);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> NETWORK_SOFT_CAP =
            fn("network_soft_caps_at_max", NetworkGameTests::softCapsAtMaxNetworkSize);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> NETWORK_HOPPER_INTO_TABLE =
            fn("network_hopper_into_table", NetworkGameTests::hopperIntoTableFillsNetwork);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> NETWORK_TABLE_INPUT_STACKS =
            fn("network_table_input_stacks_then_overflows", NetworkGameTests::tableInputStacksThenOverflows);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> NETWORK_TABLE_INPUT_RULES =
            fn("network_table_input_rules", NetworkGameTests::tableInputRules);

    // --- Portable Mega Wrench ---
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> WRENCH_ROUND_TRIP =
            fn("wrench_pack_place_round_trip", WrenchGameTests::packPlaceRoundTrip);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> WRENCH_ROTATION =
            fn("wrench_place_rotates_to_facing", WrenchGameTests::placeRotatesToFacing);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> WRENCH_LOCKED_WALL =
            fn("wrench_locked_chest_is_wall", WrenchGameTests::lockedChestIsWall);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> WRENCH_ATOMIC =
            fn("wrench_blocked_placement_atomic", WrenchGameTests::blockedPlacementIsAtomic);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> WRENCH_NO_NESTING =
            fn("wrench_packed_cannot_nest", WrenchGameTests::packedWrenchCannotNest);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> WRENCH_BOTTOM_ANCHOR =
            fn("wrench_pack_upper_row_anchors_bottom", WrenchGameTests::packFromUpperRowAnchorsBottom);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> WRENCH_DEATH_CACHE =
            fn("wrench_death_caches_packed_wrench", WrenchGameTests::deathCachesPackedWrench);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MEGA_ITEMS_RESIST_DAMAGE =
            fn("mega_items_resist_damage", WrenchGameTests::megaItemsResistDamage);

    // --- Portable Mega Furnace ---
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FURNACE_LANES =
            fn("furnace_lanes_match_tier", FurnaceGameTests::lanesMatchTier);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FURNACE_PARALLEL =
            fn("furnace_parallel_lanes_smelt", FurnaceGameTests::parallelLanesSmelt);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FURNACE_NETWORK =
            fn("furnace_network_pulls_and_pushes", FurnaceGameTests::networkPullsAndPushes);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FURNACE_FUEL_TAG =
            fn("furnace_fuel_pulled_by_tag_only", FurnaceGameTests::fuelPulledByTagOnly);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FURNACE_EMPTY_FILTER =
            fn("furnace_empty_filter_pulls_nothing", FurnaceGameTests::emptyFilterPullsNothing);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FURNACE_FULL_NETWORK =
            fn("furnace_full_network_keeps_output", FurnaceGameTests::fullNetworkKeepsOutput);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FURNACE_CONNECTOR =
            fn("furnace_connector_and_locked_wall", FurnaceGameTests::connectorAndLockedWall);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FURNACE_WRENCH =
            fn("furnace_wrench_pack_place", FurnaceGameTests::wrenchPacksFurnace);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FURNACE_PICKUP =
            fn("furnace_pickup_preserves", FurnaceGameTests::pickupPreserves);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FURNACE_HOPPER_LOCK =
            fn("furnace_hopper_lock_capability", FurnaceGameTests::hopperLockCapability);

    // --- Death / placement ---
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DEATH_SAFE_SPOT =
            fn("death_safe_placement_rules", DeathGameTests::safePlacementRules);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DEATH_PLACE_PRESERVES =
            fn("death_place_preserves_components", DeathGameTests::placePreservesComponents);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DEATH_FIRE_WATER =
            fn("death_fire_and_water_rules", DeathGameTests::fireAndWaterRules);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DEATH_PMEC_PMSB =
            fn("death_place_pmec_and_pmsb", DeathGameTests::placePmecAndPmsb);
    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DEATH_MAPS_STAY_BOUND =
            fn("death_maps_stay_bound", DeathGameTests::deathMapsStayBound);

    private ModGameTests() {}

    public static void register(IEventBus modBus) {
        TEST_FUNCTIONS.register(modBus);
        modBus.addListener(ModGameTests::onRegisterGameTests);
    }

    private static void onRegisterGameTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> env = event.registerEnvironment(
                id("default"),
                new TestEnvironmentDefinition.AllOf(List.of()));

        register(event, env, PMC_PLACE_PICKUP, ARENA, 200, 5);
        register(event, env, PMC_HOPPER_LOCK, SMALL, 100, 5);
        register(event, env, PMC_NESTING_REJECT, SMALL, 100, 5);
        register(event, env, PMC_SELECTED_SLOT, SMALL, 100, 0);
        register(event, env, PMC_IMMUNITY, SMALL, 40, 0);
        register(event, env, PMC_BLAST, SMALL, 40, 0);
        register(event, env, PMC_CAPACITY, SMALL, 100, 5);
        register(event, env, PMC_SETBLOCK_CAPACITY, SMALL, 100, 5);
        register(event, env, PMC_LID_VIEWERS, SMALL, 100, 5);

        register(event, env, PMEC_NO_CONTENTS_ON_ITEM, SMALL, 100, 5);
        register(event, env, PMEC_METAL_TIER, SMALL, 100, 5);
        register(event, env, PMEC_SHARED_INVENTORY, SMALL, 100, 5);
        register(event, env, PMEC_NOT_IN_NETWORK, ARENA, 100, 5);
        register(event, env, PMEC_IMMUNITY, SMALL, 40, 0);
        register(event, env, PMEC_HOPPER_LOCK, SMALL, 100, 5);

        register(event, env, PMSB_NESTING_GATES, SMALL, 100, 5);
        register(event, env, PMSB_VACUUM, SMALL, 200, 5);
        register(event, env, PMSB_VACUUM_DISABLED, SMALL, 200, 5);
        register(event, env, PMSB_UPGRADE_NOOP, SMALL, 40, 0);
        register(event, env, PMSB_JOINS_NETWORK, ARENA, 100, 5);
        register(event, env, PMSB_PLACE_PICKUP, SMALL, 100, 5);
        register(event, env, PMSB_HOPPER_LOCK, SMALL, 100, 5);
        register(event, env, PMSB_IMMUNITY, SMALL, 40, 0);
        register(event, env, PMSB_NESTING_CRAFT, SMALL, 40, 0);
        register(event, env, PMSB_VACUUM_OFFHAND, SMALL, 200, 5);
        register(event, env, PMSB_VACUUM_BOOK, SMALL, 200, 5);

        register(event, env, NETWORK_BFS, ARENA, 100, 5);
        register(event, env, NETWORK_LOCKED_WALL, ARENA, 100, 5);
        register(event, env, NETWORK_MIXED, ARENA, 100, 5);
        register(event, env, NETWORK_BRIDGE, ARENA, 100, 5);
        register(event, env, NETWORK_DIAGONAL, ARENA, 100, 5);
        register(event, env, NETWORK_SOFT_CAP, ARENA, 100, 5);
        register(event, env, NETWORK_HOPPER_INTO_TABLE, ARENA, 100, 5);
        register(event, env, NETWORK_TABLE_INPUT_STACKS, ARENA, 100, 5);
        register(event, env, NETWORK_TABLE_INPUT_RULES, ARENA, 100, 5);

        register(event, env, DEATH_SAFE_SPOT, ARENA, 100, 5);
        register(event, env, DEATH_PLACE_PRESERVES, SMALL, 100, 5);
        register(event, env, DEATH_FIRE_WATER, ARENA, 100, 5);
        register(event, env, DEATH_PMEC_PMSB, ARENA, 100, 5);
        register(event, env, DEATH_MAPS_STAY_BOUND, SMALL, 100, 5);

        register(event, env, WRENCH_ROUND_TRIP, ARENA, 200, 5);
        register(event, env, WRENCH_ROTATION, ARENA, 200, 5);
        register(event, env, WRENCH_LOCKED_WALL, ARENA, 200, 5);
        register(event, env, WRENCH_ATOMIC, ARENA, 200, 5);
        register(event, env, WRENCH_NO_NESTING, SMALL, 100, 5);
        register(event, env, WRENCH_BOTTOM_ANCHOR, ARENA, 200, 5);
        register(event, env, WRENCH_DEATH_CACHE, SMALL, 100, 5);
        register(event, env, MEGA_ITEMS_RESIST_DAMAGE, SMALL, 40, 0);

        register(event, env, FURNACE_LANES, ARENA, 100, 5);
        register(event, env, FURNACE_PARALLEL, SMALL, 400, 5);
        register(event, env, FURNACE_NETWORK, SMALL, 500, 5);
        register(event, env, FURNACE_FUEL_TAG, SMALL, 100, 5);
        register(event, env, FURNACE_EMPTY_FILTER, SMALL, 100, 5);
        register(event, env, FURNACE_FULL_NETWORK, SMALL, 100, 5);
        register(event, env, FURNACE_CONNECTOR, SMALL, 100, 5);
        register(event, env, FURNACE_WRENCH, ARENA, 200, 5);
        register(event, env, FURNACE_PICKUP, SMALL, 100, 5);
        register(event, env, FURNACE_HOPPER_LOCK, SMALL, 100, 5);
    }

    private static void register(
            RegisterGameTestsEvent event,
            Holder<TestEnvironmentDefinition<?>> env,
            DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> function,
            Identifier structure,
            int maxTicks,
            int setupTicks) {
        event.registerTest(
                function.getId(),
                new FunctionGameTestInstance(
                        function.key(),
                        new TestData<>(env, structure, maxTicks, setupTicks, true, Rotation.NONE)));
    }

    private static DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> fn(
            String name, Consumer<GameTestHelper> impl) {
        return TEST_FUNCTIONS.register(name, () -> impl);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(PortableMegaChestMod.MOD_ID, path);
    }
}
