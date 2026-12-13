package com.wjsams.portablemegachest.fabric.item;

import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaChestWood;
import com.wjsams.portablemegachest.fabric.block.MegaChestBlock;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;

public class MegaChestItem extends BlockItem {
    public MegaChestItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(tierFromStack(stack).translationKey());
    }

    public static MegaChestTier tierFromStack(ItemStack stack) {
        BlockItemStateProperties props = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        MegaChestTier tier = props.get(MegaChestBlock.TIER);
        return tier != null ? tier : MegaChestTier.GOLD;
    }

    public static MegaChestWood woodFromStack(ItemStack stack) {
        BlockItemStateProperties props = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        MegaChestWood wood = props.get(MegaChestBlock.WOOD);
        return wood != null ? wood : MegaChestWood.OAK;
    }

    public static BlockItemStateProperties stateFor(MegaChestWood wood, MegaChestTier tier) {
        return BlockItemStateProperties.EMPTY
                .with(MegaChestBlock.WOOD, wood)
                .with(MegaChestBlock.TIER, tier);
    }
}
