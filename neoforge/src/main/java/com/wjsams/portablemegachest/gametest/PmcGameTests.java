package com.wjsams.portablemegachest.gametest;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaChestWood;
import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.config.ModConfig;
import com.wjsams.portablemegachest.menu.MegaChestMenu;
import com.wjsams.portablemegachest.util.MegaPickup;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

final class PmcGameTests {
    private PmcGameTests() {}

    /** Runbook §1: place/break preserves contents, wood, tier, lock. */
    static void placePickupPreserves(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);
        MegaContents contents = GameTestSupport.diamondsInSlot0(27, 8);
        MegaLock lock = new MegaLock("secret", true);
        ItemStack placed = GameTestSupport.megaChestStack(MegaChestTier.IRON, MegaChestWood.SPRUCE, contents, lock);

        helper.assertTrue(GameTestSupport.placePmc(helper, pos, placed), "failed to place PMC");
        MegaChestBlockEntity be = GameTestSupport.requirePmc(helper, pos);
        helper.assertTrue(be.isLocked(), "placed PMC should be locked");
        helper.assertTrue(GameTestSupport.inventoryContains(be.getInventory(), new ItemStack(Items.DIAMOND, 8)),
                "placed PMC missing diamonds");

        ItemStack picked = GameTestSupport.itemFromPmc(be);
        helper.assertTrue(picked.has(ModRegistries.MEGA_CONTENTS.get()), "pickup missing contents component");
        MegaContents roundTrip = picked.get(ModRegistries.MEGA_CONTENTS.get());
        helper.assertValueEqual(roundTrip.size(), contents.size(), "contents size");
        helper.assertTrue(!roundTrip.items().isEmpty(), "contents items empty after pickup");
        MegaLock pickedLock = picked.getOrDefault(ModRegistries.MEGA_LOCK.get(), MegaLock.EMPTY);
        helper.assertTrue(pickedLock.locked() && "secret".equals(pickedLock.passcode()), "lock not preserved");
        helper.assertValueEqual(
                com.wjsams.portablemegachest.item.MegaChestItem.tierFromStack(picked),
                MegaChestTier.IRON,
                "tier");
        helper.assertValueEqual(
                com.wjsams.portablemegachest.item.MegaChestItem.woodFromStack(picked),
                MegaChestWood.SPRUCE,
                "wood");
        helper.succeed();
    }

    /** Runbook §1 / §6: hopper capability present when unlocked, null when locked. */
    static void hopperLockCapability(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);
        ItemStack unlocked = GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null);
        helper.assertTrue(GameTestSupport.placePmc(helper, pos, unlocked), "place unlocked PMC");

        ResourceHandler<ItemResource> cap = helper.getCapability(Capabilities.Item.BLOCK, pos, Direction.UP);
        helper.assertTrue(cap != null, "unlocked PMC should expose item capability");

        MegaChestBlockEntity be = GameTestSupport.requirePmc(helper, pos);
        helper.assertTrue(be.lockWith("pin"), "lockWith failed");
        ResourceHandler<ItemResource> lockedCap = helper.getCapability(Capabilities.Item.BLOCK, pos, Direction.UP);
        helper.assertTrue(lockedCap == null, "locked PMC must not expose item capability");
        helper.succeed();
    }

    /** Runbook §1: cannot nest mega storage inside a PMC. */
    static void rejectsNestedMega(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.assertTrue(GameTestSupport.placePmc(helper, pos,
                GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null)), "place PMC");
        MegaChestBlockEntity be = GameTestSupport.requirePmc(helper, pos);

        helper.assertFalse(GameTestSupport.isValidInsert(be.getInventory(),
                ModRegistries.MEGA_CHEST_ITEM.get().getDefaultInstance()), "PMC must reject nested PMC");
        helper.assertFalse(GameTestSupport.isValidInsert(be.getInventory(),
                ModRegistries.MEGA_ENDER_CHEST_ITEM.get().getDefaultInstance()), "PMC must reject PMEC");
        helper.assertFalse(GameTestSupport.isValidInsert(be.getInventory(),
                ModRegistries.MEGA_SHULKER_BOX_ITEM.get().getDefaultInstance()), "PMC must reject PMSB");
        helper.assertTrue(GameTestSupport.isValidInsert(be.getInventory(), new ItemStack(Items.COBBLESTONE)),
                "PMC should accept cobble");
        helper.succeed();
    }

    /** Visuals: the lid tracker counts GUI viewers and stays open until the last one closes. */
    @SuppressWarnings("removal")
    static void lidTracksViewers(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.assertTrue(GameTestSupport.placePmc(helper, pos,
                GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null)), "place PMC");
        MegaChestBlockEntity be = GameTestSupport.requirePmc(helper, pos);
        helper.assertValueEqual(be.lidTracker().openerCount(), 0, "viewers before open");

        ServerPlayer first = helper.makeMockServerPlayerInLevel();
        ServerPlayer second = helper.makeMockServerPlayerInLevel();
        MegaChestMenu firstMenu = new MegaChestMenu(1, first.getInventory(), be);
        MegaChestMenu secondMenu = new MegaChestMenu(2, second.getInventory(), be);
        helper.assertValueEqual(be.lidTracker().openerCount(), 2, "viewers after two opens");
        helper.assertTrue(firstMenu.isHostedBy(be), "menu should report its block entity host");

        firstMenu.removed(first);
        helper.assertValueEqual(be.lidTracker().openerCount(), 1, "viewers after first close");
        secondMenu.removed(second);
        helper.assertValueEqual(be.lidTracker().openerCount(), 0, "viewers after last close");
        helper.succeed();
    }

    /** Runbook §1: sneak-pickup helper fills the selected hotbar slot. */
    static void sneakPickupSelectedSlot(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setSelectedSlot(5);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "main hand should start empty");

        ItemStack chest = ModRegistries.MEGA_CHEST_ITEM.get().getDefaultInstance();
        MegaPickup.giveToSelectedSlot(player, chest);

        helper.assertTrue(player.getInventory().getItem(5).is(ModRegistries.MEGA_CHEST_ITEM.get()),
                "chest should land in selected hotbar slot 5");
        helper.assertFalse(player.getInventory().getItem(0).is(ModRegistries.MEGA_CHEST_ITEM.get()),
                "chest should not fill leftmost hotbar slot");
        helper.succeed();
    }

    /** Runbook §9: dropped mega chest item ignores damage sources. */
    static void itemCannotBeHurt(GameTestHelper helper) {
        ItemStack stack = ModRegistries.MEGA_CHEST_ITEM.get().getDefaultInstance();
        helper.assertFalse(
                stack.canBeHurtBy(helper.getLevel().damageSources().inFire()),
                "PMC item should ignore inFire damage");
        helper.assertFalse(
                stack.canBeHurtBy(helper.getLevel().damageSources().lava()),
                "PMC item should ignore lava damage");
        helper.succeed();
    }

    /** Spec durability.md: block blast resistance is bedrock-class. */
    static void blastResistance(GameTestHelper helper) {
        helper.assertValueEqual(
                com.wjsams.portablemegachest.block.MegaChestBlock.BLAST_RESISTANCE,
                3_600_000.0F,
                "blast resistance");
        helper.succeed();
    }

    /** Spec mega-chest.md: capacity for a freshly placed tier matches config. */
    static void placedCapacityMatchesTier(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.assertTrue(GameTestSupport.placePmc(helper, pos,
                GameTestSupport.megaChestStack(MegaChestTier.NETHERITE, MegaChestWood.OAK, null, null)),
                "place netherite PMC");
        MegaChestBlockEntity be = GameTestSupport.requirePmc(helper, pos);
        helper.assertValueEqual(be.getInventory().size(), MegaChestTier.NETHERITE.defaultSlots(),
                "netherite slot count");
        helper.succeed();
    }

    /** A /setblock with a short Inventory list and no SlotCount still gets the full tier capacity. */
    static void setblockShortInventoryKeepsCapacity(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);
        BlockPos abs = helper.absolutePos(pos);
        var server = helper.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
                "setblock " + abs.getX() + " " + abs.getY() + " " + abs.getZ()
                        + " portablemegachest:mega_chest[tier=copper]{Inventory:{stacks:[{id:\"minecraft:dirt\",count:5}]}}");
        MegaChestBlockEntity be = GameTestSupport.requirePmc(helper, pos);
        int expected = ModConfig.slotsFor(MegaChestTier.COPPER);
        helper.assertValueEqual(be.getSlotCount(), expected, "slot count");
        helper.assertValueEqual(be.getInventory().size(), expected, "inventory size");
        helper.assertTrue(GameTestSupport.inventoryContains(be.getInventory(), new ItemStack(Items.DIRT, 5)),
                "saved stack should survive the resize");
        helper.succeed();
    }
}
