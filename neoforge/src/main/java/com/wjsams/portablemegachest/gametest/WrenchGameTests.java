package com.wjsams.portablemegachest.gametest;

import java.util.HashSet;
import java.util.List;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestBlock;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaChestWood;
import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.component.MegaChestMap;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.component.PackedStorageNetwork;
import com.wjsams.portablemegachest.event.MegaChestDeathEvents;
import com.wjsams.portablemegachest.item.MegaChestMapItem;
import com.wjsams.portablemegachest.item.PortableMegaWrenchItem;
import com.wjsams.portablemegachest.item.PortableMegaWrenchItem.Outcome;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/** Portable Mega Wrench: pack/place round trip, rotation, locked walls, atomic placement, anti-nesting, death cache. */
final class WrenchGameTests {
    private WrenchGameTests() {}

    /** Pack a two-chest + table network, place it elsewhere: contents, tier, and layout survive; the wrench empties. */
    static void packPlaceRoundTrip(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 9, 9);
        helper.assertTrue(GameTestSupport.placePmc(helper, new BlockPos(2, 1, 2),
                GameTestSupport.megaChestStack(MegaChestTier.IRON, MegaChestWood.SPRUCE,
                        GameTestSupport.diamondsInSlot0(27, 8), null)), "place first chest");
        helper.assertTrue(GameTestSupport.placePmc(helper, new BlockPos(3, 1, 2),
                GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null)), "place second chest");
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.CRAFTING_TABLE);

        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack wrench = wrench(MegaChestTier.IRON);
        Outcome packed = PortableMegaWrenchItem.pack(level, abs(helper, 2, 1, 2), Direction.NORTH, player, wrench);
        helper.assertTrue(packed.result() == InteractionResult.SUCCESS, "pack should succeed");
        helper.assertTrue(airAt(helper, 2, 1, 2) && airAt(helper, 3, 1, 2) && airAt(helper, 4, 1, 2),
                "packed network must leave the world");

        PackedStorageNetwork network = wrench.get(ModRegistries.PACKED_NETWORK.get());
        helper.assertTrue(network != null, "wrench should hold the network");
        helper.assertValueEqual(network.storageCount(), 2, "storage count");
        helper.assertValueEqual(network.tableCount(), 1, "table count");
        helper.assertValueEqual(network.totalItems(), 8, "total items");

        Outcome placed = PortableMegaWrenchItem.place(level, abs(helper, 6, 1, 2), Direction.NORTH, wrench);
        helper.assertTrue(placed.result() == InteractionResult.SUCCESS, "place should succeed");
        helper.assertTrue(isBlock(helper, 6, 1, 2, ModRegistries.MEGA_CHEST.get()), "anchor chest");
        helper.assertTrue(isBlock(helper, 7, 1, 2, ModRegistries.MEGA_CHEST.get()), "second chest keeps offset");
        helper.assertTrue(isBlock(helper, 8, 1, 2, Blocks.CRAFTING_TABLE), "table keeps offset");

        MegaChestBlockEntity be = GameTestSupport.requirePmc(helper, new BlockPos(6, 1, 2));
        helper.assertTrue(GameTestSupport.inventoryContains(be.getInventory(), new ItemStack(Items.DIAMOND, 8)),
                "placed chest lost its diamonds");
        helper.assertValueEqual(
                level.getBlockState(abs(helper, 6, 1, 2)).getValue(MegaChestBlock.TIER),
                MegaChestTier.IRON,
                "placed chest tier");
        helper.assertTrue(!wrench.has(ModRegistries.PACKED_NETWORK.get()), "wrench should be empty after placing");
        helper.succeed();
    }

    /** The layout rotates by the difference between pickup and placement facing (NORTH to EAST = one clockwise turn). */
    static void placeRotatesToFacing(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 9, 9);
        helper.assertTrue(GameTestSupport.placePmc(helper, new BlockPos(2, 1, 2),
                GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null)), "place anchor chest");
        helper.assertTrue(GameTestSupport.placePmc(helper, new BlockPos(2, 1, 3),
                GameTestSupport.megaChestStack(MegaChestTier.IRON, MegaChestWood.SPRUCE, null, null)), "place south chest");

        ServerLevel level = helper.getLevel();
        ItemStack wrench = wrench(MegaChestTier.GOLD);
        Outcome packed = PortableMegaWrenchItem.pack(level, abs(helper, 2, 1, 2), Direction.NORTH,
                helper.makeMockServerPlayerInLevel(), wrench);
        helper.assertTrue(packed.result() == InteractionResult.SUCCESS, "pack should succeed");

        Outcome placed = PortableMegaWrenchItem.place(level, abs(helper, 6, 1, 6), Direction.EAST, wrench);
        helper.assertTrue(placed.result() == InteractionResult.SUCCESS, "place should succeed");

        // Offset (0,0,1) rotated one clockwise quarter turn becomes (-1,0,0).
        helper.assertTrue(isBlock(helper, 6, 1, 6, ModRegistries.MEGA_CHEST.get()), "anchor chest");
        helper.assertTrue(isBlock(helper, 5, 1, 6, ModRegistries.MEGA_CHEST.get()), "rotated second chest");
        helper.assertValueEqual(
                level.getBlockState(abs(helper, 6, 1, 6)).getValue(MegaChestBlock.FACING),
                Direction.EAST,
                "anchor chest facing");
        helper.assertValueEqual(
                level.getBlockState(abs(helper, 5, 1, 6)).getValue(MegaChestBlock.FACING),
                Direction.EAST,
                "rotated chest facing");
        helper.succeed();
    }

    /** A locked chest is a wall: it cannot be packed and it is not swallowed by a network around it. */
    static void lockedChestIsWall(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 9, 9);
        helper.assertTrue(GameTestSupport.placePmc(helper, new BlockPos(2, 1, 2),
                GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null)), "place open chest");
        helper.assertTrue(GameTestSupport.placePmc(helper, new BlockPos(3, 1, 2),
                GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null,
                        new MegaLock("secret", true))), "place locked chest");

        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack wrench = wrench(MegaChestTier.GOLD);
        Outcome lockedAttempt = PortableMegaWrenchItem.pack(level, abs(helper, 3, 1, 2), Direction.NORTH, player, wrench);
        helper.assertTrue(lockedAttempt.result() == InteractionResult.FAIL, "locked chest must not be packed");
        helper.assertTrue(!wrench.has(ModRegistries.PACKED_NETWORK.get()), "failed pack must not fill the wrench");

        Outcome openPack = PortableMegaWrenchItem.pack(level, abs(helper, 2, 1, 2), Direction.NORTH, player, wrench);
        helper.assertTrue(openPack.result() == InteractionResult.SUCCESS, "open chest should pack");
        PackedStorageNetwork network = wrench.get(ModRegistries.PACKED_NETWORK.get());
        helper.assertValueEqual(network.storageCount(), 1, "locked chest must count as a wall");
        helper.assertTrue(isBlock(helper, 3, 1, 2, ModRegistries.MEGA_CHEST.get()), "locked chest must stay in place");
        helper.succeed();
    }

    /** If any target is blocked, nothing is placed and the network stays in the wrench. */
    static void blockedPlacementIsAtomic(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 9, 9);
        helper.assertTrue(GameTestSupport.placePmc(helper, new BlockPos(2, 1, 2),
                GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null)), "place first chest");
        helper.assertTrue(GameTestSupport.placePmc(helper, new BlockPos(2, 1, 3),
                GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null)), "place second chest");

        ServerLevel level = helper.getLevel();
        ItemStack wrench = wrench(MegaChestTier.GOLD);
        Outcome packed = PortableMegaWrenchItem.pack(level, abs(helper, 2, 1, 2), Direction.NORTH,
                helper.makeMockServerPlayerInLevel(), wrench);
        helper.assertTrue(packed.result() == InteractionResult.SUCCESS, "pack should succeed");

        helper.setBlock(new BlockPos(6, 1, 7), Blocks.STONE);
        Outcome placed = PortableMegaWrenchItem.place(level, abs(helper, 6, 1, 6), Direction.NORTH, wrench);
        helper.assertTrue(placed.result() == InteractionResult.FAIL, "blocked placement must fail");
        helper.assertTrue(airAt(helper, 6, 1, 6), "first target must stay empty when a later target is blocked");
        helper.assertTrue(wrench.has(ModRegistries.PACKED_NETWORK.get()), "failed placement keeps the network");
        helper.succeed();
    }

    /** Packed or empty wrenches are never accepted into storage, so a network cannot be nested. */
    static void packedWrenchCannotNest(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 9, 9);
        helper.assertTrue(GameTestSupport.placePmc(helper, new BlockPos(2, 1, 2),
                GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null)), "place chest");
        helper.assertTrue(GameTestSupport.placePmsb(helper, new BlockPos(3, 1, 2),
                GameTestSupport.megaShulkerStack(MegaChestTier.GOLD, null, null)), "place shulker");

        ItemStack packed = wrench(MegaChestTier.GOLD);
        packed.set(ModRegistries.PACKED_NETWORK.get(), new PackedStorageNetwork(Direction.NORTH, 0, List.of()));
        ItemStack empty = wrench(MegaChestTier.GOLD);

        MegaChestBlockEntity chest = GameTestSupport.requirePmc(helper, new BlockPos(2, 1, 2));
        helper.assertTrue(!GameTestSupport.isValidInsert(chest.getInventory(), packed), "chest accepts packed wrench");
        helper.assertTrue(!GameTestSupport.isValidInsert(chest.getInventory(), empty), "chest accepts empty wrench");
        helper.assertTrue(!GameTestSupport.isValidInsert(
                GameTestSupport.requirePmsb(helper, new BlockPos(3, 1, 2)).getInventory(), packed),
                "shulker accepts packed wrench");
        helper.succeed();
    }

    /** Packing from an upper row still anchors the bottom of the network at y=0 so it places on top of the ground. */
    static void packFromUpperRowAnchorsBottom(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 9, 9);
        helper.assertTrue(GameTestSupport.placePmc(helper, new BlockPos(2, 1, 2),
                GameTestSupport.megaChestStack(MegaChestTier.IRON, MegaChestWood.OAK, null, null)), "place bottom chest");
        helper.assertTrue(GameTestSupport.placePmc(helper, new BlockPos(2, 2, 2),
                GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null)), "place top chest");

        ServerLevel level = helper.getLevel();
        ItemStack wrench = wrench(MegaChestTier.GOLD);
        // Click the upper chest (y=2), not the bottom chest (y=1).
        Outcome packed = PortableMegaWrenchItem.pack(level, abs(helper, 2, 2, 2), Direction.NORTH,
                helper.makeMockServerPlayerInLevel(), wrench);
        helper.assertTrue(packed.result() == InteractionResult.SUCCESS, "pack from top row should succeed");

        // Place onto the stone floor (anchor at y=1, right above stone at y=0).
        Outcome placed = PortableMegaWrenchItem.place(level, abs(helper, 6, 1, 2), Direction.NORTH, wrench);
        helper.assertTrue(placed.result() == InteractionResult.SUCCESS, "place on floor should succeed");
        helper.assertTrue(isBlock(helper, 6, 1, 2, ModRegistries.MEGA_CHEST.get()), "bottom chest should sit at y=1");
        helper.assertTrue(isBlock(helper, 6, 2, 2, ModRegistries.MEGA_CHEST.get()), "top chest should sit at y=2");
        helper.succeed();
    }

    // --- helpers ------------------------------------------------------------

    /** A packed wrench lands in a vanilla chest near the death site, with a death-only cache map. */
    static void deathCachesPackedWrench(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 5);
        ServerLevel level = helper.getLevel();
        ItemStack packed = wrench(MegaChestTier.DIAMOND);
        packed.set(ModRegistries.PACKED_NETWORK.get(), new PackedStorageNetwork(Direction.NORTH, 0, List.of()));
        helper.assertTrue(MegaChestDeathEvents.isPackedWrench(packed), "packed wrench needs death protection");
        helper.assertFalse(MegaChestDeathEvents.isPackedWrench(wrench(MegaChestTier.DIAMOND)),
                "empty wrench drops normally");

        BlockPos cachePos = MegaChestDeathEvents.placeWrenchCache(
                level, abs(helper, 3, 1, 3), Direction.NORTH, List.of(packed), new HashSet<>());
        helper.assertTrue(cachePos != null, "cache chest should find a safe spot");
        helper.assertTrue(level.getBlockState(cachePos).is(Blocks.CHEST), "cache is a vanilla chest");
        helper.assertTrue(level.getBlockEntity(cachePos) instanceof ChestBlockEntity chest
                        && chest.getItem(0).has(ModRegistries.PACKED_NETWORK.get()),
                "packed wrench should sit in slot 0");

        ItemStack map = new ItemStack(ModRegistries.MEGA_CHEST_MAP_ITEM.get());
        MegaChestMapItem.bindWrenchCacheMap(level, cachePos, map);
        MegaChestMap bound = map.get(ModRegistries.MEGA_CHEST_MAP.get());
        helper.assertTrue(bound != null && bound.wrenchCache(), "map should be a wrench cache map");
        helper.assertValueEqual(bound.target().pos(), cachePos, "map target");
        helper.succeed();
    }

    /** Every dropped Mega item resists fire, lava, explosions, cactus and lightning via the shared tag. */
    static void megaItemsResistDamage(GameTestHelper helper) {
        ItemStack packed = wrench(MegaChestTier.COPPER);
        packed.set(ModRegistries.PACKED_NETWORK.get(), new PackedStorageNetwork(Direction.NORTH, 0, List.of()));
        List<ItemStack> stacks = List.of(
                ModRegistries.MEGA_CHEST_ITEM.get().getDefaultInstance(),
                ModRegistries.MEGA_ENDER_CHEST_ITEM.get().getDefaultInstance(),
                ModRegistries.MEGA_SHULKER_BOX_ITEM.get().getDefaultInstance(),
                ModRegistries.MEGA_FURNACE_ITEM.get().getDefaultInstance(),
                wrench(MegaChestTier.COPPER),
                packed);
        DamageSources sources = helper.getLevel().damageSources();
        List<DamageSource> hazards = List.of(
                sources.inFire(), sources.lava(), sources.explosion(null, null), sources.cactus(), sources.lightningBolt());
        for (ItemStack stack : stacks) {
            DamageResistant resistant = stack.get(DataComponents.DAMAGE_RESISTANT);
            helper.assertTrue(resistant != null, stack.getItem() + " should carry DAMAGE_RESISTANT");
            for (DamageSource hazard : hazards) {
                helper.assertTrue(resistant.isResistantTo(hazard),
                        stack.getItem() + " should resist " + hazard.getMsgId());
                helper.assertFalse(stack.canBeHurtBy(hazard), stack.getItem() + " hurt by " + hazard.getMsgId());
            }
        }
        helper.succeed();
    }

    private static ItemStack wrench(MegaChestTier tier) {
        ItemStack stack = ModRegistries.MEGA_WRENCH_ITEM.get().getDefaultInstance();
        stack.set(ModRegistries.MEGA_WRENCH_TIER.get(), tier);
        return stack;
    }

    private static BlockPos abs(GameTestHelper helper, int x, int y, int z) {
        return helper.absolutePos(new BlockPos(x, y, z));
    }

    private static boolean isBlock(GameTestHelper helper, int x, int y, int z, net.minecraft.world.level.block.Block block) {
        return helper.getLevel().getBlockState(abs(helper, x, y, z)).is(block);
    }

    private static boolean airAt(GameTestHelper helper, int x, int y, int z) {
        return helper.getLevel().getBlockState(abs(helper, x, y, z)).isAir();
    }
}
