package com.wjsams.portablemegachest.fabric.client;

import java.util.ArrayList;
import java.util.List;

import com.wjsams.portablemegachest.fabric.menu.MegaCraftingConsoleMenu;
import com.wjsams.portablemegachest.fabric.network.ConsoleScrollPacket;
import com.wjsams.portablemegachest.fabric.network.ConsoleSearchPacket;
import com.wjsams.portablemegachest.fabric.network.MenuResyncPacket;
import com.wjsams.portablemegachest.util.CountFormat;
import com.wjsams.portablemegachest.util.SearchFieldInput;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.CraftingRecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import org.jspecify.annotations.Nullable;

public class MegaCraftingConsoleScreen extends AbstractContainerScreen<MegaCraftingConsoleMenu> implements RecipeUpdateListener {
    private static final Identifier CHEST_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final Identifier CRAFT_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/crafting_table.png");
    private static final int LABEL_COLOR = 0xFFE0E0E0;
    private static final int COUNT_ROW = MegaCraftingConsoleMenu.COUNT_ROW_HEIGHT;
    /** Player-inventory section starts at this V in generic_54 (slots themselves at V=140). */
    private static final int PLAYER_SECTION_V = 125;
    private static final int PLAYER_SLOTS_V = 140;

    private final CraftingRecipeBookComponent recipeBook;
    private EditBox searchBox;
    private ImageButton recipeButton;
    private boolean scrolling;
    private float scrollOffs;
    private String lastSentQuery = "";

