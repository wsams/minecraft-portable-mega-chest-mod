package com.wjsams.portablemegachest.menu;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaLidHost;
import com.wjsams.portablemegachest.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaEnderChestBlockEntity;
import com.wjsams.portablemegachest.blockentity.MegaShulkerBoxBlockEntity;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.component.MegaShulkerMods;
import com.wjsams.portablemegachest.item.MegaShulkerBoxItem;
import com.wjsams.portablemegachest.storage.MegaEnderInventories;
import com.wjsams.portablemegachest.util.ItemSearch;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jspecify.annotations.Nullable;

public class MegaChestMenu extends AbstractContainerMenu implements MegaLockMenu {
    public static final int COLUMNS = 9;
    public static final int VISIBLE_ROWS = 6;
    public static final int VISIBLE_SLOTS = COLUMNS * VISIBLE_ROWS;
    /** Extra top strip for the fill meter above search/sort. */
    public static final int COUNT_ROW_HEIGHT = 14;
    /** Y of the first chest slot (vanilla 18, plus the count row). */
    public static final int CHEST_SLOT_Y = 18 + COUNT_ROW_HEIGHT;
    /** Strip between storage and player inventory for passcode controls. */
    public static final int LOCK_ROW_HEIGHT = 18;
    /** Top of the lock strip: directly under the last storage row. */
    public static final int LOCK_STRIP_Y = CHEST_SLOT_Y + VISIBLE_ROWS * 18;
    /** Vanilla gap under the lock strip for the Inventory label. */
    public static final int INV_LABEL_GAP = 14;
    /** Y of the player inventory (storage end + lock strip + label gap). */
    public static final int PLAYER_INV_Y = LOCK_STRIP_Y + LOCK_ROW_HEIGHT + INV_LABEL_GAP;
    /** Vanilla generic_54 body height before our extra strips. */
    public static final int VANILLA_GUI_HEIGHT = 222;
    public static final int IMAGE_HEIGHT = VANILLA_GUI_HEIGHT + COUNT_ROW_HEIGHT + LOCK_ROW_HEIGHT;
    /** Inventory-button id: toggle vacuum enable. */
    public static final int BUTTON_TOGGLE_VACUUM = 0;
    /** Inventory-button id: toggle nesting enable. */
    public static final int BUTTON_TOGGLE_NESTING = 1;

    private final ItemStacksResourceHandler handler;
    private final ContainerLevelAccess access;
    private final MegaLockHost lockHost;
    private final Block validBlock;
    private final CloseSound closeSound;
    private final @Nullable HeldMegaShulkerHost heldHost;
    private final Player player;
    private int scrollRow;
    private String searchQuery = "";
    /**
     * When non-null, visible slots map through this list of absolute inventory indices
     * (search filter). Otherwise the view is a straight window over the handler.
     * Server-only; the client uses {@link #viewSize} from a DataSlot instead.
     */
    private int[] viewIndices;
    /**
     * Number of slots in the current view (full capacity, or filtered match count).
     * Synced to the client so search cannot hide slots when the client handler is empty.
     */
    private int viewSize;
    /**
     * Client-only shadow of the 54 visible slots. Container sync writes here by local index
     * so a mismatched scrollRow cannot poke stacks into the wrong absolute inventory slots.
     */
    private final ItemStack[] clientView = new ItemStack[VISIBLE_SLOTS];
    private int filledSlots;
    private int totalItems;
    private int hasPasscodeFlag;
    private boolean vacuumUpgrade;
    private boolean nestingUpgrade;
    private int vacuumEnabledFlag = 1;
    private int nestingEnabledFlag = 1;

    private enum CloseSound {
        CHEST,
        ENDER,
        SHULKER
    }

