package com.wjsams.portablemegachest.gametest;

import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaChestWood;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.component.MegaShulkerMods;
import com.wjsams.portablemegachest.config.MegaChestConfig;
import com.wjsams.portablemegachest.network.MegaChestNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

final class NetworkGameTests {
    private NetworkGameTests() {}

    /** Runbook §4: face-adjacent unlocked PMC + crafting tables form a network. */
    static void faceAdjacentUnlocked(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 7, 3);
        BlockPos left = new BlockPos(2, 1, 2);
        BlockPos table = new BlockPos(3, 1, 2);
        BlockPos right = new BlockPos(4, 1, 2);
        BlockPos far = new BlockPos(6, 1, 2); // diagonal/gap — should not join via empty air

        helper.setBlock(table, Blocks.CRAFTING_TABLE);
        ItemStack chest = GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null);
        helper.assertTrue(GameTestSupport.placePmc(helper, left, chest), "place left PMC");
        helper.assertTrue(GameTestSupport.placePmc(helper, right, chest.copy()), "place right PMC");
        helper.assertTrue(GameTestSupport.placePmc(helper, far, chest.copy()), "place far PMC");

        MegaChestNetwork network = MegaChestNetwork.discoverFrom(
                helper.getLevel(), helper.absolutePos(table));
        helper.assertValueEqual(network.chestCount(), 2, "only face-adjacent chests should join");
        helper.assertTrue(network.chestPositions().contains(helper.absolutePos(left)), "left missing");
        helper.assertTrue(network.chestPositions().contains(helper.absolutePos(right)), "right missing");
        helper.assertFalse(network.chestPositions().contains(helper.absolutePos(far)),
                "gapped chest must not join");
        helper.succeed();
    }

    /** Runbook §4 / §6: locked chests are not members and block BFS. */
    static void lockedIsWall(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 7, 3);
        BlockPos a = new BlockPos(2, 1, 2);
        BlockPos locked = new BlockPos(3, 1, 2);
        BlockPos b = new BlockPos(4, 1, 2);
        BlockPos table = new BlockPos(2, 1, 3);

        helper.setBlock(table, Blocks.CRAFTING_TABLE);
        ItemStack open = GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null);
        ItemStack lockedStack = GameTestSupport.megaChestStack(
                MegaChestTier.GOLD, MegaChestWood.OAK, null, new MegaLock("wall", true));

        helper.assertTrue(GameTestSupport.placePmc(helper, a, open), "place A");
        helper.assertTrue(GameTestSupport.placePmc(helper, locked, lockedStack), "place locked");
        helper.assertTrue(GameTestSupport.placePmc(helper, b, open.copy()), "place B");
        helper.assertTrue(GameTestSupport.requirePmc(helper, locked).isLocked(), "middle should be locked");

        // From the table (adjacent to A only): network sees A, not locked, not B beyond the wall.
        MegaChestNetwork network = MegaChestNetwork.discoverFrom(
                helper.getLevel(), helper.absolutePos(table));
        helper.assertValueEqual(network.chestCount(), 1, "locked wall should hide B");
        helper.assertTrue(network.chestPositions().contains(helper.absolutePos(a)), "A missing");
        helper.assertFalse(network.chestPositions().contains(helper.absolutePos(locked)),
                "locked must not be a member");
        helper.assertFalse(network.chestPositions().contains(helper.absolutePos(b)),
                "B beyond locked wall must not be a member");
        helper.succeed();
    }

    /** Spec storage-network.md: unlocked PMC + PMSB are equal members. */
    static void mixedPmcAndPmsb(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 3);
        BlockPos table = new BlockPos(3, 1, 2);
        BlockPos pmc = new BlockPos(2, 1, 2);
        BlockPos pmsb = new BlockPos(4, 1, 2);
        helper.setBlock(table, Blocks.CRAFTING_TABLE);
        helper.assertTrue(GameTestSupport.placePmc(helper, pmc,
                GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null)), "place PMC");
        helper.assertTrue(GameTestSupport.placePmsb(helper, pmsb,
                GameTestSupport.megaShulkerStack(MegaChestTier.IRON, MegaShulkerMods.NONE, null)), "place PMSB");

        MegaChestNetwork network = MegaChestNetwork.discoverFrom(
                helper.getLevel(), helper.absolutePos(table));
        helper.assertValueEqual(network.chestCount(), 2, "mixed PMC+PMSB should both join");
        helper.assertTrue(network.chestPositions().contains(helper.absolutePos(pmc)), "PMC missing");
        helper.assertTrue(network.chestPositions().contains(helper.absolutePos(pmsb)), "PMSB missing");
        helper.succeed();
    }

    /** Spec storage-network.md: crafting tables bridge without counting toward the cap. */
    static void craftingTableBridge(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 7, 3);
        BlockPos left = new BlockPos(2, 1, 2);
        BlockPos tableA = new BlockPos(3, 1, 2);
        BlockPos tableB = new BlockPos(4, 1, 2);
        BlockPos right = new BlockPos(5, 1, 2);
        helper.setBlock(tableA, Blocks.CRAFTING_TABLE);
        helper.setBlock(tableB, Blocks.CRAFTING_TABLE);
        ItemStack chest = GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null);
        helper.assertTrue(GameTestSupport.placePmc(helper, left, chest), "place left");
        helper.assertTrue(GameTestSupport.placePmc(helper, right, chest.copy()), "place right");

        MegaChestNetwork network = MegaChestNetwork.discoverFrom(
                helper.getLevel(), helper.absolutePos(tableA));
        helper.assertValueEqual(network.chestCount(), 2, "tables should bridge both chests");
        helper.succeed();
    }

    /** Spec storage-network.md: diagonals never join. */
    static void diagonalDoesNotJoin(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 5);
        BlockPos table = new BlockPos(2, 1, 2);
        BlockPos diagonal = new BlockPos(3, 1, 3);
        helper.setBlock(table, Blocks.CRAFTING_TABLE);
        helper.assertTrue(GameTestSupport.placePmc(helper, diagonal,
                GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null)),
                "place diagonal PMC");

        MegaChestNetwork network = MegaChestNetwork.discoverFrom(
                helper.getLevel(), helper.absolutePos(table));
        helper.assertValueEqual(network.chestCount(), 0, "diagonal neighbor must not join");
        helper.succeed();
    }

    /** Spec config.md / storage-network.md: soft-cap at maxNetworkSize. */
    static void softCapsAtMaxNetworkSize(GameTestHelper helper) {
        MegaChestConfig.setAccess(new MegaChestConfig.Access() {
            @Override
            public int slotsFor(com.wjsams.portablemegachest.block.MegaChestTier tier) {
                return MegaChestConfig.Access.DEFAULTS.slotsFor(tier);
            }

            @Override
            public int maxNetworkSize() {
                return 2;
            }

            @Override
            public boolean deathPlaceChests() {
                return true;
            }
        });
        try {
            GameTestSupport.stoneFloor(helper, 1, 1, 7, 3);
            BlockPos table = new BlockPos(2, 1, 2);
            BlockPos a = new BlockPos(3, 1, 2);
            BlockPos b = new BlockPos(4, 1, 2);
            BlockPos c = new BlockPos(5, 1, 2);
            helper.setBlock(table, Blocks.CRAFTING_TABLE);
            ItemStack chest = GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null);
            helper.assertTrue(GameTestSupport.placePmc(helper, a, chest), "place A");
            helper.assertTrue(GameTestSupport.placePmc(helper, b, chest.copy()), "place B");
            helper.assertTrue(GameTestSupport.placePmc(helper, c, chest.copy()), "place C");

            MegaChestNetwork network = MegaChestNetwork.discoverFrom(
                    helper.getLevel(), helper.absolutePos(table));
            helper.assertValueEqual(network.chestCount(), 2, "cap of 2 must exclude the third chest");
            helper.assertFalse(network.chestPositions().contains(helper.absolutePos(c)),
                    "third chest beyond cap must not be a member");
            helper.succeed();
        } finally {
            MegaChestConfig.setAccess(MegaChestConfig.Access.DEFAULTS);
        }
    }
}
