package com.wjsams.portablemegachest.furnace.client;

import com.wjsams.portablemegachest.furnace.SmeltingFilterMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** One-row chest look: nine ghost slots above the player inventory. */
public class SmeltingFilterScreen extends AbstractContainerScreen<SmeltingFilterMenu> {
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int GHOST_SECTION_HEIGHT = SmeltingFilterMenu.GHOST_Y - 1 + 18;
    private static final int PLAYER_SECTION_V = 126;

    public SmeltingFilterScreen(SmeltingFilterMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title, 176, SmeltingFilterMenu.IMAGE_HEIGHT);
        this.inventoryLabelY = SmeltingFilterMenu.PLAYER_INV_Y - 11;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, GHOST_SECTION_HEIGHT, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos + GHOST_SECTION_HEIGHT, 0.0F, (float) PLAYER_SECTION_V,
                imageWidth, 96, 256, 256);
    }
}
