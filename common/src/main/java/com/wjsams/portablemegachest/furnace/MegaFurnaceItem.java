package com.wjsams.portablemegachest.furnace;

import java.util.function.Consumer;

import com.wjsams.portablemegachest.block.MegaChestTier;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** Portable Mega Furnace item: tier from the block state, contents and dye carried as components. */
public class MegaFurnaceItem extends BlockItem {
    public MegaFurnaceItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(MegaFurnaceStates.translationKey(MegaFurnaceStates.tierFromStack(stack)));
    }

    @Override
    public void appendHoverText(
            ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        MegaChestTier tier = MegaFurnaceStates.tierFromStack(stack);
        tooltip.accept(Component.translatable("item.portablemegachest.mega_furnace.tooltip.lanes", MegaFurnaceStates.lanes(tier))
                .withStyle(ChatFormatting.GRAY));
    }
}
