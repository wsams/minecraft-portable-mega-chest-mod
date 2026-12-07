package com.wjsams.portablemegachest.client;

import com.wjsams.portablemegachest.menu.MegaChestMenu;
import com.wjsams.portablemegachest.network.ScrollPacket;
import com.wjsams.portablemegachest.network.SortPacket;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class MegaChestScreen extends AbstractContainerScreen<MegaChestMenu> {
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");

    private boolean scrolling;
    private float scrollOffs;

    public MegaChestScreen(MegaChestMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title, 176, 222);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("gui.portablemegachest.sort"), b ->
                ClientPacketDistributor.sendToServer(new SortPacket())
        ).bounds(leftPos + 120, topPos + 4, 48, 12).build());
        updateScrollOffsFromMenu();
    }

    private void updateScrollOffsFromMenu() {
        int max = menu.maxScrollRow();
        scrollOffs = max == 0 ? 0f : menu.getScrollRow() / (float) max;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = leftPos;
        int y = topPos;
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);

        if (menu.maxScrollRow() > 0) {
            int scrollbarX = x + 174;
            int scrollbarY = y + 18 + (int) (95 * scrollOffs);
            graphics.fill(scrollbarX, y + 18, scrollbarX + 4, y + 18 + 108, 0xFF555555);
            graphics.fill(scrollbarX, scrollbarY, scrollbarX + 4, scrollbarY + 13, 0xFFAAAAAA);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        graphics.text(this.font,
                Component.literal((menu.getScrollRow() + 1) + "/" + (menu.maxScrollRow() + 1)),
                8, 6, 0x404040, false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = menu.maxScrollRow();
        if (max > 0) {
            int newRow = Mth.clamp(menu.getScrollRow() - (int) Math.signum(scrollY), 0, max);
            if (newRow != menu.getScrollRow()) {
                ClientPacketDistributor.sendToServer(new ScrollPacket(newRow));
                menu.setScrollRow(newRow);
                updateScrollOffsFromMenu();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && menu.maxScrollRow() > 0) {
            double mouseX = event.x();
            double mouseY = event.y();
            int scrollbarX = leftPos + 174;
            int top = topPos + 18;
            if (mouseX >= scrollbarX && mouseX <= scrollbarX + 4 && mouseY >= top && mouseY <= top + 108) {
                scrolling = true;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0) {
            scrolling = false;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (scrolling && menu.maxScrollRow() > 0) {
            float top = topPos + 18;
            float bottom = top + 108 - 13;
            scrollOffs = Mth.clamp((float) ((event.y() - top - 6.5) / (bottom - top)), 0f, 1f);
            int newRow = Math.round(scrollOffs * menu.maxScrollRow());
            if (newRow != menu.getScrollRow()) {
                ClientPacketDistributor.sendToServer(new ScrollPacket(newRow));
                menu.setScrollRow(newRow);
            }
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }
}
