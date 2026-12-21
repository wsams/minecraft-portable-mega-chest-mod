package com.wjsams.portablemegachest.furnace;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.wjsams.portablemegachest.component.SmeltingFilter;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Smelting Filter: right-click to pick up to nine items. In a Portable Mega Furnace's filter slot
 * it tells the furnace which items to pull from its storage network.
 */
public class SmeltingFilterItem extends Item {
    private final Supplier<DataComponentType<SmeltingFilter>> component;
    private final Supplier<MenuType<SmeltingFilterMenu>> menuType;

    public SmeltingFilterItem(
            Properties properties,
            Supplier<DataComponentType<SmeltingFilter>> component,
            Supplier<MenuType<SmeltingFilterMenu>> menuType) {
        super(properties);
        this.component = component;
        this.menuType = menuType;
    }

    public List<Item> filterItems(ItemStack stack) {
        return stack.getOrDefault(component.get(), SmeltingFilter.EMPTY).items();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            player.openMenu(new SimpleMenuProvider(
                    (containerId, inventory, p) -> new SmeltingFilterMenu(
                            menuType.get(), containerId, inventory, s -> s.getItem() instanceof SmeltingFilterItem, hand, component.get()),
                    player.getItemInHand(hand).getHoverName()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(
            ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        List<Item> items = filterItems(stack);
        if (items.isEmpty()) {
            tooltip.accept(Component.translatable("item.portablemegachest.smelting_filter.tooltip.empty")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        for (Item item : items) {
            tooltip.accept(Component.literal("- ").append(item.getName(item.getDefaultInstance()))
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
