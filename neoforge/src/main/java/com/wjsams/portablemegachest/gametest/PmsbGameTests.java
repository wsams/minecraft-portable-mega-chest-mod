package com.wjsams.portablemegachest.gametest;

import java.util.ArrayList;
import java.util.List;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.blockentity.MegaShulkerBoxBlockEntity;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.component.MegaShulkerMods;
import com.wjsams.portablemegachest.item.MegaShulkerBoxItem;
import com.wjsams.portablemegachest.network.MegaChestNetwork;
import com.wjsams.portablemegachest.recipe.MegaShulkerUpgradeRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

final class PmsbGameTests {
    private PmsbGameTests() {}

    /** Runbook §3: nesting upgrade allows PMC only; always rejects PMSB/PMEC. */
    static void nestingGates(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);

        ItemStack base = GameTestSupport.megaShulkerStack(MegaChestTier.GOLD, MegaShulkerMods.NONE, null);
        helper.assertTrue(GameTestSupport.placePmsb(helper, pos, base), "place base PMSB");
        MegaShulkerBoxBlockEntity be = GameTestSupport.requirePmsb(helper, pos);
        helper.assertFalse(GameTestSupport.isValidInsert(be.getInventory(),
                ModRegistries.MEGA_CHEST_ITEM.get().getDefaultInstance()),
                "nesting-off must reject PMC");

        helper.destroyBlock(pos);
        ItemStack nested = GameTestSupport.megaShulkerStack(
                MegaChestTier.GOLD, new MegaShulkerMods(false, true, true, true), null);
        helper.assertTrue(GameTestSupport.placePmsb(helper, pos, nested), "place nesting PMSB");
        be = GameTestSupport.requirePmsb(helper, pos);
        helper.assertTrue(GameTestSupport.isValidInsert(be.getInventory(),
                ModRegistries.MEGA_CHEST_ITEM.get().getDefaultInstance()),
                "nesting-on must accept PMC");
        helper.assertFalse(GameTestSupport.isValidInsert(be.getInventory(),
                ModRegistries.MEGA_SHULKER_BOX_ITEM.get().getDefaultInstance()),
                "must reject PMSB-in-PMSB");
        helper.assertFalse(GameTestSupport.isValidInsert(be.getInventory(),
                ModRegistries.MEGA_ENDER_CHEST_ITEM.get().getDefaultInstance()),
                "must reject PMEC-in-PMSB");

