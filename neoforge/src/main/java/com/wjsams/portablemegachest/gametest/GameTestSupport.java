package com.wjsams.portablemegachest.gametest;

import java.util.List;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestBlock;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaChestWood;
import com.wjsams.portablemegachest.block.MegaShulkerBoxBlock;
import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaEnderChestBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaShulkerBoxBlockEntity;
import com.wjsams.portablemegachest.item.MegaEnderChestItem;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.component.MegaShulkerMods;
import com.wjsams.portablemegachest.util.MegaChestPlacement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;

final class GameTestSupport {
    private GameTestSupport() {}

    static void stoneFloor(GameTestHelper helper, int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    static ItemStack megaChestStack(MegaChestTier tier, MegaChestWood wood, MegaContents contents, MegaLock lock) {
        ItemStack stack = ModRegistries.MEGA_CHEST_ITEM.get().getDefaultInstance();
        stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY
                .with(MegaChestBlock.TIER, tier)
                .with(MegaChestBlock.WOOD, wood));
        if (contents != null && contents.size() > 0) {
            stack.set(ModRegistries.MEGA_CONTENTS.get(), contents);
        }
        if (lock != null && lock.hasPasscode()) {
            stack.set(ModRegistries.MEGA_LOCK.get(), lock);
        }
        return stack;
    }

    static ItemStack megaEnderStack(MegaChestTier tier) {
        ItemStack stack = ModRegistries.MEGA_ENDER_CHEST_ITEM.get().getDefaultInstance();
        stack.set(DataComponents.BLOCK_STATE, MegaEnderChestItem.stateFor(tier));
        return stack;
    }

    static ItemStack megaShulkerStack(MegaChestTier tier, MegaShulkerMods mods, MegaContents contents) {
        ItemStack stack = ModRegistries.MEGA_SHULKER_BOX_ITEM.get().getDefaultInstance();
        stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY
                .with(MegaShulkerBoxBlock.TIER, tier));
        if (mods != null && mods.hasAny()) {
            stack.set(ModRegistries.MEGA_SHULKER_MODS.get(), mods);
        }
        if (contents != null && contents.size() > 0) {
            stack.set(ModRegistries.MEGA_CONTENTS.get(), contents);
        }
        return stack;
    }

    static MegaContents diamondsInSlot0(int slotCount, int count) {
        return new MegaContents(slotCount, List.of(new MegaContents.SlotStack(0, new ItemStack(Items.DIAMOND, count))));
    }

    static boolean placePmc(GameTestHelper helper, BlockPos relative, ItemStack stack) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(relative);
        return MegaChestPlacement.placeFromItem(level, abs, stack, Direction.NORTH);
    }

    static boolean placePmsb(GameTestHelper helper, BlockPos relative, ItemStack stack) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(relative);
        return MegaChestPlacement.placeShulkerFromItem(level, abs, stack, Direction.NORTH);
    }

    static boolean placePmec(GameTestHelper helper, BlockPos relative, ItemStack stack) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(relative);
        return MegaChestPlacement.placeFromItem(level, abs, stack, Direction.NORTH);
    }

    static MegaChestBlockEntity requirePmc(GameTestHelper helper, BlockPos relative) {
        return helper.getBlockEntity(relative, MegaChestBlockEntity.class);
    }

    static MegaShulkerBoxBlockEntity requirePmsb(GameTestHelper helper, BlockPos relative) {
        return helper.getBlockEntity(relative, MegaShulkerBoxBlockEntity.class);
    }

    static MegaEnderChestBlockEntity requirePmec(GameTestHelper helper, BlockPos relative) {
        return helper.getBlockEntity(relative, MegaEnderChestBlockEntity.class);
    }

    static ItemStack itemFromPmc(MegaChestBlockEntity be) {
        ItemStack stack = ModRegistries.MEGA_CHEST_ITEM.get().getDefaultInstance();
        MegaChestBlock.applyStateToItem(stack, be.getBlockState());
        be.writeToItem(stack);
        return stack;
    }

    static ItemStack itemFromPmsb(MegaShulkerBoxBlockEntity be) {
        ItemStack stack = ModRegistries.MEGA_SHULKER_BOX_ITEM.get().getDefaultInstance();
        MegaShulkerBoxBlock.applyStateToItem(stack, be.getBlockState());
        be.writeToItem(stack);
        return stack;
    }

    static ItemStack itemFromPmec(MegaEnderChestBlockEntity be) {
        ItemStack stack = ModRegistries.MEGA_ENDER_CHEST_ITEM.get().getDefaultInstance();
        be.writeToItem(stack);
        return stack;
    }

    static boolean inventoryContains(net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler handler, ItemStack needle) {
        for (int i = 0; i < handler.size(); i++) {
            ItemStack stack = ItemUtil.getStack(handler, i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, needle)
                    && stack.getCount() >= needle.getCount()) {
                return true;
            }
            if (!stack.isEmpty() && stack.is(needle.getItem()) && stack.getCount() >= needle.getCount()) {
                return true;
            }
        }
        return false;
    }

    static boolean isValidInsert(net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler handler, ItemStack stack) {
        return handler.isValid(0, ItemResource.of(stack));
    }
}
