package com.wjsams.portablemegachest.gametest;

import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaChestWood;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.component.MegaShulkerMods;
import com.wjsams.portablemegachest.config.MegaChestConfig;
import com.wjsams.portablemegachest.network.MegaChestNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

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

    /** Spec storage-network.md: a real hopper pointed at the table fills the network. */
    static void hopperIntoTableFillsNetwork(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 3);
        BlockPos left = new BlockPos(2, 1, 2);
        BlockPos table = new BlockPos(3, 1, 2);
        BlockPos right = new BlockPos(4, 1, 2);
        BlockPos hopper = new BlockPos(3, 2, 2);
        helper.setBlock(table, Blocks.CRAFTING_TABLE);
        ItemStack chest = GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null);
        helper.assertTrue(GameTestSupport.placePmc(helper, left, chest), "place left");
        helper.assertTrue(GameTestSupport.placePmc(helper, right, chest.copy()), "place right");
        helper.setBlock(hopper, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        HopperBlockEntity hopperBe = helper.getBlockEntity(hopper, HopperBlockEntity.class);
        hopperBe.setItem(0, new ItemStack(Items.IRON_INGOT, 3));

        helper.succeedWhen(() -> {
            helper.assertTrue(hopperBe.isEmpty(), "hopper should drain into the table");
            int stored = countIn(GameTestSupport.requirePmc(helper, left).getInventory(), Items.IRON_INGOT)
                    + countIn(GameTestSupport.requirePmc(helper, right).getInventory(), Items.IRON_INGOT);
            helper.assertValueEqual(stored, 3, "iron in network");
        });
    }

    /** Spec storage-network.md: table input merges stacks network-wide, then overflows into empty slots. */
    static void tableInputStacksThenOverflows(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 3);
        BlockPos a = new BlockPos(2, 1, 2);
        BlockPos table = new BlockPos(3, 1, 2);
        BlockPos b = new BlockPos(4, 1, 2);
        helper.setBlock(table, Blocks.CRAFTING_TABLE);
        ItemStack chest = GameTestSupport.megaChestStack(MegaChestTier.COPPER, MegaChestWood.OAK, null, null);
        helper.assertTrue(GameTestSupport.placePmc(helper, a, chest), "place A");
        helper.assertTrue(GameTestSupport.placePmc(helper, b, chest.copy()), "place B");
        ItemStacksResourceHandler invA = GameTestSupport.requirePmc(helper, a).getInventory();
        ItemStacksResourceHandler invB = GameTestSupport.requirePmc(helper, b).getInventory();
        // B (later in fill order) is full except for one partial dirt stack; A is empty.
        invB.set(0, ItemResource.of(Items.DIRT), 10);
        for (int i = 1; i < invB.size(); i++) {
            invB.set(i, ItemResource.of(Items.STONE), 64);
        }

        ResourceHandler<ItemResource> cap = helper.getCapability(Capabilities.Item.BLOCK, table, Direction.UP);
        helper.assertTrue(cap != null, "networked table should expose item capability");
        int inserted;
        try (Transaction tx = Transaction.openRoot()) {
            inserted = cap.insert(ItemResource.of(Items.DIRT), 60, tx);
            tx.commit();
        }
        helper.assertValueEqual(inserted, 60, "dirt inserted");
        helper.assertValueEqual(countIn(invB, Items.DIRT), 64, "B's partial stack fills first");
        helper.assertValueEqual(countIn(invA, Items.DIRT), 6, "remainder overflows into A");
        helper.succeed();
    }

    /** Spec storage-network.md: table input is insert-only, never from below, and respects walls and nesting. */
    static void tableInputRules(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 7, 3);
        BlockPos lonely = new BlockPos(6, 1, 2);
        helper.setBlock(lonely, Blocks.CRAFTING_TABLE);
        helper.assertTrue(helper.getCapability(Capabilities.Item.BLOCK, lonely, Direction.UP) == null,
                "table without a network must not expose a capability");

        BlockPos lockedPos = new BlockPos(2, 1, 2);
        BlockPos table = new BlockPos(3, 1, 2);
        BlockPos open = new BlockPos(4, 1, 2);
        helper.setBlock(table, Blocks.CRAFTING_TABLE);
        helper.assertTrue(GameTestSupport.placePmc(helper, lockedPos, GameTestSupport.megaChestStack(
                MegaChestTier.GOLD, MegaChestWood.OAK, null, new MegaLock("wall", true))), "place locked");
        helper.assertTrue(helper.getCapability(Capabilities.Item.BLOCK, table, Direction.UP) == null,
                "table next to only a locked chest must not expose a capability");

        helper.assertTrue(GameTestSupport.placePmc(helper, open,
                GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null)), "place open");
        ItemStacksResourceHandler openInv = GameTestSupport.requirePmc(helper, open).getInventory();
        openInv.set(0, ItemResource.of(Items.DIAMOND), 5);
        helper.assertTrue(helper.getCapability(Capabilities.Item.BLOCK, table, Direction.DOWN) == null,
                "bottom face must not expose a capability");

        ResourceHandler<ItemResource> cap = helper.getCapability(Capabilities.Item.BLOCK, table, Direction.NORTH);
        helper.assertTrue(cap != null, "side face should expose the network");
        helper.assertValueEqual(cap.size(), openInv.size(), "locked chest must not contribute slots");
        try (Transaction tx = Transaction.openRoot()) {
            helper.assertValueEqual(cap.extract(ItemResource.of(Items.DIAMOND), 5, tx), 0, "extract by resource");
            helper.assertValueEqual(cap.extract(0, ItemResource.of(Items.DIAMOND), 5, tx), 0, "extract by index");
            helper.assertValueEqual(cap.insert(ItemResource.of(
                    GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null)), 1, tx), 0,
                    "Mega Chests must not nest through the table");
            tx.commit();
        }
        helper.assertValueEqual(countIn(openInv, Items.DIAMOND), 5, "diamonds stay in the network");
        helper.assertValueEqual(countIn(
                GameTestSupport.requirePmc(helper, lockedPos).getInventory(), Items.DIAMOND), 0, "locked untouched");
        helper.succeed();
    }

    private static int countIn(ItemStacksResourceHandler handler, Item item) {
        int total = 0;
        for (int i = 0; i < handler.size(); i++) {
            if (handler.getResource(i).is(item)) {
                total += handler.getAmountAsInt(i);
            }
        }
        return total;
    }
}
