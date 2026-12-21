package com.wjsams.portablemegachest.gametest;

import java.util.List;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaChestWood;
import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaFurnaceBlockEntity;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.component.PackedStorageNetwork;
import com.wjsams.portablemegachest.component.SmeltingFilter;
import com.wjsams.portablemegachest.config.MegaChestConfig;
import com.wjsams.portablemegachest.furnace.MegaFurnaceLayout;
import com.wjsams.portablemegachest.furnace.MegaFurnaceStates;
import com.wjsams.portablemegachest.item.PortableMegaWrenchItem;
import com.wjsams.portablemegachest.item.PortableMegaWrenchItem.Outcome;
import com.wjsams.portablemegachest.network.MegaChestNetwork;
import com.wjsams.portablemegachest.util.MegaChestPlacement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.neoforge.capabilities.Capabilities;

/** Portable Mega Furnace: lanes per tier, parallel smelting, network exchange, connector rules, wrench and pickup. */
final class FurnaceGameTests {
    private FurnaceGameTests() {}

    /** Each tier opens the Fibonacci lane count (1, 2, 3, 5, 8, 13) and accepts input only in those lanes. */
    static void lanesMatchTier(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 7, 3);
        int[] expected = {1, 2, 3, 5, 8, 13};
        MegaChestTier[] tiers = MegaChestTier.values();
        for (int i = 0; i < tiers.length; i++) {
            BlockPos pos = new BlockPos(1 + i, 1, 2);
            helper.assertTrue(placeFurnace(helper, pos, furnaceStack(tiers[i])), "place " + tiers[i]);
            MegaFurnaceBlockEntity be = requireFurnace(helper, pos);
            helper.assertValueEqual(be.lanes(), expected[i], tiers[i] + " lanes");
            ItemStack ore = new ItemStack(Items.RAW_IRON);
            helper.assertTrue(be.canPlaceItem(MegaFurnaceLayout.SLOT_INPUT_START + expected[i] - 1, ore),
                    tiers[i] + " last lane should accept input");
            if (expected[i] < MegaFurnaceLayout.MAX_LANES) {
                helper.assertFalse(be.canPlaceItem(MegaFurnaceLayout.SLOT_INPUT_START + expected[i], ore),
                        tiers[i] + " lane past the tier must stay closed");
            }
        }
        helper.succeed();
    }

    /** Two lanes cook side by side on one coal. */
    static void parallelLanesSmelt(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.assertTrue(placeFurnace(helper, pos, furnaceStack(MegaChestTier.IRON)), "place furnace");
        MegaFurnaceBlockEntity be = requireFurnace(helper, pos);
        be.setItem(MegaFurnaceLayout.SLOT_INPUT_START, new ItemStack(Items.RAW_IRON));
        be.setItem(MegaFurnaceLayout.SLOT_INPUT_START + 1, new ItemStack(Items.RAW_IRON));
        be.setItem(MegaFurnaceLayout.SLOT_FUEL, new ItemStack(Items.COAL));

        helper.succeedWhen(() -> {
            helper.assertValueEqual(outputCount(be, Items.IRON_INGOT), 2, "both lanes should finish");
            helper.assertTrue(be.getItem(MegaFurnaceLayout.SLOT_FUEL).isEmpty(), "one coal should be burning");
        });
    }

    /** On a network the furnace pulls tagged fuel and filtered input, and pushes its output back into storage. */
    static void networkPullsAndPushes(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 4, 3);
        BlockPos chestPos = new BlockPos(2, 1, 2);
        BlockPos furnacePos = new BlockPos(3, 1, 2);
        MegaContents contents = new MegaContents(27, List.of(
                new MegaContents.SlotStack(0, new ItemStack(Items.COAL, 4)),
                new MegaContents.SlotStack(1, new ItemStack(Items.RAW_IRON, 2))));
        helper.assertTrue(GameTestSupport.placePmc(helper, chestPos,
                GameTestSupport.megaChestStack(MegaChestTier.IRON, MegaChestWood.OAK, contents, null)), "place chest");
        helper.assertTrue(placeFurnace(helper, furnacePos, furnaceStack(MegaChestTier.COPPER)), "place furnace");
        MegaFurnaceBlockEntity furnace = requireFurnace(helper, furnacePos);
        furnace.setItem(MegaFurnaceLayout.SLOT_FILTER, filter(Items.RAW_IRON));
        MegaChestBlockEntity chest = GameTestSupport.requirePmc(helper, chestPos);

        helper.succeedWhen(() -> {
            helper.assertTrue(GameTestSupport.inventoryContains(chest.getInventory(), new ItemStack(Items.IRON_INGOT, 2)),
                    "both ingots should land in the chest");
            helper.assertFalse(GameTestSupport.inventoryContains(chest.getInventory(), new ItemStack(Items.RAW_IRON)),
                    "raw iron should be pulled out of the chest");
            helper.assertTrue(furnace.getItem(MegaFurnaceLayout.SLOT_FUEL).is(Items.COAL), "coal should be pulled");
        });
    }

    /** Only items in the fuel tag are pulled as fuel: planks in the network are never burned. */
    static void fuelPulledByTagOnly(GameTestHelper helper) {
        MegaFurnaceBlockEntity furnace = furnaceNextToChest(helper, new MegaContents(27, List.of(
                new MegaContents.SlotStack(0, new ItemStack(Items.OAK_PLANKS, 16)),
                new MegaContents.SlotStack(1, new ItemStack(Items.RAW_IRON, 4)))));
        furnace.setItem(MegaFurnaceLayout.SLOT_FILTER, filter(Items.RAW_IRON));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(furnace.getItem(MegaFurnaceLayout.SLOT_FUEL).isEmpty(), "planks must not be pulled as fuel");
            helper.assertTrue(furnace.getItem(MegaFurnaceLayout.SLOT_INPUT_START).is(Items.RAW_IRON), "filtered input should be pulled");
            helper.succeed();
        });
    }

    /** A filter with no entries (or no filter) pulls neither input nor fuel and returns leftover inputs to the network. */
    static void emptyFilterPullsNothing(GameTestHelper helper) {
        MegaFurnaceBlockEntity furnace = furnaceNextToChest(helper, new MegaContents(27, List.of(
                new MegaContents.SlotStack(0, new ItemStack(Items.COAL, 4)),
                new MegaContents.SlotStack(1, new ItemStack(Items.RAW_IRON, 4)))));
        furnace.setItem(MegaFurnaceLayout.SLOT_INPUT_START, new ItemStack(Items.RAW_GOLD, 3));
        furnace.setItem(MegaFurnaceLayout.SLOT_FILTER, ModRegistries.SMELTING_FILTER_ITEM.get().getDefaultInstance());
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(furnace.getItem(MegaFurnaceLayout.SLOT_INPUT_START).isEmpty(), "empty filter must pull nothing and return leftover inputs");
            helper.assertTrue(furnace.getItem(MegaFurnaceLayout.SLOT_FUEL).isEmpty(), "empty filter must not pull fuel");
            helper.succeed();
        });
    }

    /** When the network is full, finished items stay in the output buffer. */
    static void fullNetworkKeepsOutput(GameTestHelper helper) {
        int slots = MegaChestConfig.slotsFor(MegaChestTier.COPPER);
        List<MegaContents.SlotStack> full = new java.util.ArrayList<>(slots);
        for (int i = 0; i < slots; i++) {
            full.add(new MegaContents.SlotStack(i, new ItemStack(Items.COBBLESTONE, 64)));
        }
        GameTestSupport.stoneFloor(helper, 1, 1, 4, 3);
        helper.assertTrue(GameTestSupport.placePmc(helper, new BlockPos(2, 1, 2),
                GameTestSupport.megaChestStack(MegaChestTier.COPPER, MegaChestWood.OAK, new MegaContents(slots, full), null)),
                "place full chest");
        helper.assertTrue(placeFurnace(helper, new BlockPos(3, 1, 2), furnaceStack(MegaChestTier.COPPER)), "place furnace");
        MegaFurnaceBlockEntity furnace = requireFurnace(helper, new BlockPos(3, 1, 2));
        furnace.setItem(MegaFurnaceLayout.SLOT_OUTPUT_START, new ItemStack(Items.IRON_INGOT, 5));
        helper.runAfterDelay(60, () -> {
            helper.assertValueEqual(outputCount(furnace, Items.IRON_INGOT), 5, "output must stay in the buffer");
            helper.succeed();
        });
    }

    /** A furnace bridges storage like a crafting table; locked, it walls off others but still reaches its own neighbors. */
    static void connectorAndLockedWall(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 3);
        BlockPos left = new BlockPos(2, 1, 2);
        BlockPos furnacePos = new BlockPos(3, 1, 2);
        BlockPos right = new BlockPos(4, 1, 2);
        ItemStack chest = GameTestSupport.megaChestStack(MegaChestTier.GOLD, MegaChestWood.OAK, null, null);
        helper.assertTrue(GameTestSupport.placePmc(helper, left, chest), "place left");
        helper.assertTrue(GameTestSupport.placePmc(helper, right, chest.copy()), "place right");
        helper.assertTrue(placeFurnace(helper, furnacePos, furnaceStack(MegaChestTier.GOLD)), "place furnace");

        ServerLevel level = helper.getLevel();
        helper.assertValueEqual(MegaChestNetwork.discoverFrom(level, helper.absolutePos(left)).chestCount(), 2,
                "furnace should bridge both chests");

        helper.assertTrue(requireFurnace(helper, furnacePos).lockWith("pin"), "lock furnace");
        helper.assertValueEqual(MegaChestNetwork.discoverFrom(level, helper.absolutePos(left)).chestCount(), 1,
                "locked furnace should wall off the far chest");
        helper.assertValueEqual(MegaChestNetwork.discoverFrom(level, helper.absolutePos(furnacePos)).chestCount(), 2,
                "locked furnace still sees its own neighbors");
        helper.succeed();
    }

    /** The wrench packs a furnace with its network and places it back with tier and contents. */
    static void wrenchPacksFurnace(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 9, 5);
        helper.assertTrue(GameTestSupport.placePmc(helper, new BlockPos(2, 1, 2),
                GameTestSupport.megaChestStack(MegaChestTier.IRON, MegaChestWood.OAK,
                        GameTestSupport.diamondsInSlot0(27, 8), null)), "place chest");
        helper.assertTrue(placeFurnace(helper, new BlockPos(3, 1, 2), furnaceStack(MegaChestTier.EMERALD)), "place furnace");
        requireFurnace(helper, new BlockPos(3, 1, 2)).setItem(MegaFurnaceLayout.SLOT_INPUT_START, new ItemStack(Items.RAW_GOLD, 5));
        requireFurnace(helper, new BlockPos(3, 1, 2)).setItem(MegaFurnaceLayout.SLOT_FILTER, filter(Items.RAW_GOLD));

        ServerLevel level = helper.getLevel();
        ItemStack wrench = ModRegistries.MEGA_WRENCH_ITEM.get().getDefaultInstance();
        wrench.set(ModRegistries.MEGA_WRENCH_TIER.get(), MegaChestTier.GOLD);
        Outcome packed = PortableMegaWrenchItem.pack(level, helper.absolutePos(new BlockPos(2, 1, 2)), Direction.NORTH,
                helper.makeMockServerPlayerInLevel(), wrench);
        helper.assertTrue(packed.result() == InteractionResult.SUCCESS, "pack should succeed");
        helper.assertTrue(level.getBlockState(helper.absolutePos(new BlockPos(3, 1, 2))).isAir(), "furnace should be packed");

        PackedStorageNetwork network = wrench.get(ModRegistries.PACKED_NETWORK.get());
        helper.assertTrue(network != null, "wrench should hold the network");
        helper.assertValueEqual(network.storageCount(), 1, "furnaces must not count as storage");
        helper.assertValueEqual(network.furnaceCount(), 1, "furnace count");
        helper.assertValueEqual(network.totalItems(), 14, "total items include furnace contents and filter");

        Outcome placed = PortableMegaWrenchItem.place(level, helper.absolutePos(new BlockPos(6, 1, 2)), Direction.NORTH, wrench);
        helper.assertTrue(placed.result() == InteractionResult.SUCCESS, "place should succeed");
        MegaFurnaceBlockEntity be = requireFurnace(helper, new BlockPos(7, 1, 2));
        helper.assertValueEqual(be.getTier(), MegaChestTier.EMERALD, "placed furnace tier");
        helper.assertTrue(be.getItem(MegaFurnaceLayout.SLOT_INPUT_START).is(Items.RAW_GOLD)
                        && be.getItem(MegaFurnaceLayout.SLOT_INPUT_START).getCount() == 5,
                "placed furnace keeps its input");
        helper.assertTrue(be.getItem(MegaFurnaceLayout.SLOT_FILTER).has(ModRegistries.SMELTING_FILTER.get()),
                "placed furnace keeps its filter");
        helper.succeed();
    }

    /** Pickup round trip keeps contents, dye, tier, and the lock. */
    static void pickupPreserves(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 3);
        BlockPos first = new BlockPos(2, 1, 2);
        BlockPos second = new BlockPos(4, 1, 2);
        ItemStack stack = furnaceStack(MegaChestTier.DIAMOND);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(0x3366FF));
        helper.assertTrue(placeFurnace(helper, first, stack), "place furnace");
        MegaFurnaceBlockEntity be = requireFurnace(helper, first);
        be.setItem(MegaFurnaceLayout.SLOT_INPUT_START + 7, new ItemStack(Items.SAND, 12));
        be.setItem(MegaFurnaceLayout.SLOT_FILTER, filter(Items.SAND));
        helper.assertTrue(be.lockWith("pin"), "lock furnace");

        ItemStack picked = be.toItemStack(ModRegistries.MEGA_FURNACE_ITEM.get());
        helper.getLevel().removeBlock(helper.absolutePos(first), false);
        helper.assertTrue(placeFurnace(helper, second, picked), "re-place furnace");

        MegaFurnaceBlockEntity placed = requireFurnace(helper, second);
        helper.assertValueEqual(placed.getTier(), MegaChestTier.DIAMOND, "tier");
        helper.assertTrue(placed.hasTrimColor(), "dye should survive");
        helper.assertValueEqual(placed.getItem(MegaFurnaceLayout.SLOT_INPUT_START + 7).getCount(), 12, "lane 8 input");
        helper.assertTrue(placed.getItem(MegaFurnaceLayout.SLOT_FILTER).has(ModRegistries.SMELTING_FILTER.get()),
                "filter should survive");
        helper.assertTrue(placed.isLocked(), "lock should survive");
        helper.succeed();
    }

    /** Hoppers see every face while unlocked and nothing once locked. */
    static void hopperLockCapability(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.assertTrue(placeFurnace(helper, pos, furnaceStack(MegaChestTier.GOLD)), "place furnace");
        for (Direction side : List.of(Direction.UP, Direction.NORTH, Direction.DOWN)) {
            helper.assertTrue(helper.getCapability(Capabilities.Item.BLOCK, pos, side) != null,
                    "unlocked furnace should expose " + side);
        }
        helper.assertTrue(requireFurnace(helper, pos).lockWith("pin"), "lock furnace");
        for (Direction side : List.of(Direction.UP, Direction.NORTH, Direction.DOWN)) {
            helper.assertTrue(helper.getCapability(Capabilities.Item.BLOCK, pos, side) == null,
                    "locked furnace must hide " + side);
        }
        helper.succeed();
    }

    // --- helpers ------------------------------------------------------------

    private static ItemStack furnaceStack(MegaChestTier tier) {
        ItemStack stack = ModRegistries.MEGA_FURNACE_ITEM.get().getDefaultInstance();
        stack.set(DataComponents.BLOCK_STATE, MegaFurnaceStates.stateFor(tier));
        return stack;
    }

    private static ItemStack filter(net.minecraft.world.item.Item item) {
        ItemStack stack = ModRegistries.SMELTING_FILTER_ITEM.get().getDefaultInstance();
        stack.set(ModRegistries.SMELTING_FILTER.get(), SmeltingFilter.fromStacks(List.of(new ItemStack(item))));
        return stack;
    }

    private static MegaFurnaceBlockEntity furnaceNextToChest(GameTestHelper helper, MegaContents contents) {
        GameTestSupport.stoneFloor(helper, 1, 1, 4, 3);
        helper.assertTrue(GameTestSupport.placePmc(helper, new BlockPos(2, 1, 2),
                GameTestSupport.megaChestStack(MegaChestTier.IRON, MegaChestWood.OAK, contents, null)), "place chest");
        helper.assertTrue(placeFurnace(helper, new BlockPos(3, 1, 2), furnaceStack(MegaChestTier.COPPER)), "place furnace");
        return requireFurnace(helper, new BlockPos(3, 1, 2));
    }

    private static boolean placeFurnace(GameTestHelper helper, BlockPos relative, ItemStack stack) {
        return MegaChestPlacement.placeFurnaceFromItem(helper.getLevel(), helper.absolutePos(relative), stack, Direction.NORTH);
    }

    private static MegaFurnaceBlockEntity requireFurnace(GameTestHelper helper, BlockPos relative) {
        return helper.getBlockEntity(relative, MegaFurnaceBlockEntity.class);
    }

    private static int outputCount(MegaFurnaceBlockEntity be, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i = 0; i < MegaFurnaceLayout.OUTPUT_SLOTS; i++) {
            ItemStack stack = be.getItem(MegaFurnaceLayout.SLOT_OUTPUT_START + i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }
}
