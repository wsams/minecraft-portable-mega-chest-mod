package com.wjsams.portablemegachest.fabric.client;

import com.wjsams.portablemegachest.fabric.menu.ConsoleScrollingSlot;
import com.wjsams.portablemegachest.fabric.menu.ScrollingSlot;
import com.wjsams.portablemegachest.util.CountFormat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Slot widget for Mega Chest GUIs: compact counts on scrolling slots, and no
 * BundleMouseActions (those steal wheel scrolling and can crash on hover).
 */
public class MegaChestSlotWidget extends SlotWidget {
    private boolean externalOverride;

    public MegaChestSlotWidget(Slot slot, Minecraft minecraft, int containerWidth, int leftPos, int topPos, TooltipProvider tooltipProvider) {
        super(slot, minecraft, containerWidth, leftPos, topPos, tooltipProvider);
    }

    @Override
    public void overrideItemToRender(@Nullable ItemStack itemStack, @Nullable String itemCount) {
        this.externalOverride = itemStack != null || itemCount != null;
        super.overrideItemToRender(itemStack, itemCount);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        if (!this.externalOverride) {
            ItemStack stack = this.slot().getItem();
            if ((this.slot() instanceof ScrollingSlot || this.slot() instanceof ConsoleScrollingSlot)
                    && !stack.isEmpty()
                    && stack.getCount() != 1) {
                super.overrideItemToRender(null, CountFormat.compact(stack.getCount()));
            } else {
                super.overrideItemToRender(null, null);
            }
        }
        super.extractWidgetRenderState(graphics);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        // Let the screen handle wheel scrolling for the storage window.
        return false;
    }

    @Override
    public void clickSlot(ContainerInput containerInput) {
        // Skip BundleMouseActions; normal slot clicks go through AbstractContainerScreen.
    }

    @Override
    public void onStopHovering() {
        // Skip BundleMouseActions (can throw when leaving a bundle hover state).
    }
}