    public MegaCraftingConsoleScreen(MegaCraftingConsoleMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title, MegaCraftingConsoleMenu.GUI_WIDTH, MegaCraftingConsoleMenu.IMAGE_HEIGHT);
        this.recipeBook = new CraftingRecipeBookComponent(menu);
        this.inventoryLabelX = MegaCraftingConsoleMenu.CRAFT_OFFSET_X + 8;
        this.inventoryLabelY = MegaCraftingConsoleMenu.PLAYER_INV_Y - 11;
        this.titleLabelY = 1000;
    }

    @Override
    protected void updateSlotWidgets() {
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : this.menu.slots) {
            widgets.add(new MegaChestSlotWidget(
                    slot,
                    this.minecraft,
                    this.imageWidth,
                    this.leftPos,
                    this.topPos,
                    SlotWidget.defaultTooltipWithCustomEmpty(this.minecraft, this.recipeBook::getGhostSlotTooltip)));
        }
        this.setSlotWidgets(widgets);
    }

    @Override
    protected void init() {
        super.init();
        // ExtendedMenuType can lose the initial inventory sync; force a full resend.
        ClientPlayNetworking.send(new MenuResyncPacket());
        placeConsole();
        this.updateScreenPositions();
        // The book computes its own origin from the size passed here, and that math
        // centers a 166-tall book on the screen. Feed it a size whose origin lands on
        // the crafting panel instead, so the book sits beside that panel at any GUI scale.
        this.recipeBook.init(recipeBookWidth(), recipeBookHeight(), this.minecraft);

        int controlsY = topPos + COUNT_ROW + 4;
        searchBox = new EditBox(this.font, leftPos + 8, controlsY, searchWidth(), 12,
                Component.translatable("gui.portablemegachest.search"));
        searchBox.setHint(Component.translatable("gui.portablemegachest.search"));
        searchBox.setMaxLength(64);
        searchBox.setBordered(true);
        searchBox.setValue(menu.getSearchQuery());
        searchBox.setResponder(this::onSearchChanged);
        addRenderableWidget(searchBox);

        ScreenPosition buttonPos = recipeButtonPosition();
        recipeButton = new ImageButton(buttonPos.x(), buttonPos.y(), 20, 18, RecipeBookComponent.RECIPE_BUTTON_SPRITES, button -> {
            this.recipeBook.toggleVisibility();
            placeConsole();
            this.updateScreenPositions();
            this.recipeBook.init(recipeBookWidth(), recipeBookHeight(), this.minecraft);
            ScreenPosition updated = recipeButtonPosition();
            button.setPosition(updated.x(), updated.y());
            moveSearchBox();
        });
        addRenderableWidget(recipeButton);
        addWidget(this.recipeBook);
        updateScrollOffsFromMenu();
    }

    /** Keep the console on screen, and leave room for the book beside the crafting panel when it is open. */
    private void placeConsole() {
        int left = (this.width - this.imageWidth) / 2;
        if (bookOpen()) {
            int minLeft = RecipeBookComponent.IMAGE_WIDTH + 30 - MegaCraftingConsoleMenu.CRAFT_OFFSET_X;
            if (left < minLeft) {
                left = minLeft;
            }
            int maxLeft = this.width - this.imageWidth;
            if (left > maxLeft) {
                left = Math.max(0, maxLeft);
            }
        }
        this.leftPos = left;
        this.topPos = (this.height - this.imageHeight) / 2;
    }

    private boolean bookOpen() {
        return this.minecraft.player.getRecipeBook().isOpen(RecipeBookType.CRAFTING);
    }

    /**
     * Width that makes RecipeBookComponent's centered origin equal the crafting panel's left edge, minus the book.
     * Assumes the book is not in the narrow overlay mode (x offset 86).
     */
    private int recipeBookWidth() {
        int targetX = this.leftPos + MegaCraftingConsoleMenu.CRAFT_OFFSET_X - RecipeBookComponent.IMAGE_WIDTH;
        return 2 * (targetX + 86) + RecipeBookComponent.IMAGE_WIDTH;
    }

    /** Height that makes the book's top line up with the crafting panel. */
    private int recipeBookHeight() {
        int targetY = this.topPos + MegaCraftingConsoleMenu.CRAFT_PANEL_Y;
        return 2 * targetY + RecipeBookComponent.IMAGE_HEIGHT;
    }

    private int searchWidth() {
        int storageWidth = MegaCraftingConsoleMenu.GUI_WIDTH - 6;
        return storageWidth - 16;
    }

    private ScreenPosition recipeButtonPosition() {
        return new ScreenPosition(
                leftPos + MegaCraftingConsoleMenu.CRAFT_OFFSET_X + 5,
                topPos + MegaCraftingConsoleMenu.CRAFT_PANEL_Y + 4);
    }

    private void moveSearchBox() {
        if (searchBox != null) {
            searchBox.setPosition(leftPos + 8, topPos + COUNT_ROW + 4);
        }
    }

    private void onSearchChanged(String value) {
        if (value.equals(lastSentQuery)) {
            return;
        }
        lastSentQuery = value;
        menu.setSearchQuery(value);
        ClientPlayNetworking.send(new ConsoleSearchPacket(value));
        updateScrollOffsFromMenu();
    }

    private void updateScrollOffsFromMenu() {
        int max = menu.maxScrollRow();
        scrollOffs = max == 0 ? 0f : menu.getScrollRow() / (float) max;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int x = leftPos;
        int y = topPos;
        int storageWidth = MegaCraftingConsoleMenu.GUI_WIDTH - 6;

        // Header (count + search) from the top of the chest texture, stretched across the wide panel.
        blitWide(graphics, CHEST_TEXTURE, x, y, 0, COUNT_ROW + 18, storageWidth);
        // Slot rows: texture V=18 is the first chest slot row. Tile it for 18 columns.
        int slotsY = y + MegaCraftingConsoleMenu.NETWORK_SLOT_Y;
        blitWide(graphics, CHEST_TEXTURE, x, slotsY, 18, MegaCraftingConsoleMenu.VISIBLE_ROWS * 18, storageWidth);
        // Smooth cap under the last row (the gray under a large chest, before the player section).
        int capY = slotsY + MegaCraftingConsoleMenu.VISIBLE_ROWS * 18;
        blitWide(graphics, CHEST_TEXTURE, x, capY, 18 + 6 * 18, MegaCraftingConsoleMenu.STORAGE_BOTTOM_CAP, storageWidth);
        graphics.fill(x + 7, y + 2, x + storageWidth - 7, y + COUNT_ROW + 16, 0x66000000);

        int craftX = x + MegaCraftingConsoleMenu.CRAFT_OFFSET_X;
        int craftY = y + MegaCraftingConsoleMenu.CRAFT_PANEL_Y;
        graphics.blit(GuiPipeline.TEXTURED, CRAFT_TEXTURE, craftX, craftY, 0.0F, 0.0F, 176, 84, 256, 256);

        int playerBlitY = y + MegaCraftingConsoleMenu.PLAYER_INV_Y - (PLAYER_SLOTS_V - PLAYER_SECTION_V);
        int playerBlitHeight = MegaCraftingConsoleMenu.IMAGE_HEIGHT - MegaCraftingConsoleMenu.PLAYER_INV_Y
                + (PLAYER_SLOTS_V - PLAYER_SECTION_V);
        graphics.blit(GuiPipeline.TEXTURED, CHEST_TEXTURE, craftX, playerBlitY,
                0.0F, (float) PLAYER_SECTION_V, 176, playerBlitHeight, 256, 256);

        int barTop = slotsY;
        int barHeight = MegaCraftingConsoleMenu.VISIBLE_ROWS * 18;
        int scrollbarX = x + storageWidth + 1;
        int thumbY = barTop + (int) ((barHeight - 13) * scrollOffs);
        graphics.fill(scrollbarX, barTop, scrollbarX + 4, barTop + barHeight, 0xFF555555);
        graphics.fill(scrollbarX, thumbY, scrollbarX + 4, thumbY + 13, 0xFFAAAAAA);

        String count = CountFormat.ratio(menu.getFilledSlots(), menu.getSlotCapacity());
        int chests = menu.getChestCount();
        if (chests > 0) {
            count = count + " · " + chests;
        }
        graphics.text(this.font, count, x + 8, y + 4, LABEL_COLOR, false);
        // Same spot as the vanilla crafting title: just right of the recipe button, on the gray panel.
        graphics.text(this.font, Component.translatable("container.portablemegachest.console"),
                craftX + 29, craftY + 6, 0xFF404040, false);
    }

    /** Tile a 176-wide container texture across a wider panel, keeping the left and right borders. */
    private void blitWide(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int srcV, int height, int destWidth) {
        graphics.blit(GuiPipeline.TEXTURED, texture, x, y, 0.0F, srcV, 7, height, 256, 256);
        int mid = destWidth - 14;
        int cursor = x + 7;
        while (mid > 0) {
            int w = Math.min(18, mid);
            graphics.blit(GuiPipeline.TEXTURED, texture, cursor, y, 7.0F, srcV, w, height, 256, 256);
            cursor += w;
            mid -= w;
        }
        graphics.blit(GuiPipeline.TEXTURED, texture, x + destWidth - 7, y, 169.0F, srcV, 7, height, 256, 256);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, -12566464, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        this.extractContents(graphics);
        graphics.nextStratum();
        this.recipeBook.extractRenderState(graphics);
        graphics.nextStratum();
        this.extractCarriedItem(graphics);
    }

    @Override
    protected void extractSlots(GuiGraphicsExtractor graphics) {
        super.extractSlots(graphics);
        this.recipeBook.extractGhostRecipe(graphics, this.leftPos, this.topPos, true);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (searchBox != null && searchBox.canConsumeInput()) {
            boolean handled = searchBox.keyPressed(event);
            if (SearchFieldInput.shouldConsumeKeyPress(true, handled, event.isEscape())) {
                return true;
            }
        } else if (this.recipeBook.keyPressed(event)) {
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (searchBox != null && searchBox.canConsumeInput() && searchBox.charTyped(event)) {
            return true;
        }
        return this.recipeBook.charTyped(event) || super.charTyped(event);
    }

    @Override
    public boolean isInputCaptured() {
        return super.isInputCaptured()
                || this.recipeBook.capturesInput()
                || (searchBox != null && searchBox.capturesInput());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (menu.maxScrollRow() > 0) {
            int newRow = Math.clamp(menu.getScrollRow() - (int) Math.signum(scrollY), 0, menu.maxScrollRow());
            if (newRow != menu.getScrollRow()) {
                menu.setScrollRow(newRow);
                ClientPlayNetworking.send(new ConsoleScrollPacket(newRow));
                updateScrollOffsFromMenu();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (this.recipeBook.mouseClicked(event, doubled)) {
            this.setFocused(this.recipeBook);
            return true;
        }
        if (menu.maxScrollRow() > 0) {
            double mouseX = event.x();
            double mouseY = event.y();
            int scrollbarX = leftPos + MegaCraftingConsoleMenu.GUI_WIDTH - 5;
            int top = topPos + MegaCraftingConsoleMenu.NETWORK_SLOT_Y;
            int height = MegaCraftingConsoleMenu.VISIBLE_ROWS * 18;
            if (mouseX >= scrollbarX && mouseX <= scrollbarX + 4 && mouseY >= top && mouseY <= top + height) {
                scrolling = true;
                return true;
            }
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        scrolling = false;
        return super.mouseReleased(event);
    }

    @Override
    protected boolean hasClickedOutside(double mx, double my) {
        boolean outside = super.hasClickedOutside(mx, my);
        // The book sits left of the crafting panel, not left of the wide storage panel.
        return this.recipeBook.hasClickedOutside(
                mx, my,
                this.leftPos + MegaCraftingConsoleMenu.CRAFT_OFFSET_X,
                this.topPos + MegaCraftingConsoleMenu.CRAFT_PANEL_Y,
                MegaCraftingConsoleMenu.CRAFT_GUI_WIDTH,
                RecipeBookComponent.IMAGE_HEIGHT) && outside;
    }

    @Override
    protected void slotClicked(@Nullable SlotWidget slotWidget, int slotId, int buttonNum, ContainerInput containerInput) {
        super.slotClicked(slotWidget, slotId, buttonNum, containerInput);
        this.recipeBook.slotClicked(slotWidget);
    }

    @Override
    public void containerTick() {
        super.containerTick();
        this.recipeBook.tick();
    }

    @Override
    public void recipesUpdated() {
        this.recipeBook.recipesUpdated();
    }

    @Override
    public void fillGhostRecipe(RecipeDisplay display) {
        this.recipeBook.fillGhostRecipe(display);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (scrolling && menu.maxScrollRow() > 0) {
            int top = topPos + MegaCraftingConsoleMenu.NETWORK_SLOT_Y;
            int bottom = top + MegaCraftingConsoleMenu.VISIBLE_ROWS * 18;
            scrollOffs = Math.clamp((float) ((event.y() - top - 6.5) / (bottom - top)), 0f, 1f);
            int newRow = Math.round(scrollOffs * menu.maxScrollRow());
            if (newRow != menu.getScrollRow()) {
                menu.setScrollRow(newRow);
                ClientPlayNetworking.send(new ConsoleScrollPacket(newRow));
            }
            return true;
        }
        return this.recipeBook.mouseDragged(event, dragX, dragY) || super.mouseDragged(event, dragX, dragY);
    }
}
