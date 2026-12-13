package com.wjsams.portablemegachest.item;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * Portable Mega Ender Chest item: contents live in per-player storage, not on the item.
 */
public class MegaEnderChestItem extends BlockItem {
    public MegaEnderChestItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
        return false;
    }
}
