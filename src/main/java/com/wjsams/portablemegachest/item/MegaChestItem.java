package com.wjsams.portablemegachest.item;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * Portable Mega Chest item: never destroyed as a world item entity
 * (creeper blasts, fire, lava, cactus, etc.).
 */
public class MegaChestItem extends BlockItem {
    public MegaChestItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
        return false;
    }
}
