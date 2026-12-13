package com.wjsams.portablemegachest.client;

import com.wjsams.portablemegachest.menu.MegaChestMenu;
import com.wjsams.portablemegachest.menu.ScrollingSlot;
import com.wjsams.portablemegachest.network.ClearLockPacket;
import com.wjsams.portablemegachest.network.LockPacket;
import com.wjsams.portablemegachest.network.ScrollPacket;
import com.wjsams.portablemegachest.network.SearchPacket;
import com.wjsams.portablemegachest.network.SortPacket;
import com.wjsams.portablemegachest.util.CountFormat;
import com.wjsams.portablemegachest.util.SearchFieldInput;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.BundleMouseActions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.ItemSlotMouseAction;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

public class MegaChestScreen extends AbstractContainerScreen<MegaChestMenu> {
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final Identifier UPGRADE_VACUUM =
            Identifier.fromNamespaceAndPath("portablemegachest", "textures/gui/upgrade_vacuum.png");
    private static final Identifier UPGRADE_NESTING =
            Identifier.fromNamespaceAndPath("portablemegachest", "textures/gui/upgrade_nesting.png");
    private static final int LABEL_COLOR = 0xFFE0E0E0;
    private static final int COUNT_ROW = MegaChestMenu.COUNT_ROW_HEIGHT;
    private static final int LOCK_ROW = MegaChestMenu.LOCK_ROW_HEIGHT;
    private static final int CHEST_PANEL_TOP = MegaChestMenu.CHEST_SLOT_Y;
    private static final int CHEST_PANEL_HEIGHT = MegaChestMenu.VISIBLE_ROWS * 18;
    private static final int UPGRADE_ICON_SIZE = 12;
    private static final int UPGRADE_ICON_GAP = 2;
    private static final int UPGRADE_ICON_HIT_PAD = 2;
    private static final int UPGRADE_ICON_ENABLED_COLOR = 0xFFFFFFFF;
    private static final int UPGRADE_ICON_DISABLED_COLOR = 0xFF6A6A6A;
    private static final int UPGRADE_ICON_DISABLED_OVERLAY = 0x99000000;
    /** Texture V where the player-inventory section starts in generic_54. */
    private static final int PLAYER_SECTION_V = 125;
    private static final int PLAYER_SLOTS_V = 140;

    private EditBox searchBox;
    private EditBox passcodeBox;
    private boolean scrolling;
    private float scrollOffs;
    private String lastSentQuery = "";
    private boolean showedMask;
    private int vacuumIconX = Integer.MIN_VALUE;
    private int nestingIconX = Integer.MIN_VALUE;
    private int upgradeIconY = Integer.MIN_VALUE;

    public MegaChestScreen(MegaChestMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title, 176, MegaChestMenu.IMAGE_HEIGHT);
        // Sit in the label gap under the lock strip, not under the passcode EditBox.
        this.inventoryLabelY = MegaChestMenu.PLAYER_INV_Y - 11;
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

        int lockY = topPos + MegaChestMenu.LOCK_STRIP_Y + 3;
        passcodeBox = new EditBox(this.font, leftPos + 8, lockY, 78, 12,
                Component.translatable("gui.portablemegachest.passcode"));
        passcodeBox.setMaxLength(32);
        passcodeBox.setBordered(true);
        passcodeBox.setHint(Component.translatable("gui.portablemegachest.passcode"));
        showedMask = menu.hasPasscode();
        if (showedMask) {
            passcodeBox.setValue("****");
        }
        passcodeBox.setResponder(value -> {
            if (showedMask && !"****".equals(value)) {
                showedMask = false;
            }
        });
        addRenderableWidget(passcodeBox);

