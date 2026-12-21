package com.wjsams.portablemegachest.furnace;

import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.CONTAINER_SIZE;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.MAX_LANES;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.OUTPUT_SLOTS;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.SLOT_FILTER;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.SLOT_FUEL;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.SLOT_INPUT_START;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.SLOT_OUTPUT_START;

import java.util.function.Predicate;

import com.wjsams.portablemegachest.menu.MegaLockMenu;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.level.Level;

/**
 * Menu for the Portable Mega Furnace. Every tier gets all {@link MegaFurnaceLayout#MAX_LANES}
 * lane slots so the slot list is fixed; lanes beyond the tier are inactive (hidden, no clicks).
 */
public class MegaFurnaceMenu extends AbstractContainerMenu implements MegaLockMenu {
    public static final int IMAGE_WIDTH = 176;
    public static final int LANES_PER_ROW = 7;
    public static final int LANE_X = 8;
    public static final int LANE_ROW_Y = 18;
    public static final int LANE_ROW_PITCH = 24;
    public static final int SIDE_X = 152;
    public static final int FILTER_Y = 18;
    public static final int FUEL_Y = 42;
    public static final int FLAME_X = 134;
    public static final int FLAME_Y = 43;
    public static final int OUTPUT_Y = 70;
    public static final int LOCK_STRIP_Y = 90;
    public static final int LOCK_ROW_HEIGHT = 18;
    public static final int PLAYER_INV_Y = 124;
    public static final int IMAGE_HEIGHT = PLAYER_INV_Y + 82;

    private static final int PLAYER_START = CONTAINER_SIZE;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int PLAYER_END = HOTBAR_START + 9;

    private final Container container;
    private final ContainerData data;
    private final Predicate<ItemStack> isFilter;
    private final Level level;
    private final Player player;
    private final RecipePropertySet smeltable;

    /** Client constructor (vanilla menu factory). */
    public MegaFurnaceMenu(MenuType<MegaFurnaceMenu> type, int containerId, Inventory inventory, Predicate<ItemStack> isFilter) {
        this(type, containerId, inventory, new SimpleContainer(CONTAINER_SIZE), new SimpleContainerData(MegaFurnaceLayout.DATA_COUNT), isFilter);
    }