    public MegaChestMenu(int containerId, Inventory playerInv, MegaChestBlockEntity blockEntity) {
        this(
                containerId,
                playerInv,
                blockEntity.getInventory(),
                blockEntity,
                ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos()),
                ModRegistries.MEGA_CHEST.get(),
                CloseSound.CHEST,
                null);
    }

    public MegaChestMenu(int containerId, Inventory playerInv, MegaShulkerBoxBlockEntity blockEntity) {
        this(
                containerId,
                playerInv,
                blockEntity.getInventory(),
                blockEntity,
                ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos()),
                ModRegistries.MEGA_SHULKER_BOX.get(),
                CloseSound.SHULKER,
                null);
    }

    public MegaChestMenu(
            int containerId,
            Inventory playerInv,
            ItemStacksResourceHandler handler,
            MegaLockHost lockHost,
            ContainerLevelAccess access,
            Block validBlock) {
        this(
                containerId,
                playerInv,
                handler,
                lockHost,
                access,
                validBlock,
                validBlock == ModRegistries.MEGA_ENDER_CHEST.get()
                        ? CloseSound.ENDER
                        : validBlock == ModRegistries.MEGA_SHULKER_BOX.get()
                                ? CloseSound.SHULKER
                                : CloseSound.CHEST,
                null);
    }

    public static MegaChestMenu forHeldShulker(
            int containerId,
            Inventory playerInv,
            ItemStacksResourceHandler handler,
            HeldMegaShulkerHost host) {
        return new MegaChestMenu(
                containerId,
                playerInv,
                handler,
                host,
                ContainerLevelAccess.NULL,
                ModRegistries.MEGA_SHULKER_BOX.get(),
                CloseSound.SHULKER,
                host);
    }

    private MegaChestMenu(
            int containerId,
            Inventory playerInv,
            ItemStacksResourceHandler handler,
            MegaLockHost lockHost,
            ContainerLevelAccess access,
            Block validBlock,
            CloseSound closeSound,
            @Nullable HeldMegaShulkerHost heldHost) {
        super(ModRegistries.MEGA_CHEST_MENU.get(), containerId);
        this.lockHost = lockHost;
        this.player = playerInv.player;
        this.handler = handler;
        this.access = access;
        this.validBlock = validBlock;
        this.closeSound = closeSound;
        this.heldHost = heldHost;
        this.scrollRow = 0;
        this.hasPasscodeFlag = lockHost.hasPasscode() ? 1 : 0;
        if (heldHost != null) {
            MegaShulkerMods mods = MegaShulkerBoxItem.modsFrom(heldHost.stack());
            this.vacuumUpgrade = mods.vacuum();
            this.nestingUpgrade = mods.nesting();
            this.vacuumEnabledFlag = mods.vacuumEnabled() ? 1 : 0;
            this.nestingEnabledFlag = mods.nestingEnabled() ? 1 : 0;
        } else if (lockHost instanceof MegaShulkerBoxBlockEntity shulker) {
            this.vacuumUpgrade = shulker.hasVacuum();
            this.nestingUpgrade = shulker.hasNesting();
            this.vacuumEnabledFlag = shulker.isVacuumEnabled() ? 1 : 0;
            this.nestingEnabledFlag = shulker.isNestingEnabled() ? 1 : 0;
        }
        Arrays.fill(clientView, ItemStack.EMPTY);

        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return scrollRow;
            }

            @Override
            public void set(int value) {
                scrollRow = Math.max(0, Math.min(value, maxScrollRow()));
                clearScrollingCaches();
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return filledSlots;
            }

            @Override
            public void set(int value) {
                filledSlots = Math.max(0, value);
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return totalItems;
            }

            @Override
            public void set(int value) {
                totalItems = Math.max(0, value);
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return lockHost.hasPasscode() ? 1 : 0;
            }

            @Override
            public void set(int value) {
                hasPasscodeFlag = value != 0 ? 1 : 0;
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return viewSize;
            }

            @Override
            public void set(int value) {
                viewSize = Math.max(0, value);
                clearScrollingCaches();
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return vacuumEnabledFlag;
            }

            @Override
            public void set(int value) {
                vacuumEnabledFlag = value != 0 ? 1 : 0;
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return nestingEnabledFlag;
            }

            @Override
            public void set(int value) {
                nestingEnabledFlag = value != 0 ? 1 : 0;
            }
        });

        for (int row = 0; row < VISIBLE_ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                int local = row * COLUMNS + col;
                addSlot(new ScrollingSlot(this, local, 8 + col * 18, CHEST_SLOT_Y + row * 18));
            }
        }

        addStandardInventorySlots(playerInv, 8, PLAYER_INV_Y);
        rebuildView();
        recountTotals();
        if (heldHost == null && !player.level().isClientSide() && lockHost instanceof MegaLidHost lidHost) {
            lidHost.startOpen(player);
        }
    }

    /** True when this menu is the GUI of {@code host} (placed block entity). */
    public boolean isHostedBy(Object host) {
        return heldHost == null && lockHost == host;
    }

    public static MegaChestMenu fromNetwork(int containerId, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int savedSlots = buf.readableBytes() > 0 ? buf.readVarInt() : -1;
        boolean hasPasscode = buf.readableBytes() > 0 && buf.readBoolean();
        boolean held = buf.readableBytes() > 0 && buf.readBoolean();
        if (held && buf.readableBytes() > 0) {
            buf.readVarInt(); // inventory slot; client uses empty handler host
        }
        boolean vacuum = buf.readableBytes() > 0 && buf.readBoolean();
        boolean nesting = buf.readableBytes() > 0 && buf.readBoolean();
        boolean vacuumEnabled = buf.readableBytes() == 0 || buf.readBoolean();
        boolean nestingEnabled = buf.readableBytes() == 0 || buf.readBoolean();
        if (held) {
            int slots = savedSlots > 0 ? savedSlots : 27;
            ItemStacksResourceHandler clientHandler = new ItemStacksResourceHandler(slots);
            MegaLockHost host = HeldMegaShulkerHost.clientHost(hasPasscode);
            MegaChestMenu menu = new MegaChestMenu(
                    containerId,
                    playerInv,
                    clientHandler,
                    host,
                    ContainerLevelAccess.NULL,
                    ModRegistries.MEGA_SHULKER_BOX.get(),
                    CloseSound.SHULKER,
                    null);
            menu.applyUpgradeFlags(vacuum, nesting, vacuumEnabled, nestingEnabled);
            return menu;
        }
        BlockEntity be = playerInv.player.level().getBlockEntity(pos);
        ContainerLevelAccess access = ContainerLevelAccess.create(playerInv.player.level(), pos);
        if (be instanceof MegaEnderChestBlockEntity ender) {
            if (hasPasscode && !ender.hasPasscode()) {
                ender.applyLock(new MegaLock("?", false));
            }
            int slots = savedSlots > 0 ? savedSlots : MegaEnderInventories.slotCount();
            ItemStacksResourceHandler clientHandler = new ItemStacksResourceHandler(slots);
            return new MegaChestMenu(
                    containerId,
                    playerInv,
                    clientHandler,
                    ender,
                    access,
                    ModRegistries.MEGA_ENDER_CHEST.get(),
                    CloseSound.ENDER,
                    null);
        }
        if (be instanceof MegaShulkerBoxBlockEntity shulker) {
            if (savedSlots > 0) {
                shulker.ensureSlotCount(savedSlots);
            }
            if (hasPasscode && !shulker.hasPasscode()) {
                shulker.applyLock(new MegaLock("?", false));
            }
            MegaChestMenu menu = new MegaChestMenu(containerId, playerInv, shulker);
            menu.applyUpgradeFlags(vacuum, nesting, vacuumEnabled, nestingEnabled);
            return menu;
        }
        if (be instanceof MegaChestBlockEntity mega) {
            if (savedSlots > 0) {
                mega.ensureSlotCount(savedSlots);
            }
            // Client BE may only know HasPasscode from the chunk tag; keep menu flag in sync.
            if (hasPasscode && !mega.hasPasscode()) {
                mega.applyLock(new MegaLock("?", false));
            }
            return new MegaChestMenu(containerId, playerInv, mega);
        }
        MegaChestBlockEntity dummy = new MegaChestBlockEntity(pos,
                ModRegistries.MEGA_CHEST.get().defaultBlockState());
        return new MegaChestMenu(containerId, playerInv, dummy);
    }

    private void applyUpgradeFlags(boolean vacuum, boolean nesting, boolean vacuumEnabled, boolean nestingEnabled) {
        this.vacuumUpgrade = vacuum;
        this.nestingUpgrade = nesting;
        this.vacuumEnabledFlag = vacuumEnabled ? 1 : 0;
        this.nestingEnabledFlag = nestingEnabled ? 1 : 0;
    }

    public ItemStacksResourceHandler getHandler() {
        return handler;
    }

    public boolean isClientSide() {
        return player.level().isClientSide();
    }

    public ItemStack getClientView(int localIndex) {
        ItemStack stack = clientView[localIndex];
        return stack == null ? ItemStack.EMPTY : stack;
    }

    public void setClientView(int localIndex, ItemStack stack) {
        clientView[localIndex] = stack.isEmpty() ? ItemStack.EMPTY : stack;
    }

    public int getScrollRow() {
        return scrollRow;
    }

    public int getFilledSlots() {
        return filledSlots;
    }

    public int getTotalItems() {
        return totalItems;
    }

    public int getSlotCapacity() {
        return handler.size();
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public boolean hasPasscode() {
        return isClientSide() ? hasPasscodeFlag != 0 : lockHost.hasPasscode();
    }

    public boolean hasVacuumUpgrade() {
        return vacuumUpgrade;
    }

    public boolean hasNestingUpgrade() {
        return nestingUpgrade;
    }

    public boolean isVacuumUpgradeEnabled() {
        return vacuumEnabledFlag != 0;
    }

    public boolean isNestingUpgradeEnabled() {
        return nestingEnabledFlag != 0;
    }

    /** Client-only optimistic flip before the DataSlot sync arrives. */
    public void setVacuumUpgradeEnabledLocal(boolean enabled) {
        vacuumEnabledFlag = enabled ? 1 : 0;
    }

    /** Client-only optimistic flip before the DataSlot sync arrives. */
    public void setNestingUpgradeEnabledLocal(boolean enabled) {
        nestingEnabledFlag = enabled ? 1 : 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_TOGGLE_VACUUM) {
            toggleShulkerUpgrade(true);
            return true;
        }
        if (id == BUTTON_TOGGLE_NESTING) {
            toggleShulkerUpgrade(false);
            return true;
        }
        return false;
    }

    /**
     * Toggle enable state for an installed vacuum ({@code vacuumKind}) or nesting upgrade.
     * No-op on non-shulker menus or when the upgrade is not installed.
     */
    public void toggleShulkerUpgrade(boolean vacuumKind) {
        if (isClientSide()) {
            return;
        }
        boolean isShulker = heldHost != null || lockHost instanceof MegaShulkerBoxBlockEntity;
        if (!isShulker) {
            return;
        }
        if (vacuumKind ? !vacuumUpgrade : !nestingUpgrade) {
            return;
        }

        if (heldHost != null) {
            if (!heldHost.stillHolding()) {
                return;
            }
            ItemStack stack = heldHost.stack();
            MegaShulkerMods mods = MegaShulkerBoxItem.modsFrom(stack);
            MegaShulkerMods next = vacuumKind ? mods.toggleVacuumEnabled() : mods.toggleNestingEnabled();
            if (next.equals(mods)) {
                return;
            }
            stack.set(ModRegistries.MEGA_SHULKER_MODS.get(), next);
            vacuumEnabledFlag = next.vacuumEnabled() ? 1 : 0;
            nestingEnabledFlag = next.nestingEnabled() ? 1 : 0;
            broadcastChanges();
            return;
        }

        if (lockHost instanceof MegaShulkerBoxBlockEntity shulker) {
            MegaShulkerMods mods = shulker.toMods();
            MegaShulkerMods next = vacuumKind ? mods.toggleVacuumEnabled() : mods.toggleNestingEnabled();
            if (next.equals(mods)) {
                return;
            }
            shulker.applyModsAndSync(next);
            vacuumEnabledFlag = next.vacuumEnabled() ? 1 : 0;
            nestingEnabledFlag = next.nestingEnabled() ? 1 : 0;
            broadcastChanges();
        }
    }

    public void lockChest(String code) {
        if (isClientSide()) {
            return;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (!lockHost.lockWith(code)) {
            serverPlayer.sendOverlayMessage(Component.translatable("message.portablemegachest.lock.need_code"));
            return;
        }
        hasPasscodeFlag = 1;
        serverPlayer.sendOverlayMessage(Component.translatable("message.portablemegachest.lock.locked_ok"));
        serverPlayer.closeContainer();
    }

    public void clearLock() {
        if (isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        lockHost.clearLock();
        hasPasscodeFlag = 0;
        serverPlayer.sendOverlayMessage(Component.translatable("message.portablemegachest.lock.cleared"));
        broadcastChanges();
    }

    public void setSearchQuery(String query) {
        this.searchQuery = ItemSearch.normalizeQuery(query);
        this.scrollRow = 0;
        clearScrollingCaches();
        // Only the server owns the filtered absolute map. The client handler is often empty
        // (PMEC / held PMSB / open payload), so rebuilding here would zero viewIndices and
        // hide every slot even after the server syncs matches into clientView.
        if (!isClientSide()) {
            rebuildView();
            broadcastChanges();
        }
    }

    /** Absolute handler index for a visible local slot, or -1 if past the end. */
    public int absoluteSlot(int localIndex) {
        int viewIndex = scrollRow * COLUMNS + localIndex;
        if (viewIndices == null) {
            return viewIndex < handler.size() ? viewIndex : -1;
        }
        return viewIndex < viewIndices.length ? viewIndices[viewIndex] : -1;
    }

    /** Whether a visible local slot is within the current (possibly filtered) view. */
    public boolean isLocalSlotActive(int localIndex) {
        int viewIndex = scrollRow * COLUMNS + localIndex;
        return viewIndex >= 0 && viewIndex < getViewSize();
    }

    public int getViewSize() {
        if (isClientSide()) {
            return viewSize;
        }
        return viewIndices == null ? handler.size() : viewIndices.length;
    }

    public ItemStack getAbsoluteStack(int absoluteIndex) {
        if (absoluteIndex < 0 || absoluteIndex >= handler.size()) {
            return ItemStack.EMPTY;
        }
        return ItemUtil.getStack(handler, absoluteIndex).copy();
    }

    public void setAbsoluteStack(int absoluteIndex, ItemStack stack) {
        if (absoluteIndex < 0 || absoluteIndex >= handler.size()) {
            return;
        }
        if (stack.isEmpty()) {
            handler.set(absoluteIndex, ItemResource.EMPTY, 0);
            return;
        }
        if (!handler.isValid(absoluteIndex, ItemResource.of(stack))) {
            return;
        }
        int max = Math.max(1, stack.getMaxStackSize());
        int put = Math.min(max, stack.getCount());
        handler.set(absoluteIndex, ItemResource.of(stack), put);
    }

    public boolean mayPlaceAbsolute(int absoluteIndex, ItemStack stack) {
        return absoluteIndex >= 0
                && absoluteIndex < handler.size()
                && handler.isValid(absoluteIndex, ItemResource.of(stack));
    }

    public int maxScrollRow() {
        int total = getViewSize();
        int rows = (int) Math.ceil(total / (double) COLUMNS);
        return Math.max(0, rows - VISIBLE_ROWS);
    }

    public void setScrollRow(int row) {
        int clamped = Math.max(0, Math.min(row, maxScrollRow()));
        if (clamped == scrollRow) {
            return;
        }
        this.scrollRow = clamped;
        clearScrollingCaches();
        broadcastChanges();
    }

    private void clearScrollingCaches() {
        for (Slot slot : slots) {
            if (slot instanceof ScrollingSlot scrolling) {
                scrolling.clearCache();
            }
        }
    }

    private void recountTotals() {
        int filled = 0;
        int items = 0;
        for (int i = 0; i < handler.size(); i++) {
            ItemStack stack = ItemUtil.getStack(handler, i);
            if (!stack.isEmpty()) {
                filled++;
                items += stack.getCount();
            }
        }
        this.filledSlots = filled;
        this.totalItems = items;
    }

    private void rebuildView() {
        if (searchQuery.isEmpty()) {
            viewIndices = null;
            viewSize = handler.size();
            scrollRow = Math.min(scrollRow, maxScrollRow());
            return;
        }
        List<Integer> matches = new ArrayList<>();
        for (int i = 0; i < handler.size(); i++) {
            ItemStack stack = ItemUtil.getStack(handler, i);
            if (!stack.isEmpty() && ItemSearch.matches(stack, searchQuery)) {
                matches.add(i);
            }
        }
        viewIndices = matches.stream().mapToInt(Integer::intValue).toArray();
        viewSize = viewIndices.length;
        scrollRow = Math.min(scrollRow, maxScrollRow());
    }

    @Override
    public void broadcastChanges() {
        if (!isClientSide()) {
            rebuildView();
            recountTotals();
        }
        super.broadcastChanges();
    }

    public void sortInventory() {
        int size = handler.size();
        List<ItemStack> stacks = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            ItemStack stack = ItemUtil.getStack(handler, i);
            if (!stack.isEmpty()) {
                stacks.add(stack.copy());
            }
            handler.set(i, ItemResource.EMPTY, 0);
        }

        Map<String, ItemStack> merged = new LinkedHashMap<>();
        for (ItemStack stack : stacks) {
            String key = stack.typeHolder().getRegisteredName() + "|" + stack.getComponentsPatch().toString();
            ItemStack existing = merged.get(key);
            if (existing == null) {
                merged.put(key, stack);
            } else if (ItemStack.isSameItemSameComponents(existing, stack)) {
                existing.grow(stack.getCount());
            } else {
                merged.put(key + "#" + merged.size(), stack);
            }
        }

        List<ItemStack> finalStacks = new ArrayList<>();
        for (ItemStack stack : merged.values()) {
            int max = Math.max(1, stack.getMaxStackSize());
            int remaining = stack.getCount();
            ItemResource resource = ItemResource.of(stack);
            while (remaining > 0) {
                int put = Math.min(max, remaining);
                finalStacks.add(resource.toStack(put));
                remaining -= put;
            }
        }

        finalStacks.sort(Comparator.comparing((ItemStack s) -> s.typeHolder().getRegisteredName())
                .thenComparing(ItemStack::getCount, Comparator.reverseOrder()));

        for (int i = 0; i < finalStacks.size() && i < size; i++) {
            ItemStack stack = finalStacks.get(i);
            handler.set(i, ItemResource.of(stack), stack.getCount());
        }
        rebuildView();
        lockHost.markStorageChanged();
        broadcastChanges();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide()) {
            if (heldHost != null) {
                heldHost.writeContents(handler);
            }
            var sound = switch (closeSound) {
                case ENDER -> SoundEvents.ENDER_CHEST_CLOSE;
                case SHULKER -> SoundEvents.SHULKER_BOX_CLOSE;
                case CHEST -> SoundEvents.CHEST_CLOSE;
            };
            if (heldHost != null) {
                player.level().playSound(
                        null,
                        player.blockPosition(),
                        sound,
                        SoundSource.PLAYERS,
                        0.5F,
                        player.getRandom().nextFloat() * 0.1F + 0.9F);
            } else if (lockHost instanceof MegaLidHost lidHost) {
                // Close sound plays from the lid tracker once the last viewer leaves.
                lidHost.stopOpen(player);
            } else {
                access.execute((level, pos) -> level.playSound(
                        null,
                        pos,
                        sound,
                        SoundSource.BLOCKS,
                        0.5F,
                        player.getRandom().nextFloat() * 0.1F + 0.9F));
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        if (heldHost != null) {
            return heldHost.stillHolding() && heldHost.stack().getItem() == ModRegistries.MEGA_SHULKER_BOX_ITEM.get();
        }
        return stillValid(access, player, validBlock);
    }

    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput containerInput, Player player) {
        if (tryPlaceCarriedIntoChest(slotIndex, buttonNum, containerInput)) {
            return;
        }
        super.clicked(slotIndex, buttonNum, containerInput, player);
    }

    /**
     * Left/right click with a stack on the cursor over an active visible cell:
     * <ul>
     *   <li>empty cell: the carried stack goes into that exact cell (left = all, right = one);</li>
     *   <li>occupied cell: the carried stack is inserted into the chest (matching stack in that
     *       cell first, then any matching stack, then the first empty cell) and never swaps.</li>
     * </ul>
     * Empty cursor pickups and drags are left to vanilla. The client only consumes the click;
     * the server performs the change and syncs it back.
     */
    private boolean tryPlaceCarriedIntoChest(int slotIndex, int buttonNum, ContainerInput containerInput) {
        if (containerInput != ContainerInput.PICKUP || (buttonNum != 0 && buttonNum != 1)) {
            return false;
        }
        if (slotIndex < 0 || slotIndex >= VISIBLE_SLOTS) {
            return false;
        }
        if (!(slots.get(slotIndex) instanceof ScrollingSlot scrolling) || !scrolling.isActive()) {
            return false;
        }
        ItemStack carried = getCarried();
        if (carried.isEmpty()) {
            return false;
        }
        if (isClientSide()) {
            return true;
        }
        int absolute = absoluteSlot(slotIndex);
        if (absolute < 0) {
            return true;
        }
        int amount = buttonNum == 0 ? carried.getCount() : 1;
        ItemStack moving = carried.copyWithCount(amount);
        int placed;
        if (getAbsoluteStack(absolute).isEmpty()) {
            if (!mayPlaceAbsolute(absolute, moving)) {
                return true;
            }
            placed = Math.min(amount, Math.max(1, moving.getMaxStackSize()));
            setAbsoluteStack(absolute, moving.copyWithCount(placed));
        } else {
            moveItemStackIntoChest(moving, absolute);
            placed = amount - moving.getCount();
        }
        if (placed <= 0) {
            return true;
        }
        ItemStack remaining = carried.copy();
        remaining.shrink(placed);
        setCarried(remaining.isEmpty() ? ItemStack.EMPTY : remaining);
        lockHost.markStorageChanged();
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        result = stack.copy();

        int chestSlots = VISIBLE_SLOTS;
        int playerStart = chestSlots;
        int playerEnd = slots.size();

        if (index < chestSlots) {
            if (!moveItemStackTo(stack, playerStart, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!moveItemStackIntoChest(stack, -1)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return result;
    }

    /**
     * Inserts into the chest like shift-click: first the cell at {@code preferred} (if it holds
     * the same item), then every other matching stack, then the first empty cell. Pass
     * {@code -1} for no preferred cell. Shrinks {@code stack} by whatever fits.
     */
    private boolean moveItemStackIntoChest(ItemStack stack, int preferred) {
        int original = stack.getCount();
        if (preferred >= 0 && preferred < handler.size()) {
            placeIntoCell(preferred, stack, true);
        }
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < handler.size(); i++) {
                if (stack.isEmpty()) {
                    return true;
                }
                placeIntoCell(i, stack, pass == 0);
            }
        }
        return stack.getCount() < original;
    }

    /** Merges into cell {@code i} when {@code matchingOnly}, otherwise fills it only if empty. */
    private void placeIntoCell(int i, ItemStack stack, boolean matchingOnly) {
        ItemStack existing = ItemUtil.getStack(handler, i);
        if (matchingOnly) {
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, stack)) {
                return;
            }
        } else if (!existing.isEmpty()) {
            return;
        }
        if (!handler.isValid(i, ItemResource.of(stack))) {
            return;
        }
        int max = Math.min(stack.getMaxStackSize(), (int) handler.getCapacityAsLong(i, ItemResource.of(stack)));
        int canPlace = max - existing.getCount();
        if (canPlace <= 0) {
            return;
        }
        int move = Math.min(canPlace, stack.getCount());
        ItemStack placed = existing.isEmpty()
                ? stack.copyWithCount(move)
                : existing.copyWithCount(existing.getCount() + move);
        handler.set(i, ItemResource.of(placed), placed.getCount());
        stack.shrink(move);
    }
}
