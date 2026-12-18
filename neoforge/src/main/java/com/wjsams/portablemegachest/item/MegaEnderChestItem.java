package com.wjsams.portablemegachest.item;

import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaEnderChestBlock;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;

/**
 * Portable Mega Ender Chest item: contents live in per-player storage, not on the item.
 * The metal tier rides in {@code BLOCK_STATE}; items without it are legacy diamond terminals.
 */
public class MegaEnderChestItem extends BlockItem {
    public MegaEnderChestItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
        return false;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(translationKey(tierFromStack(stack)));
    }

    public static String translationKey(MegaChestTier tier) {
        return "block.portablemegachest.mega_ender_chest." + tier.getSerializedName();
    }

    public static MegaChestTier tierFromStack(ItemStack stack) {
        BlockItemStateProperties props = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        MegaChestTier tier = props.get(MegaEnderChestBlock.TIER);
        return tier != null ? tier : MegaChestTier.DIAMOND;
    }

    public static BlockItemStateProperties stateFor(MegaChestTier tier) {
        return BlockItemStateProperties.EMPTY.with(MegaEnderChestBlock.TIER, tier);
    }
}