    public MegaFurnaceMenu(
            MenuType<MegaFurnaceMenu> type,
            int containerId,
            Inventory inventory,
            Container container,
            ContainerData data,
            Predicate<ItemStack> isFilter) {
        super(type, containerId);
        checkContainerSize(container, CONTAINER_SIZE);
        checkContainerDataCount(data, MegaFurnaceLayout.DATA_COUNT);
        this.container = container;
        this.data = data;
        this.isFilter = isFilter;
        this.player = inventory.player;
        this.level = inventory.player.level();
        this.smeltable = level.recipeAccess().propertySet(RecipePropertySet.FURNACE_INPUT);

        for (int lane = 0; lane < MAX_LANES; lane++) {
            addSlot(new LaneSlot(container, lane, laneX(lane), laneY(lane)));
        }
        addSlot(new FuelSlot(container, SLOT_FUEL, SIDE_X, FUEL_Y));
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            addSlot(new OutputSlot(inventory.player, container, SLOT_OUTPUT_START + i, LANE_X + i * 18, OUTPUT_Y));
        }
        addSlot(new FilterSlot(container, SLOT_FILTER, SIDE_X, FILTER_Y));
        addStandardInventorySlots(inventory, 8, PLAYER_INV_Y);
        addDataSlots(data);
    }

    public static int laneX(int lane) {
        return LANE_X + (lane % LANES_PER_ROW) * 18;
    }

    public static int laneY(int lane) {
        return LANE_ROW_Y + (lane / LANES_PER_ROW) * LANE_ROW_PITCH;
    }

    /** Single place that builds container slots; the slot constructor differs between game versions. */
    private static Slot.Section section(int containerSlot) {
        if (containerSlot == SLOT_FUEL) {
            return Slot.Section.FUEL;
        }
        if (MegaFurnaceLayout.isOutputSlot(containerSlot)) {
            return Slot.Section.RESULT;
        }
        if (containerSlot == SLOT_FILTER) {
            return Slot.Section.CONTAINER;
        }
        return Slot.Section.INPUT;
    }

    public int lanes() {
        return Math.clamp(data.get(MegaFurnaceLayout.DATA_LANES), 1, MAX_LANES);
    }

    public boolean isLit() {
        return data.get(MegaFurnaceLayout.DATA_LIT_TIME) > 0;
    }

    public float litProgress() {
        int duration = data.get(MegaFurnaceLayout.DATA_LIT_DURATION);
        if (duration == 0) {
            duration = 200;
        }
        return Math.clamp((float) data.get(MegaFurnaceLayout.DATA_LIT_TIME) / duration, 0.0F, 1.0F);
    }

    public float laneProgress(int lane) {
        int current = data.get(MegaFurnaceLayout.DATA_PROGRESS_START + lane);
        int total = data.get(MegaFurnaceLayout.DATA_TOTAL_START + lane);
        return total != 0 && current != 0 ? Math.clamp((float) current / total, 0.0F, 1.0F) : 0.0F;
    }

    public boolean hasPasscode() {
        return data.get(MegaFurnaceLayout.DATA_HAS_PASSCODE) != 0;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public void lockChest(String code) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(container instanceof AbstractMegaFurnaceBlockEntity furnace)) {
            return;
        }
        if (!furnace.lockWith(code)) {
            serverPlayer.sendOverlayMessage(Component.translatable("message.portablemegachest.lock.need_code"));
            return;
        }
        serverPlayer.sendOverlayMessage(Component.translatable("message.portablemegachest.lock.locked_ok"));
        serverPlayer.closeContainer();
    }

    @Override
    public void clearLock() {
        if (!(player instanceof ServerPlayer serverPlayer) || !(container instanceof AbstractMegaFurnaceBlockEntity furnace)) {
            return;
        }
        furnace.clearLock();
        serverPlayer.sendOverlayMessage(Component.translatable("message.portablemegachest.lock.cleared"));
        broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (slotIndex < PLAYER_START) {
            if (!moveItemStackTo(stack, PLAYER_START, PLAYER_END, MegaFurnaceLayout.isOutputSlot(slotIndex))) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, original);
        } else if (isFilter.test(stack)) {
            if (!moveItemStackTo(stack, SLOT_FILTER, SLOT_FILTER + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (smeltable.test(stack) && moveItemStackTo(stack, SLOT_INPUT_START, SLOT_INPUT_START + lanes(), false)) {
            // moved into lanes
        } else if (stack.has(DataComponents.COOKING_FUEL) && moveItemStackTo(stack, SLOT_FUEL, SLOT_FUEL + 1, false)) {
            // moved into fuel
        } else if (slotIndex < HOTBAR_START) {
            if (!moveItemStackTo(stack, HOTBAR_START, PLAYER_END, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, PLAYER_START, HOTBAR_START, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    private class LaneSlot extends Slot {
        private final int lane;

        LaneSlot(Container container, int lane, int x, int y) {
            super(container, SLOT_INPUT_START + lane, x, y, section(SLOT_INPUT_START + lane));
            this.lane = lane;
        }

        @Override
        public boolean isActive() {
            return lane < lanes();
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isActive() && !isFilter.test(stack) && container.canPlaceItem(getContainerSlot(), stack);
        }
    }

    private class FuelSlot extends Slot {
        FuelSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, section(slot));
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !isFilter.test(stack)
                    && (stack.has(DataComponents.COOKING_FUEL) || stack.is(Items.BUCKET))
                    && container.canPlaceItem(getContainerSlot(), stack);
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return stack.is(Items.BUCKET) ? 1 : super.getMaxStackSize(stack);
        }
    }

    private class FilterSlot extends Slot {
        FilterSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, section(slot));
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isFilter.test(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    /** Output slot that pays out banked experience like the vanilla furnace result slot. */
    private static class OutputSlot extends Slot {
        private final Player player;
        private int removeCount;

        OutputSlot(Player player, Container container, int slot, int x, int y) {
            super(container, slot, x, y, section(slot));
            this.player = player;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public ItemStack remove(int amount) {
            if (hasItem()) {
                removeCount += Math.min(amount, getItem().getCount());
            }
            return super.remove(amount);
        }

        @Override
        public void onTake(Player player, ItemStack carried) {
            checkTakeAchievements(carried);
            super.onTake(player, carried);
        }

        @Override
        protected void onQuickCraft(ItemStack picked, int count) {
            removeCount += count;
            checkTakeAchievements(picked);
        }

        @Override
        protected void checkTakeAchievements(ItemStack carried) {
            carried.onCraftedBy(player, removeCount);
            if (player instanceof ServerPlayer serverPlayer && container instanceof AbstractMegaFurnaceBlockEntity furnace) {
                furnace.awardUsedRecipesAndPopExperience(serverPlayer);
            }
            removeCount = 0;
        }
    }
}
