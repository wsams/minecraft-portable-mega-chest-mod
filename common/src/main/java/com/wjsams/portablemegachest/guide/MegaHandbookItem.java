package com.wjsams.portablemegachest.guide;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Portable Mega Handbook: right-click to read the in-game guide. */
public class MegaHandbookItem extends Item {
    /** Set by each loader's client entrypoint; dedicated servers never load the book screen. */
    private static Runnable opener = () -> {};

    public MegaHandbookItem(Properties properties) {
        super(properties);
    }

    public static void setClientOpener(Runnable clientOpener) {
        opener = clientOpener;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            opener.run();
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(
            ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.portablemegachest.mega_handbook.tooltip")
                .withStyle(ChatFormatting.GRAY));
    }
}
