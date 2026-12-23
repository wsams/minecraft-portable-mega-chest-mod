package com.wjsams.portablemegachest.gametest;

import java.util.List;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaChestWood;
import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.config.ModConfig;
import com.wjsams.portablemegachest.furnace.MegaFurnaceStates;
import com.wjsams.portablemegachest.item.MegaChestItem;
import com.wjsams.portablemegachest.item.PortableMegaWrenchItem;
import com.wjsams.portablemegachest.menu.MegaChestMenu;
import com.wjsams.portablemegachest.recipe.MegaTierUpgradeRecipe;
import com.wjsams.portablemegachest.util.MegaPickup;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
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

    /** Spec recipes-dyeing.md: tier upgrade keeps wood/contents, grows capacity, rejects downgrade/same tier. */
    static void tierUpgradeRecipe(GameTestHelper helper) {
        ItemStack copperChest = GameTestSupport.megaChestStack(
                MegaChestTier.COPPER, MegaChestWood.SPRUCE,
                new MegaContents(ModConfig.slotsFor(MegaChestTier.COPPER),
                        List.of(new MegaContents.SlotStack(0, new ItemStack(Items.EMERALD, 12)))),
                null);
        CraftingInput toDiamond = CraftingInput.of(3, 3, List.of(
                ItemStack.EMPTY, new ItemStack(Items.DIAMOND), ItemStack.EMPTY,
                new ItemStack(Items.DIAMOND), copperChest, new ItemStack(Items.DIAMOND),
                ItemStack.EMPTY, new ItemStack(Items.DIAMOND), ItemStack.EMPTY));
        MegaTierUpgradeRecipe recipe = MegaTierUpgradeRecipe.INSTANCE;
        helper.assertTrue(recipe.matches(toDiamond, helper.getLevel()), "copper -> diamond should match");
        ItemStack upgraded = recipe.assemble(toDiamond);
        helper.assertValueEqual(MegaChestItem.tierFromStack(upgraded), MegaChestTier.DIAMOND, "upgraded tier");
        helper.assertValueEqual(MegaChestItem.woodFromStack(upgraded), MegaChestWood.SPRUCE, "preserved wood");
        MegaContents contents = upgraded.get(ModRegistries.MEGA_CONTENTS.get());
        helper.assertTrue(contents != null, "contents preserved");
        helper.assertValueEqual(contents.size(), ModConfig.slotsFor(MegaChestTier.DIAMOND), "grown capacity");
        helper.assertValueEqual(contents.items().size(), 1, "item count");
        helper.assertTrue(ItemStack.isSameItemSameComponents(contents.items().getFirst().stack(), new ItemStack(Items.EMERALD, 12)),
                "stored item preserved");

        // Same-tier and downgrade must not match.
        CraftingInput sameTier = CraftingInput.of(3, 3, List.of(
                ItemStack.EMPTY, new ItemStack(Items.DIAMOND), ItemStack.EMPTY,
                new ItemStack(Items.DIAMOND), upgraded, new ItemStack(Items.DIAMOND),
                ItemStack.EMPTY, new ItemStack(Items.DIAMOND), ItemStack.EMPTY));
        helper.assertFalse(recipe.matches(sameTier, helper.getLevel()), "same tier must not match");
        CraftingInput downgrade = CraftingInput.of(3, 3, List.of(
                ItemStack.EMPTY, new ItemStack(Items.IRON_INGOT), ItemStack.EMPTY,
                new ItemStack(Items.IRON_INGOT), upgraded, new ItemStack(Items.IRON_INGOT),
                ItemStack.EMPTY, new ItemStack(Items.IRON_INGOT), ItemStack.EMPTY));
        helper.assertFalse(recipe.matches(downgrade, helper.getLevel()), "downgrade must not match");

        // Wrench and furnace upgrade too.
        ItemStack ironWrench = ModRegistries.MEGA_WRENCH_ITEM.get().getDefaultInstance();
        ironWrench.set(ModRegistries.MEGA_WRENCH_TIER.get(), MegaChestTier.IRON);
        CraftingInput wrenchToNetherite = CraftingInput.of(3, 3, List.of(
                ItemStack.EMPTY, new ItemStack(Items.NETHERITE_INGOT), ItemStack.EMPTY,
                new ItemStack(Items.NETHERITE_INGOT), ironWrench, new ItemStack(Items.NETHERITE_INGOT),
                ItemStack.EMPTY, new ItemStack(Items.NETHERITE_INGOT), ItemStack.EMPTY));
        helper.assertTrue(recipe.matches(wrenchToNetherite, helper.getLevel()), "wrench iron -> netherite");
        helper.assertValueEqual(PortableMegaWrenchItem.tierFromStack(recipe.assemble(wrenchToNetherite)),
                MegaChestTier.NETHERITE, "upgraded wrench tier");

        ItemStack copperFurnace = ModRegistries.MEGA_FURNACE_ITEM.get().getDefaultInstance();
        copperFurnace.set(DataComponents.BLOCK_STATE, MegaFurnaceStates.stateFor(MegaChestTier.COPPER));
        CraftingInput furnaceToGold = CraftingInput.of(3, 3, List.of(
                ItemStack.EMPTY, new ItemStack(Items.GOLD_INGOT), ItemStack.EMPTY,
                new ItemStack(Items.GOLD_INGOT), copperFurnace, new ItemStack(Items.GOLD_INGOT),
                ItemStack.EMPTY, new ItemStack(Items.GOLD_INGOT), ItemStack.EMPTY));
        helper.assertTrue(recipe.matches(furnaceToGold, helper.getLevel()), "furnace copper -> gold");
        helper.assertValueEqual(MegaFurnaceStates.tierFromStack(recipe.assemble(furnaceToGold)),
                MegaChestTier.GOLD, "upgraded furnace tier");
        helper.succeed();
    }
}
