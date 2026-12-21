package com.wjsams.portablemegachest.furnace;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.wjsams.portablemegachest.component.SmeltingFilter;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Smelting Filter editor: nine ghost slots that copy one of the clicked item and never consume it.
 * The server writes every change straight back to the filter in the player's hand.
 */
public class SmeltingFilterMenu extends AbstractContainerMenu {
    public static final int GHOST_X = 8;
    public static final int GHOST_Y = 18;
    public static final int PLAYER_INV_Y = 49;
    public static final int IMAGE_HEIGHT = PLAYER_INV_Y + 83;

    private static final int GHOST_END = SmeltingFilter.SIZE;
    private static final int HOTBAR_START = GHOST_END + 27;
    private static final int PLAYER_END = HOTBAR_START + 9;

    private final Container ghosts;
    private final Predicate<ItemStack> isFilter;
    private final @Nullable InteractionHand hand;
    private final @Nullable DataComponentType<SmeltingFilter> component;
    private final Player player;
    private boolean loading;

    /** Client constructor (vanilla menu factory); slot contents arrive through normal menu sync. */
    public SmeltingFilterMenu(MenuType<SmeltingFilterMenu> type, int containerId, Inventory inventory, Predicate<ItemStack> isFilter) {
        this(type, containerId, inventory, isFilter, null, null);
    }

    public SmeltingFilterMenu(
            MenuType<SmeltingFilterMenu> type,
            int containerId,
            Inventory inventory,
            Predicate<ItemStack> isFilter,
            @Nullable InteractionHand hand,
            @Nullable DataComponentType<SmeltingFilter> component) {
        super(type, containerId);
        this.isFilter = isFilter;
        this.hand = hand;
        this.component = component;
        this.player = inventory.player;
        this.ghosts = new SimpleContainer(SmeltingFilter.SIZE) {
            @Override
            public void setChanged() {
                super.setChanged();
                saveToHeld();
            }
        };
        if (hand != null && component != null) {
            loading = true;
            List<ItemStack> stacks = player.getItemInHand(hand).getOrDefault(component, SmeltingFilter.EMPTY).toStacks();
            for (int i = 0; i < stacks.size(); i++) {
                ghosts.setItem(i, stacks.get(i));
            }
            loading = false;
        }

        for (int i = 0; i < SmeltingFilter.SIZE; i++) {
            addSlot(new GhostSlot(ghosts, i, GHOST_X + i * 18, GHOST_Y));
        }
        int lockedHotbar = player.getMainHandItem() == player.getItemInHand(hand == null ? InteractionHand.MAIN_HAND : hand)
                        && isFilter.test(player.getMainHandItem())
                ? inventory.getSelectedSlot()
                : -1;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + (row + 1) * 9, 8 + col * 18, PLAYER_INV_Y + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int col = 0; col < 9; col++) {
            if (col == lockedHotbar) {
                addSlot(new LockedSlot(inventory, col, 8 + col * 18, PLAYER_INV_Y + 58));
            } else {
                addSlot(new Slot(inventory, col, 8 + col * 18, PLAYER_INV_Y + 58, Slot.Section.HOTBAR));
            }
        }
    }

    private void saveToHeld() {
        if (loading || hand == null || component == null) {
            return;
        }
        ItemStack held = player.getItemInHand(hand);
        if (!isFilter.test(held)) {
            return;
        }
        List<ItemStack> stacks = new ArrayList<>(SmeltingFilter.SIZE);
        for (int i = 0; i < SmeltingFilter.SIZE; i++) {
            stacks.add(ghosts.getItem(i));
        }
        SmeltingFilter filter = SmeltingFilter.fromStacks(stacks);
        if (filter.isEmpty()) {
            held.remove(component);
        } else {
            held.set(component, filter);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return hand == null || isFilter.test(player.getItemInHand(hand));
    }

    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput input, Player player) {
        if (input == ContainerInput.SWAP) {
            return;
        }
        if (slotIndex >= 0 && slotIndex < GHOST_END) {
            if (input == ContainerInput.PICKUP || input == ContainerInput.QUICK_MOVE) {
                ItemStack carried = getCarried();
                ghosts.setItem(slotIndex, carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
            }
            return;
        }
        super.clicked(slotIndex, buttonNum, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        if (slotIndex < GHOST_END) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slots.get(slotIndex).getItem();
        if (stack.isEmpty() || isFilter.test(stack)) {
            return ItemStack.EMPTY;
        }
        int empty = -1;
        for (int i = 0; i < GHOST_END; i++) {
            ItemStack ghost = ghosts.getItem(i);
            if (ghost.is(stack.getItem())) {
                return ItemStack.EMPTY;
            }
            if (ghost.isEmpty() && empty < 0) {
                empty = i;
            }
        }
        if (empty >= 0) {
            ghosts.setItem(empty, stack.copyWithCount(1));
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
        return target.container != ghosts && super.canTakeItemForPickAll(carried, target);
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return slot.container != ghosts;
    }

    private static class GhostSlot extends Slot {
        GhostSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.CONTAINER);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    /** The hotbar slot holding the open filter; it cannot be moved while the editor is open. */
    private static class LockedSlot extends Slot {
        LockedSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.HOTBAR);
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
