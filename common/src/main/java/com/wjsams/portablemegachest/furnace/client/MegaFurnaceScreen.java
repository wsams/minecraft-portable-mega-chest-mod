package com.wjsams.portablemegachest.furnace.client;

import static com.wjsams.portablemegachest.furnace.MegaFurnaceMenu.FILTER_Y;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceMenu.FLAME_X;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceMenu.FLAME_Y;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceMenu.LOCK_ROW_HEIGHT;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceMenu.LOCK_STRIP_Y;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceMenu.PLAYER_INV_Y;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceMenu.SIDE_X;

import com.wjsams.portablemegachest.furnace.MegaFurnaceLayout;
import com.wjsams.portablemegachest.furnace.MegaFurnaceMenu;
import com.wjsams.portablemegachest.util.SearchFieldInput;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Portable Mega Furnace screen; loaders only supply how lock requests reach the server. */
public abstract class MegaFurnaceScreen extends AbstractContainerScreen<MegaFurnaceMenu> {
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot");
    private static final Identifier LIT_SPRITE = Identifier.withDefaultNamespace("container/furnace/lit_progress");
    private static final int HEADER_HEIGHT = 17;
    /** Texture V where the player-inventory section starts in generic_54. */
    private static final int PLAYER_SECTION_V = 125;
    private static final int PLAYER_SLOTS_V = 140;
    private static final int PROGRESS_BACK = 0xFF373737;
    private static final int PROGRESS_FILL = 0xFFFF9A1F;
    private static final int FLAME_BACK = 0xFF8B8B8B;

    private EditBox passcodeBox;
    private boolean showedMask;

    protected MegaFurnaceScreen(MegaFurnaceMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title, MegaFurnaceMenu.IMAGE_WIDTH, MegaFurnaceMenu.IMAGE_HEIGHT);
        this.inventoryLabelY = PLAYER_INV_Y - 11;
    }

    protected abstract void sendLock(String code);

    protected abstract void sendClearLock();

    @Override
    protected void init() {
        super.init();
        int lockY = topPos + LOCK_STRIP_Y + 3;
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
            sendLock(code);
        }).bounds(leftPos + 90, lockY, 40, 12).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.portablemegachest.clear_lock"), b -> {
            sendClearLock();
            passcodeBox.setValue("");
            showedMask = false;
        }).bounds(leftPos + 134, lockY, 34, 12).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = leftPos;
        int y = topPos;
        int playerBlitY = y + PLAYER_INV_Y - (PLAYER_SLOTS_V - PLAYER_SECTION_V);

        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0.0F, 0.0F, imageWidth, HEADER_HEIGHT, 256, 256);
        // Stretch one plain row of the chest texture over the furnace area.
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y + HEADER_HEIGHT, 0.0F, (float) (HEADER_HEIGHT - 1),
                imageWidth, playerBlitY - y - HEADER_HEIGHT, imageWidth, 1, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, playerBlitY, 0.0F, (float) PLAYER_SECTION_V,
                imageWidth, imageHeight - (playerBlitY - y), 256, 256);

        for (Slot slot : menu.slots) {
            if (slot.index >= MegaFurnaceLayout.CONTAINER_SIZE) {
                break;
            }
            if (slot.isActive()) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_SPRITE, x + slot.x - 1, y + slot.y - 1, 18, 18);
            }
        }

        for (int lane = 0; lane < menu.lanes(); lane++) {
            int barX = x + MegaFurnaceMenu.laneX(lane);
            int barY = y + MegaFurnaceMenu.laneY(lane) + 18;
            graphics.fill(barX, barY, barX + 16, barY + 2, PROGRESS_BACK);
            int filled = Mth.ceil(menu.laneProgress(lane) * 16.0F);
            if (filled > 0) {
                graphics.fill(barX, barY, barX + filled, barY + 2, PROGRESS_FILL);
            }
        }

        int flameX = x + FLAME_X;
        int flameY = y + FLAME_Y;
        graphics.fill(flameX + 3, flameY + 11, flameX + 11, flameY + 13, FLAME_BACK);
        if (menu.isLit()) {
            int litHeight = Mth.ceil(menu.litProgress() * 13.0F) + 1;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LIT_SPRITE, 14, 14, 0, 14 - litHeight,
                    flameX, flameY + 14 - litHeight, 14, litHeight);
        }

        int lockStripY = y + LOCK_STRIP_Y;
        graphics.fill(x + 7, lockStripY + 1, x + 169, lockStripY + LOCK_ROW_HEIGHT - 1, 0x66000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int filterX = leftPos + SIDE_X;
        int filterY = topPos + FILTER_Y;
        if (menu.getCarried().isEmpty()
                && !menu.getSlot(MegaFurnaceLayout.SLOT_FILTER).hasItem()
                && mouseX >= filterX - 1 && mouseX < filterX + 17
                && mouseY >= filterY - 1 && mouseY < filterY + 17) {
            graphics.setTooltipForNextFrame(Component.translatable("gui.portablemegachest.mega_furnace.filter_hint"), mouseX, mouseY);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (passcodeBox != null && passcodeBox.canConsumeInput()) {
            boolean handled = passcodeBox.keyPressed(event);
            if (SearchFieldInput.shouldConsumeKeyPress(true, handled, event.isEscape())) {
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (passcodeBox != null && passcodeBox.canConsumeInput() && passcodeBox.charTyped(event)) {
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean isInputCaptured() {
        return super.isInputCaptured() || (passcodeBox != null && passcodeBox.capturesInput());
    }
}
