package com.wjsams.portablemegachest.client;

import com.wjsams.portablemegachest.menu.MegaChestMenu;
import com.wjsams.portablemegachest.menu.ScrollingSlot;
import com.wjsams.portablemegachest.network.ScrollPacket;
import com.wjsams.portablemegachest.network.SearchPacket;
import com.wjsams.portablemegachest.network.SortPacket;
import com.wjsams.portablemegachest.util.CountFormat;

import net.minecraft.client.gui.BundleMouseActions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.ItemSlotMouseAction;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

public class MegaChestScreen extends AbstractContainerScreen<MegaChestMenu> {
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int LABEL_COLOR = 0xFFE0E0E0;
    private static final int COUNT_ROW = MegaChestMenu.COUNT_ROW_HEIGHT;
    private static final int VANILLA_GUI_HEIGHT = 222;
    private static final int CHEST_PANEL_TOP = MegaChestMenu.CHEST_SLOT_Y;
    private static final int CHEST_PANEL_HEIGHT = MegaChestMenu.VISIBLE_ROWS * 18;

    private EditBox searchBox;
    private boolean scrolling;
    private float scrollOffs;
    private String lastSentQuery = "";

    public MegaChestScreen(MegaChestMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title, 176, VANILLA_GUI_HEIGHT + COUNT_ROW);
        this.inventoryLabelY = this.imageHeight - 94;
        this.titleLabelY = 1000; // hide default title; count + search use that space
    }

    /**
     * Bundle hover UI steals mouse-wheel scrolling and can crash when selecting
     * items inside our scrolling slots. Treat bundles as plain items here.
     */
    @Override
    protected void addItemSlotMouseAction(ItemSlotMouseAction action) {
        if (action instanceof BundleMouseActions) {
            return;
        }
        super.addItemSlotMouseAction(action);
    }

    @Override
    protected void init() {
        super.init();

        int controlsY = topPos + COUNT_ROW + 4;
        searchBox = new EditBox(this.font, leftPos + 8, controlsY, 120, 12,
                Component.translatable("gui.portablemegachest.search"));
        searchBox.setHint(Component.translatable("gui.portablemegachest.search"));
        searchBox.setMaxLength(64);
        searchBox.setBordered(true);
        searchBox.setValue(menu.getSearchQuery());
        searchBox.setResponder(this::onSearchChanged);
        addRenderableWidget(searchBox);

        addRenderableWidget(Button.builder(Component.translatable("gui.portablemegachest.sort"), b ->
                ClientPacketDistributor.sendToServer(new SortPacket())
        ).bounds(leftPos + 132, controlsY, 36, 12).build());

        updateScrollOffsFromMenu();
    }

    private void onSearchChanged(String value) {
        if (value.equals(lastSentQuery)) {
            return;
        }
        lastSentQuery = value;
        menu.setSearchQuery(value);
        ClientPacketDistributor.sendToServer(new SearchPacket(value));
        updateScrollOffsFromMenu();
    }

    private void updateScrollOffsFromMenu() {
        int max = menu.maxScrollRow();
        scrollOffs = max == 0 ? 0f : menu.getScrollRow() / (float) max;
    }

    private String countLabel() {
        // Occupied slots / configured capacity (not items×64).
        return CountFormat.ratio(menu.getFilledSlots(), menu.getSlotCapacity());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = leftPos;
        int y = topPos;

        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0.0F, 0.0F, imageWidth, COUNT_ROW, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y + COUNT_ROW, 0.0F, 0.0F, imageWidth, VANILLA_GUI_HEIGHT, 256, 256);

        graphics.fill(x + 7, y + 2, x + 169, y + COUNT_ROW - 1, 0x66000000);
        graphics.fill(x + 7, y + COUNT_ROW + 3, x + 169, y + COUNT_ROW + 17, 0x66000000);

        String count = countLabel();
        int countWidth = this.font.width(count);
        graphics.text(this.font, count, x + (imageWidth - countWidth) / 2, y + 3, LABEL_COLOR, false);

        if (menu.maxScrollRow() > 0) {
            int scrollbarX = x + 174;
            int barTop = y + CHEST_PANEL_TOP;
            int scrollbarY = barTop + (int) ((CHEST_PANEL_HEIGHT - 13) * scrollOffs);
            graphics.fill(scrollbarX, barTop, scrollbarX + 4, barTop + CHEST_PANEL_HEIGHT, 0xFF555555);
            graphics.fill(scrollbarX, scrollbarY, scrollbarX + 4, scrollbarY + 13, 0xFFAAAAAA);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, -12566464, false);
    }

    @Override
    protected void renderSlotContents(GuiGraphicsExtractor graphics, ItemStack itemStack, Slot slot, @Nullable String itemCount) {
        if (slot instanceof ScrollingSlot && !itemStack.isEmpty() && itemCount == null && itemStack.getCount() != 1) {
            itemCount = CountFormat.compact(itemStack.getCount());
        }
        super.renderSlotContents(graphics, itemStack, slot, itemCount);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (searchBox != null && searchBox.isFocused()) {
            if (this.minecraft.options.keyInventory.matches(event)) {
                return true;
            }
            if (searchBox.keyPressed(event)) {
                return true;
            }
        }
        return super.keyPressed(event);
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
            int top = topPos + CHEST_PANEL_TOP;
            if (mouseX >= scrollbarX && mouseX <= scrollbarX + 4 && mouseY >= top && mouseY <= top + CHEST_PANEL_HEIGHT) {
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
            float top = topPos + CHEST_PANEL_TOP;
            float bottom = top + CHEST_PANEL_HEIGHT - 13;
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