        addRenderableWidget(Button.builder(Component.translatable("gui.portablemegachest.lock"), b -> {
            String code = passcodeBox.getValue();
            if (showedMask && "****".equals(code)) {
                code = "";
            }
            ClientPacketDistributor.sendToServer(new LockPacket(code));
        }).bounds(leftPos + 90, lockY, 40, 12).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.portablemegachest.clear_lock"), b -> {
            ClientPacketDistributor.sendToServer(new ClearLockPacket());
            passcodeBox.setValue("");
            showedMask = false;
        }).bounds(leftPos + 134, lockY, 34, 12).build());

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
        // Chest rows through the vanilla separator (texture V=0..125).
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y + COUNT_ROW, 0.0F, 0.0F, imageWidth, PLAYER_SECTION_V, 256, 256);

        // Passcode strip under the last storage row; Inventory label sits in the gap below this.
        int lockStripY = y + MegaChestMenu.LOCK_STRIP_Y;
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, lockStripY, 0.0F, (float) PLAYER_SECTION_V, imageWidth, LOCK_ROW, 256, 256);
        graphics.fill(x + 7, lockStripY + 1, x + 169, lockStripY + LOCK_ROW - 1, 0x66000000);

        // Label gap + player inventory: align texture V=140 to PLAYER_INV_Y.
        int playerBlitY = y + MegaChestMenu.PLAYER_INV_Y - (PLAYER_SLOTS_V - PLAYER_SECTION_V);
        int playerBlitHeight = imageHeight - MegaChestMenu.PLAYER_INV_Y + (PLAYER_SLOTS_V - PLAYER_SECTION_V);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, playerBlitY,
                0.0F, (float) PLAYER_SECTION_V, imageWidth, playerBlitHeight, 256, 256);

        graphics.fill(x + 7, y + 2, x + 169, y + COUNT_ROW - 1, 0x66000000);
        graphics.fill(x + 7, y + COUNT_ROW + 3, x + 169, y + COUNT_ROW + 17, 0x66000000);

        String count = countLabel();
        int countWidth = this.font.width(count);
        graphics.text(this.font, count, x + (imageWidth - countWidth) / 2, y + 3, LABEL_COLOR, false);

        drawUpgradeIcons(graphics, x, y);

        if (menu.maxScrollRow() > 0) {
            int scrollbarX = x + 174;
            int barTop = y + CHEST_PANEL_TOP;
            int scrollbarY = barTop + (int) ((CHEST_PANEL_HEIGHT - 13) * scrollOffs);
            graphics.fill(scrollbarX, barTop, scrollbarX + 4, barTop + CHEST_PANEL_HEIGHT, 0xFF555555);
            graphics.fill(scrollbarX, scrollbarY, scrollbarX + 4, scrollbarY + 13, 0xFFAAAAAA);
        }
    }

    /** Recompute icon screen positions from current menu flags (safe to call from click/hover). */
    private void layoutUpgradeIcons(int guiLeft, int guiTop) {
        vacuumIconX = Integer.MIN_VALUE;
        nestingIconX = Integer.MIN_VALUE;
        upgradeIconY = Integer.MIN_VALUE;
        boolean vacuum = menu.hasVacuumUpgrade();
        boolean nesting = menu.hasNestingUpgrade();
        if (!vacuum && !nesting) {
            return;
        }
        upgradeIconY = guiTop + 1;
        int nextX = guiLeft + 169 - UPGRADE_ICON_SIZE;
        if (nesting) {
            nestingIconX = nextX;
            nextX -= UPGRADE_ICON_SIZE + UPGRADE_ICON_GAP;
        }
        if (vacuum) {
            vacuumIconX = nextX;
        }
    }

    private void drawUpgradeIcons(GuiGraphicsExtractor graphics, int guiLeft, int guiTop) {
        layoutUpgradeIcons(guiLeft, guiTop);
        if (nestingIconX != Integer.MIN_VALUE) {
            drawOneUpgradeIcon(
                    graphics,
                    UPGRADE_NESTING,
                    nestingIconX,
                    upgradeIconY,
                    menu.isNestingUpgradeEnabled());
        }
        if (vacuumIconX != Integer.MIN_VALUE) {
            drawOneUpgradeIcon(
                    graphics,
                    UPGRADE_VACUUM,
                    vacuumIconX,
                    upgradeIconY,
                    menu.isVacuumUpgradeEnabled());
        }
    }

    private void drawOneUpgradeIcon(
            GuiGraphicsExtractor graphics, Identifier texture, int x, int y, boolean enabled) {
        int color = enabled ? UPGRADE_ICON_ENABLED_COLOR : UPGRADE_ICON_DISABLED_COLOR;
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                texture,
                x,
                y,
                0.0F,
                0.0F,
                UPGRADE_ICON_SIZE,
                UPGRADE_ICON_SIZE,
                16,
                16,
                color);
        if (!enabled) {
            graphics.fill(x, y, x + UPGRADE_ICON_SIZE, y + UPGRADE_ICON_SIZE, UPGRADE_ICON_DISABLED_OVERLAY);
        }
    }

    private boolean isOverUpgradeIcon(int iconX, double mouseX, double mouseY) {
        if (iconX == Integer.MIN_VALUE || upgradeIconY == Integer.MIN_VALUE) {
            return false;
        }
        return mouseX >= iconX - UPGRADE_ICON_HIT_PAD
                && mouseX < iconX + UPGRADE_ICON_SIZE + UPGRADE_ICON_HIT_PAD
                && mouseY >= upgradeIconY - UPGRADE_ICON_HIT_PAD
                && mouseY < upgradeIconY + UPGRADE_ICON_SIZE + UPGRADE_ICON_HIT_PAD;
    }

    private boolean tryToggleUpgradeIcon(double mouseX, double mouseY) {
        layoutUpgradeIcons(leftPos, topPos);
        if (isOverUpgradeIcon(vacuumIconX, mouseX, mouseY)) {
            menu.setVacuumUpgradeEnabledLocal(!menu.isVacuumUpgradeEnabled());
            this.minecraft.gameMode.handleInventoryButtonClick(menu.containerId, MegaChestMenu.BUTTON_TOGGLE_VACUUM);
            Minecraft.getInstance()
                    .getSoundManager()
                    .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        if (isOverUpgradeIcon(nestingIconX, mouseX, mouseY)) {
            menu.setNestingUpgradeEnabledLocal(!menu.isNestingUpgradeEnabled());
            this.minecraft.gameMode.handleInventoryButtonClick(menu.containerId, MegaChestMenu.BUTTON_TOGGLE_NESTING);
            Minecraft.getInstance()
                    .getSoundManager()
                    .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        return false;
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        layoutUpgradeIcons(leftPos, topPos);
        if (isOverUpgradeIcon(vacuumIconX, mouseX, mouseY)) {
            String key = menu.isVacuumUpgradeEnabled()
                    ? "item.portablemegachest.mega_shulker_box.tooltip.vacuum"
                    : "item.portablemegachest.mega_shulker_box.tooltip.vacuum.disabled";
            graphics.setTooltipForNextFrame(Component.translatable(key), mouseX, mouseY);
            return;
        }
        if (isOverUpgradeIcon(nestingIconX, mouseX, mouseY)) {
            String key = menu.isNestingUpgradeEnabled()
                    ? "item.portablemegachest.mega_shulker_box.tooltip.nesting"
                    : "item.portablemegachest.mega_shulker_box.tooltip.nesting.disabled";
            graphics.setTooltipForNextFrame(Component.translatable(key), mouseX, mouseY);
            return;
        }
        super.extractTooltip(graphics, mouseX, mouseY);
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
        if (searchBox != null && searchBox.canConsumeInput()) {
            boolean handled = searchBox.keyPressed(event);
            if (SearchFieldInput.shouldConsumeKeyPress(true, handled, event.isEscape())) {
                return true;
            }
        } else if (passcodeBox != null && passcodeBox.canConsumeInput()) {
            boolean handled = passcodeBox.keyPressed(event);
            if (SearchFieldInput.shouldConsumeKeyPress(true, handled, event.isEscape())) {
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (searchBox != null && searchBox.canConsumeInput() && searchBox.charTyped(event)) {
            return true;
        }
        if (passcodeBox != null && passcodeBox.canConsumeInput() && passcodeBox.charTyped(event)) {
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean isInputCaptured() {
        return super.isInputCaptured()
                || (searchBox != null && searchBox.capturesInput())
                || (passcodeBox != null && passcodeBox.capturesInput());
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
        // MC 26.x: left click is InputConstants.MOUSE_BUTTON_LEFT (= 1), not GLFW 0.
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && tryToggleUpgradeIcon(event.x(), event.y())) {
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && menu.maxScrollRow() > 0) {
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
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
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
