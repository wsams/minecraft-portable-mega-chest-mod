package com.wjsams.portablemegachest.gametest;

import java.util.List;
import java.util.Set;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaChestWood;
import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.item.MegaChestMapItem;
import com.wjsams.portablemegachest.util.MegaChestPlacement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

final class DeathGameTests {
    private DeathGameTests() {}

    /** Runbook §8: safe placement accepts solid floor + replaceable air; rejects lava / no floor. */
    static void safePlacementRules(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 5);

        BlockPos safe = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.assertTrue(MegaChestPlacement.isSafePlacement(helper.getLevel(), safe),
                "air above stone should be safe");

        BlockPos lavaPos = new BlockPos(3, 1, 2);
        helper.setBlock(lavaPos, Blocks.LAVA);
        helper.assertFalse(
                MegaChestPlacement.isSafePlacement(helper.getLevel(), helper.absolutePos(lavaPos)),
                "lava cell must be unsafe");

        BlockPos floating = helper.absolutePos(new BlockPos(4, 3, 2)); // air with air below
        helper.assertFalse(MegaChestPlacement.isSafePlacement(helper.getLevel(), floating),
                "air with no sturdy floor must be unsafe");

        BlockPos found = MegaChestPlacement.findSafeSpot(
                helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 2)), Set.of());
        helper.assertTrue(found != null, "should find a safe spot near origin");
        helper.succeed();
    }

    /** Runbook §8: death placeFromItem preserves contents / lock / wood / tier. */
    static void placePreservesComponents(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 3, 3);
        BlockPos pos = new BlockPos(2, 1, 2);
        MegaContents contents = GameTestSupport.diamondsInSlot0(27, 12);
        MegaLock lock = new MegaLock("death", true);
        ItemStack stack = GameTestSupport.megaChestStack(
                MegaChestTier.DIAMOND, MegaChestWood.DARK_OAK, contents, lock);

        helper.assertTrue(
                MegaChestPlacement.placeFromItem(
                        helper.getLevel(), helper.absolutePos(pos), stack, Direction.SOUTH),
                "death placeFromItem failed");

        MegaChestBlockEntity be = GameTestSupport.requirePmc(helper, pos);
        helper.assertTrue(be.isLocked(), "lock should survive death place");
        helper.assertTrue(GameTestSupport.inventoryContains(be.getInventory(), new ItemStack(Items.DIAMOND, 12)),
                "contents should survive death place");
        helper.assertValueEqual(
                be.getBlockState().getValue(com.wjsams.portablemegachest.block.MegaChestBlock.TIER),
                MegaChestTier.DIAMOND,
                "tier");
        helper.assertValueEqual(
                be.getBlockState().getValue(com.wjsams.portablemegachest.block.MegaChestBlock.WOOD),
                MegaChestWood.DARK_OAK,
                "wood");
        helper.succeed();
    }

    /** Spec death-recovery.md: fire / soul fire are unsafe; water is replaceable-safe. */
    static void fireAndWaterRules(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 5);

        BlockPos firePos = new BlockPos(2, 1, 2);
        helper.setBlock(firePos, Blocks.FIRE);
        helper.assertFalse(
                MegaChestPlacement.isSafePlacement(helper.getLevel(), helper.absolutePos(firePos)),
                "fire must be unsafe");

        // Soul fire only survives on soul soil/sand; place a valid base first.
        BlockPos soulPos = new BlockPos(3, 1, 2);
        helper.setBlock(new BlockPos(3, 0, 2), Blocks.SOUL_SOIL);
        helper.setBlock(soulPos, Blocks.SOUL_FIRE);
        helper.assertTrue(helper.getBlockState(soulPos).is(Blocks.SOUL_FIRE), "soul fire should be placed");
        helper.assertFalse(
                MegaChestPlacement.isSafePlacement(helper.getLevel(), helper.absolutePos(soulPos)),
                "soul fire must be unsafe");

        BlockPos waterPos = new BlockPos(4, 1, 2);
        helper.setBlock(waterPos, Blocks.WATER);
        helper.assertTrue(
                MegaChestPlacement.isSafePlacement(helper.getLevel(), helper.absolutePos(waterPos)),
                "water above stone should be safe");
        helper.succeed();
    }

    /** Spec death-recovery.md: placeFromItem works for PMEC and PMSB too. */
    static void placePmecAndPmsb(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 3);
        BlockPos pmecPos = new BlockPos(2, 1, 2);
        BlockPos pmsbPos = new BlockPos(4, 1, 2);

        helper.assertTrue(GameTestSupport.placePmec(helper, pmecPos,
                com.wjsams.portablemegachest.ModRegistries.MEGA_ENDER_CHEST_ITEM.get().getDefaultInstance()),
                "death place PMEC");
        helper.assertTrue(GameTestSupport.placePmsb(helper, pmsbPos,
                GameTestSupport.megaShulkerStack(
                        MegaChestTier.GOLD,
                        new com.wjsams.portablemegachest.component.MegaShulkerMods(true, false, true, true),
                        GameTestSupport.diamondsInSlot0(27, 3))),
                "death place PMSB");

        helper.assertTrue(
                helper.getBlockEntity(pmecPos, com.wjsams.portablemegachest.blockentity.MegaEnderChestBlockEntity.class)
                        != null,
                "PMEC BE missing");
        var pmsb = GameTestSupport.requirePmsb(helper, pmsbPos);
        helper.assertTrue(GameTestSupport.inventoryContains(pmsb.getInventory(), new ItemStack(Items.DIAMOND, 3)),
                "PMSB contents should survive death place");
        helper.succeed();
    }

    /**
     * Spec death-recovery.md: death maps stay bound to a placed PMEC, PMSB, or wrench cache chest
     * while the block is there, and clear once it is gone. A normal map never sticks to a vanilla chest.
     */
    static void deathMapsStayBound(GameTestHelper helper) {
        GameTestSupport.stoneFloor(helper, 1, 1, 5, 3);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos pmecPos = new BlockPos(1, 1, 2);
        BlockPos pmsbPos = new BlockPos(3, 1, 2);
        BlockPos cachePos = new BlockPos(5, 1, 2);

        helper.assertTrue(GameTestSupport.placePmec(helper, pmecPos,
                ModRegistries.MEGA_ENDER_CHEST_ITEM.get().getDefaultInstance()), "place PMEC");
        helper.assertTrue(GameTestSupport.placePmsb(helper, pmsbPos,
                ModRegistries.MEGA_SHULKER_BOX_ITEM.get().getDefaultInstance()), "place PMSB");
        helper.assertTrue(MegaChestPlacement.placeVanillaChestWith(
                level, helper.absolutePos(cachePos), Direction.NORTH, List.of(new ItemStack(Items.STICK))),
                "place cache chest");

        ItemStack pmecMap = boundMap(level, helper.absolutePos(pmecPos), false);
        ItemStack pmsbMap = boundMap(level, helper.absolutePos(pmsbPos), false);
        ItemStack cacheMap = boundMap(level, helper.absolutePos(cachePos), true);
        ItemStack normalOnChest = boundMap(level, helper.absolutePos(cachePos), false);
        List<ItemStack> maps = List.of(pmecMap, pmsbMap, cacheMap, normalOnChest);
        tick(level, player, maps);

        helper.assertTrue(pmecMap.has(ModRegistries.MEGA_CHEST_MAP.get()), "PMEC death map should stay bound");
        helper.assertTrue(pmsbMap.has(ModRegistries.MEGA_CHEST_MAP.get()), "PMSB death map should stay bound");
        helper.assertTrue(cacheMap.has(ModRegistries.MEGA_CHEST_MAP.get()), "wrench cache map should stay bound");
        helper.assertFalse(normalOnChest.has(ModRegistries.MEGA_CHEST_MAP.get()),
                "a normal map must not stay bound to a vanilla chest");

        helper.setBlock(pmecPos, Blocks.AIR);
        helper.setBlock(pmsbPos, Blocks.AIR);
        helper.setBlock(cachePos, Blocks.AIR);
        tick(level, player, maps);
        helper.assertFalse(pmecMap.has(ModRegistries.MEGA_CHEST_MAP.get()), "PMEC map should clear when gone");
        helper.assertFalse(pmsbMap.has(ModRegistries.MEGA_CHEST_MAP.get()), "PMSB map should clear when gone");
        helper.assertFalse(cacheMap.has(ModRegistries.MEGA_CHEST_MAP.get()), "cache map should clear when gone");
        helper.succeed();
    }

    private static ItemStack boundMap(ServerLevel level, BlockPos absPos, boolean wrenchCache) {
        ItemStack map = new ItemStack(ModRegistries.MEGA_CHEST_MAP_ITEM.get());
        if (wrenchCache) {
            MegaChestMapItem.bindWrenchCacheMap(level, absPos, map);
        } else {
            MegaChestMapItem.bindMapData(level, absPos, map);
        }
        return map;
    }

    private static void tick(ServerLevel level, ServerPlayer player, List<ItemStack> maps) {
        for (ItemStack map : maps) {
            map.getItem().inventoryTick(map, level, player, null);
        }
    }
}