        // Disabled nesting blocks new PMC inserts.
        ItemStack disabled = GameTestSupport.itemFromPmsb(be);
        disabled.set(ModRegistries.MEGA_SHULKER_MODS.get(), new MegaShulkerMods(false, true, true, false));
        helper.destroyBlock(pos);
        helper.assertTrue(GameTestSupport.placePmsb(helper, pos, disabled), "place nesting-disabled PMSB");
        be = GameTestSupport.requirePmsb(helper, pos);
        helper.assertFalse(GameTestSupport.isValidInsert(be.getInventory(),
                ModRegistries.MEGA_CHEST_ITEM.get().getDefaultInstance()),
                "nesting disabled must reject new PMC");
        helper.succeed();
    }

    /** Runbook §3: vacuum picks up nearby item entities while in inventory. */
    static void vacuumAbsorbsNearby(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 5);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1.0, 3.5)));

        ItemStack vacuum = GameTestSupport.megaShulkerStack(
                MegaChestTier.IRON, new MegaShulkerMods(true, false, true, true), null);
        player.getInventory().setItem(9, vacuum);

        var dropped = helper.spawnItem(Items.DIAMOND, 3.5f, 1.2f, 3.5f);
        dropped.setPickUpDelay(0);

        helper.startSequence()
                .thenExecute(() -> {
                    ItemStack stack = player.getInventory().getItem(9);
                    stack.inventoryTick(helper.getLevel(), player, (EquipmentSlot) null);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    ItemStack stack = player.getInventory().getItem(9);
                    stack.inventoryTick(helper.getLevel(), player, (EquipmentSlot) null);
                    MegaContents contents = stack.getOrDefault(ModRegistries.MEGA_CONTENTS.get(), MegaContents.EMPTY);
                    helper.assertTrue(contents.items().stream()
                                    .anyMatch(s -> s.stack().is(Items.DIAMOND)),
                            "vacuum PMSB should contain diamond");
                })
                .thenSucceed();
    }

    /** Runbook §3: disabled vacuum does not absorb. */
    static void vacuumDisabledSkips(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 5);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1.0, 3.5)));

        ItemStack vacuum = GameTestSupport.megaShulkerStack(
                MegaChestTier.IRON, new MegaShulkerMods(true, false, false, true), null);
        player.getInventory().setItem(9, vacuum);
        var dropped = helper.spawnItem(Items.GOLD_INGOT, 3.5f, 1.2f, 3.5f);
        dropped.setPickUpDelay(0);

        helper.startSequence()
                .thenExecute(() -> {
                    ItemStack stack = player.getInventory().getItem(9);
                    stack.inventoryTick(helper.getLevel(), player, (EquipmentSlot) null);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    ItemStack stack = player.getInventory().getItem(9);
                    stack.inventoryTick(helper.getLevel(), player, (EquipmentSlot) null);
                    MegaContents contents = stack.getOrDefault(ModRegistries.MEGA_CONTENTS.get(), MegaContents.EMPTY);
                    helper.assertTrue(contents.items().stream().noneMatch(s -> s.stack().is(Items.GOLD_INGOT)),
                            "disabled vacuum must not absorb gold");
                    helper.assertTrue(dropped.isAlive() && dropped.getItem().is(Items.GOLD_INGOT),
                            "gold item entity should still exist");
                })
                .thenSucceed();
    }

    /** Runbook §3 / §10: re-crafting an upgrade is a no-op that preserves disable state. */
    static void upgradeRecraftNoop(GameTestHelper helper) {
        ItemStack source = GameTestSupport.megaShulkerStack(
                MegaChestTier.GOLD,
                new MegaShulkerMods(true, false, false, true),
                GameTestSupport.diamondsInSlot0(27, 4));
        source.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("kept"));

        List<ItemStack> items = new ArrayList<>();
        items.add(source);
        for (int i = 0; i < 4; i++) {
            items.add(new ItemStack(Items.POPPED_CHORUS_FRUIT));
        }
        // Pad to 3x3 crafting grid
        while (items.size() < 9) {
            items.add(ItemStack.EMPTY);
        }
        CraftingInput input = CraftingInput.of(3, 3, items);
        MegaShulkerUpgradeRecipe recipe = new MegaShulkerUpgradeRecipe(MegaShulkerUpgradeRecipe.Kind.VACUUM);
        helper.assertTrue(recipe.matches(input, helper.getLevel()), "upgrade recipe should match");
        ItemStack result = recipe.assemble(input);
        MegaShulkerMods mods = MegaShulkerBoxItem.modsFrom(result);
        helper.assertTrue(mods.vacuum(), "vacuum should stay installed");
        helper.assertFalse(mods.vacuumEnabled(), "disabled vacuum must survive re-craft");
        MegaContents contents = result.getOrDefault(ModRegistries.MEGA_CONTENTS.get(), MegaContents.EMPTY);
        helper.assertTrue(contents.items().stream().anyMatch(s -> s.stack().is(Items.DIAMOND)),
                "contents must survive upgrade re-craft");
        helper.succeed();
    }

    /** Runbook §3 / §4: unlocked placed PMSB joins crafting-table network. */
    static void joinsCraftNetwork(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 3);
        BlockPos table = new BlockPos(3, 1, 2);
        BlockPos shulker = new BlockPos(2, 1, 2);
        helper.setBlock(table, Blocks.CRAFTING_TABLE);
        helper.assertTrue(GameTestSupport.placePmsb(helper, shulker,
                GameTestSupport.megaShulkerStack(MegaChestTier.GOLD, MegaShulkerMods.NONE, null)), "place PMSB");

        MegaChestNetwork network = MegaChestNetwork.discoverFrom(
                helper.getLevel(), helper.absolutePos(table));
        helper.assertValueEqual(network.chestCount(), 1, "unlocked PMSB should join network");
        helper.assertTrue(network.chestPositions().contains(helper.absolutePos(shulker)),
                "PMSB missing from network membership");
        helper.succeed();
    }

    /** Runbook §3: place/pickup preserves mods, contents, and tier. */
    static void placePickupPreserves(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);
        MegaShulkerMods mods = new MegaShulkerMods(true, true, false, true);
        MegaContents contents = GameTestSupport.diamondsInSlot0(27, 6);
        ItemStack placed = GameTestSupport.megaShulkerStack(MegaChestTier.EMERALD, mods, contents);
        helper.assertTrue(GameTestSupport.placePmsb(helper, pos, placed), "place PMSB");

        ItemStack picked = GameTestSupport.itemFromPmsb(GameTestSupport.requirePmsb(helper, pos));
        MegaShulkerMods pickedMods = MegaShulkerBoxItem.modsFrom(picked);
        helper.assertTrue(pickedMods.vacuum() && pickedMods.nesting(), "upgrades must survive pickup");
        helper.assertFalse(pickedMods.vacuumEnabled(), "disabled vacuum must survive pickup");
        helper.assertTrue(pickedMods.nestingEnabled(), "nesting enabled must survive pickup");
        MegaContents roundTrip = picked.getOrDefault(ModRegistries.MEGA_CONTENTS.get(), MegaContents.EMPTY);
        helper.assertTrue(roundTrip.items().stream().anyMatch(s -> s.stack().is(Items.DIAMOND)),
                "contents must survive pickup");
        helper.assertValueEqual(MegaShulkerBoxItem.tierFromStack(picked), MegaChestTier.EMERALD, "tier");
        helper.succeed();
    }

    /** Runbook §3 / §6: locked PMSB hides hopper capability. */
    static void hopperLockCapability(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.assertTrue(GameTestSupport.placePmsb(helper, pos,
                GameTestSupport.megaShulkerStack(MegaChestTier.GOLD, MegaShulkerMods.NONE, null)), "place PMSB");

        var unlocked = helper.getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, pos,
                net.minecraft.core.Direction.UP);
        helper.assertTrue(unlocked != null, "unlocked PMSB should expose item capability");

        MegaShulkerBoxBlockEntity be = GameTestSupport.requirePmsb(helper, pos);
        helper.assertTrue(be.lockWith("pin"), "lockWith failed");
        var locked = helper.getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, pos,
                net.minecraft.core.Direction.UP);
        helper.assertTrue(locked == null, "locked PMSB must not expose item capability");
        helper.succeed();
    }

    /** Runbook §9: dropped PMSB item ignores fire/lava damage. */
    static void itemCannotBeHurt(GameTestHelper helper) {
        ItemStack stack = ModRegistries.MEGA_SHULKER_BOX_ITEM.get().getDefaultInstance();
        helper.assertFalse(stack.canBeHurtBy(helper.getLevel().damageSources().inFire()),
                "PMSB item should ignore inFire");
        helper.assertFalse(stack.canBeHurtBy(helper.getLevel().damageSources().lava()),
                "PMSB item should ignore lava");
        helper.succeed();
    }

    /** Runbook §3 / §10: nesting upgrade craft installs nesting and preserves vacuum. */
    static void nestingUpgradeInstall(GameTestHelper helper) {
        ItemStack source = GameTestSupport.megaShulkerStack(
                MegaChestTier.GOLD,
                new MegaShulkerMods(true, false, true, true),
                GameTestSupport.diamondsInSlot0(27, 2));
        List<ItemStack> items = new ArrayList<>();
        items.add(source);
        for (int i = 0; i < 4; i++) {
            items.add(new ItemStack(Items.ENDER_PEARL));
        }
        while (items.size() < 9) {
            items.add(ItemStack.EMPTY);
        }
        CraftingInput input = CraftingInput.of(3, 3, items);
        MegaShulkerUpgradeRecipe recipe = new MegaShulkerUpgradeRecipe(MegaShulkerUpgradeRecipe.Kind.NESTING);
        helper.assertTrue(recipe.matches(input, helper.getLevel()), "nesting upgrade should match");
        ItemStack result = recipe.assemble(input);
        MegaShulkerMods mods = MegaShulkerBoxItem.modsFrom(result);
        helper.assertTrue(mods.vacuum() && mods.nesting(), "both upgrades should be installed");
        helper.assertTrue(result.getOrDefault(ModRegistries.MEGA_CONTENTS.get(), MegaContents.EMPTY)
                        .items().stream().anyMatch(s -> s.stack().is(Items.DIAMOND)),
                "contents must survive nesting craft");
        helper.succeed();
    }

    /** Spec mega-shulker-box.md: vacuum does not run from offhand-only boxes. */
    static void vacuumSkipsOffhandOnly(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 5);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1.0, 3.5)));

        ItemStack vacuum = GameTestSupport.megaShulkerStack(
                MegaChestTier.IRON, new MegaShulkerMods(true, false, true, true), null);
        player.setItemSlot(EquipmentSlot.OFFHAND, vacuum);

        var dropped = helper.spawnItem(Items.IRON_INGOT, 3.5f, 1.2f, 3.5f);
        dropped.setPickUpDelay(0);

        helper.startSequence()
                .thenExecute(() -> {
                    ItemStack stack = player.getOffhandItem();
                    stack.inventoryTick(helper.getLevel(), player, EquipmentSlot.OFFHAND);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    ItemStack stack = player.getOffhandItem();
                    stack.inventoryTick(helper.getLevel(), player, EquipmentSlot.OFFHAND);
                    MegaContents contents = stack.getOrDefault(ModRegistries.MEGA_CONTENTS.get(), MegaContents.EMPTY);
                    helper.assertTrue(contents.items().stream().noneMatch(s -> s.stack().is(Items.IRON_INGOT)),
                            "offhand-only vacuum must not absorb");
                    helper.assertTrue(dropped.isAlive(), "item entity should remain");
                })
                .thenSucceed();
    }

    /** Spec mega-shulker-box.md: multiple vacuums fill in book order (main before hotbar). */
    static void vacuumBookOrderPrefersMain(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 5);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1.0, 3.5)));

        ItemStack hotbar = GameTestSupport.megaShulkerStack(
                MegaChestTier.IRON, new MegaShulkerMods(true, false, true, true), null);
        ItemStack main = GameTestSupport.megaShulkerStack(
                MegaChestTier.IRON, new MegaShulkerMods(true, false, true, true), null);
        player.getInventory().setItem(0, hotbar);
        player.getInventory().setItem(9, main);

        var dropped = helper.spawnItem(Items.EMERALD, 3.5f, 1.2f, 3.5f);
        dropped.setPickUpDelay(0);

        helper.startSequence()
                .thenExecute(() -> {
                    // Tick the leading driver (slot 9 comes first in book order).
                    player.getInventory().getItem(9)
                            .inventoryTick(helper.getLevel(), player, (EquipmentSlot) null);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    player.getInventory().getItem(9)
                            .inventoryTick(helper.getLevel(), player, (EquipmentSlot) null);
                    MegaContents mainContents = player.getInventory().getItem(9)
                            .getOrDefault(ModRegistries.MEGA_CONTENTS.get(), MegaContents.EMPTY);
                    MegaContents hotbarContents = player.getInventory().getItem(0)
                            .getOrDefault(ModRegistries.MEGA_CONTENTS.get(), MegaContents.EMPTY);
                    helper.assertTrue(mainContents.items().stream().anyMatch(s -> s.stack().is(Items.EMERALD)),
                            "book-order main slot 9 should fill first");
                    helper.assertTrue(hotbarContents.items().stream().noneMatch(s -> s.stack().is(Items.EMERALD)),
                            "hotbar vacuum should remain empty when main has room");
                })
                .thenSucceed();
    }
}
