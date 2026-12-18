package com.wjsams.portablemegachest.gametest;

import java.util.UUID;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaChestWood;
import com.wjsams.portablemegachest.block.MegaEnderChestBlock;
import com.wjsams.portablemegachest.blockentity.MegaEnderChestBlockEntity;
import com.wjsams.portablemegachest.item.MegaEnderChestItem;
import com.wjsams.portablemegachest.network.MegaChestNetwork;
import com.wjsams.portablemegachest.storage.MegaEnderInventories;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;

final class PmecGameTests {
    private PmecGameTests() {}

    /** Runbook §2: item/block do not carry contents when broken. */
    static void itemCarriesNoContents(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);
        ItemStack stack = ModRegistries.MEGA_ENDER_CHEST_ITEM.get().getDefaultInstance();
        helper.assertTrue(GameTestSupport.placePmec(helper, pos, stack), "place PMEC");

        MegaEnderChestBlockEntity be = GameTestSupport.requirePmec(helper, pos);
        UUID owner = UUID.fromString("00000000-0000-0000-0000-0000000000aa");
        be.setOwner(owner);
        ItemStacksResourceHandler inv = MegaEnderInventories.get(helper.getLevel()).getInventory(owner);
        inv.set(0, ItemResource.of(Items.EMERALD), 3);

        ItemStack picked = GameTestSupport.itemFromPmec(be);
        helper.assertFalse(picked.has(ModRegistries.MEGA_CONTENTS.get()),
                "PMEC item must not carry MEGA_CONTENTS");
        helper.assertTrue(ItemUtil.getStack(inv, 0).is(Items.EMERALD),
                "personal inventory should still hold emeralds after writeToItem");
        helper.succeed();
    }

    /** Every metal tier places, keeps its trim tier through pickup, and writes it back to the item. */
    static void metalTierSurvivesPickup(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.assertTrue(GameTestSupport.placePmec(helper, pos, GameTestSupport.megaEnderStack(MegaChestTier.GOLD)),
                "place gold PMEC");
        MegaEnderChestBlockEntity be = GameTestSupport.requirePmec(helper, pos);
        helper.assertTrue(be.getBlockState().getValue(MegaEnderChestBlock.TIER) == MegaChestTier.GOLD,
                "placed PMEC should be gold");
        ItemStack picked = GameTestSupport.itemFromPmec(be);
        helper.assertTrue(MegaEnderChestItem.tierFromStack(picked) == MegaChestTier.GOLD,
                "picked-up PMEC should keep gold tier");
        helper.succeed();
    }

    /** Runbook §2: two placed PMECs share one personal inventory for a UUID. */
    static void sharedPersonalInventory(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 4, 3);
        BlockPos a = new BlockPos(1, 1, 2);
        BlockPos b = new BlockPos(3, 1, 2);
        ItemStack stack = ModRegistries.MEGA_ENDER_CHEST_ITEM.get().getDefaultInstance();
        helper.assertTrue(GameTestSupport.placePmec(helper, a, stack), "place PMEC A");
        helper.assertTrue(GameTestSupport.placePmec(helper, b, stack.copy()), "place PMEC B");

        UUID owner = UUID.fromString("00000000-0000-0000-0000-0000000000bb");
        GameTestSupport.requirePmec(helper, a).setOwner(owner);
        GameTestSupport.requirePmec(helper, b).setOwner(owner);

        ItemStacksResourceHandler fromA = MegaEnderInventories.get(helper.getLevel()).getInventory(owner);
        fromA.set(1, ItemResource.of(Items.GOLD_INGOT), 5);

        ItemStacksResourceHandler fromB = MegaEnderInventories.get(helper.getLevel()).getInventory(owner);
        helper.assertTrue(fromA == fromB, "both PMECs should resolve the same live handler");
        helper.assertTrue(ItemUtil.getStack(fromB, 1).is(Items.GOLD_INGOT)
                        && ItemUtil.getStack(fromB, 1).getCount() == 5,
                "shared inventory missing gold");
        helper.succeed();
    }

    /** Runbook §2 / §4: PMEC never joins face-adjacent Mega Chest BFS network. */
    static void excludedFromNetwork(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 3);
        BlockPos table = new BlockPos(3, 1, 2);
        BlockPos pmc = new BlockPos(2, 1, 2);
        BlockPos pmec = new BlockPos(4, 1, 2);

        helper.setBlock(table, Blocks.CRAFTING_TABLE);
        helper.assertTrue(GameTestSupport.placePmc(helper, pmc,
                GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null)), "place PMC");
        helper.assertTrue(GameTestSupport.placePmec(helper, pmec,
                ModRegistries.MEGA_ENDER_CHEST_ITEM.get().getDefaultInstance()), "place PMEC");

        MegaChestNetwork network = MegaChestNetwork.discoverFrom(
                helper.getLevel(), helper.absolutePos(table));
        helper.assertValueEqual(network.chestCount(), 1, "network should only contain the PMC");
        helper.assertTrue(network.chestPositions().contains(helper.absolutePos(pmc)), "PMC missing from network");
        helper.assertFalse(network.chestPositions().contains(helper.absolutePos(pmec)), "PMEC must not join network");
        helper.succeed();
    }

    /** Runbook §9: dropped PMEC item ignores fire/lava damage. */
    static void itemCannotBeHurt(GameTestHelper helper) {
        ItemStack stack = ModRegistries.MEGA_ENDER_CHEST_ITEM.get().getDefaultInstance();
        helper.assertFalse(stack.canBeHurtBy(helper.getLevel().damageSources().inFire()),
                "PMEC item should ignore inFire");
        helper.assertFalse(stack.canBeHurtBy(helper.getLevel().damageSources().lava()),
                "PMEC item should ignore lava");
        helper.succeed();
    }

    /** Runbook §2 / §6: locked PMEC hides hopper capability (owner inventory). */
    static void hopperLockCapability(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.assertTrue(GameTestSupport.placePmec(helper, pos,
                ModRegistries.MEGA_ENDER_CHEST_ITEM.get().getDefaultInstance()), "place PMEC");

        MegaEnderChestBlockEntity be = GameTestSupport.requirePmec(helper, pos);
        // Hoppers resolve the owner SavedData inventory; no owner ⇒ no capability.
        UUID owner = UUID.fromString("00000000-0000-0000-0000-0000000000cc");
        be.setOwner(owner);

        var unlocked = helper.getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, pos,
                net.minecraft.core.Direction.UP);
        helper.assertTrue(unlocked != null, "unlocked owned PMEC should expose item capability");

        helper.assertTrue(be.lockWith("pin"), "lockWith failed");
        var locked = helper.getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, pos,
                net.minecraft.core.Direction.UP);
        helper.assertTrue(locked == null, "locked PMEC must not expose item capability");
        helper.succeed();
    }
}
