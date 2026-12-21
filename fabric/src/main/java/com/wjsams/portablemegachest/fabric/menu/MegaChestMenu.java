package com.wjsams.portablemegachest.fabric.menu;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.wjsams.portablemegachest.block.MegaLidHost;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.menu.MegaLockMenu;
import com.wjsams.portablemegachest.component.MegaShulkerMods;
import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.fabric.blockentity.MegaChestBlockEntity;
import com.wjsams.portablemegachest.fabric.blockentity.MegaEnderChestBlockEntity;
import com.wjsams.portablemegachest.fabric.blockentity.MegaShulkerBoxBlockEntity;
import com.wjsams.portablemegachest.fabric.inventory.ContainerMegaInventory;
import com.wjsams.portablemegachest.fabric.item.MegaShulkerBoxItem;
import com.wjsams.portablemegachest.fabric.storage.MegaEnderInventories;
import com.wjsams.portablemegachest.inventory.MegaInventory;
import com.wjsams.portablemegachest.menu.MegaLockHost;
import com.wjsams.portablemegachest.util.ItemSearch;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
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
import org.jspecify.annotations.Nullable;

public class MegaChestMenu extends AbstractContainerMenu implements MegaLockMenu {
    public static final int COLUMNS = 9;
    public static final int VISIBLE_ROWS = 6;
    public static final int VISIBLE_SLOTS = COLUMNS * VISIBLE_ROWS;
    public static final int COUNT_ROW_HEIGHT = 14;
    public static final int CHEST_SLOT_Y = 18 + COUNT_ROW_HEIGHT;
    public static final int LOCK_ROW_HEIGHT = 18;
    public static final int LOCK_STRIP_Y = CHEST_SLOT_Y + VISIBLE_ROWS * 18;
    public static final int INV_LABEL_GAP = 14;
    public static final int PLAYER_INV_Y = LOCK_STRIP_Y + LOCK_ROW_HEIGHT + INV_LABEL_GAP;
    public static final int VANILLA_GUI_HEIGHT = 222;
    public static final int IMAGE_HEIGHT = VANILLA_GUI_HEIGHT + COUNT_ROW_HEIGHT + LOCK_ROW_HEIGHT;
    public static final int BUTTON_TOGGLE_VACUUM = 0;
    public static final int BUTTON_TOGGLE_NESTING = 1;

    public record OpenData(BlockPos pos, int savedSlots, boolean hasPasscode,
                           int kind, int heldSlot,
                           boolean vacuum, boolean nesting,
                           boolean vacuumEnabled, boolean nestingEnabled) {
        public static final int KIND_CHEST = 0;
        public static final int KIND_ENDER = 1;
        public static final int KIND_PLACED_SHULKER = 2;
        public static final int KIND_HELD_SHULKER = 3;

        public OpenData(BlockPos pos, int savedSlots, boolean hasPasscode) {
            this(pos, savedSlots, hasPasscode, KIND_CHEST, -1, false, false, false, false);
        }

        public static OpenData ender(BlockPos pos, int savedSlots, boolean hasPasscode) {
            return new OpenData(pos, savedSlots, hasPasscode, KIND_ENDER, -1, false, false, false, false);
        }

        public static OpenData placedShulker(BlockPos pos, int savedSlots, boolean hasPasscode,
                boolean vac, boolean nest, boolean vacEnabled, boolean nestEnabled) {
            return new OpenData(pos, savedSlots, hasPasscode, KIND_PLACED_SHULKER, -1,
                    vac, nest, vacEnabled, nestEnabled);
        }

        public static OpenData heldShulker(BlockPos pos, int savedSlots, boolean hasPasscode, int slot,
                boolean vac, boolean nest, boolean vacEnabled, boolean nestEnabled) {
            return new OpenData(pos, savedSlots, hasPasscode, KIND_HELD_SHULKER, slot,
                    vac, nest, vacEnabled, nestEnabled);
        }

        public static final StreamCodec<ByteBuf, OpenData> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public OpenData decode(ByteBuf buf) {
                BlockPos p = BlockPos.STREAM_CODEC.decode(buf);
                int s = ByteBufCodecs.VAR_INT.decode(buf);
                boolean hp = ByteBufCodecs.BOOL.decode(buf);
                int k = ByteBufCodecs.VAR_INT.decode(buf);
                int hs = ByteBufCodecs.VAR_INT.decode(buf);
                boolean v = ByteBufCodecs.BOOL.decode(buf);
                boolean n = ByteBufCodecs.BOOL.decode(buf);
                boolean ve = ByteBufCodecs.BOOL.decode(buf);
                boolean ne = ByteBufCodecs.BOOL.decode(buf);
                return new OpenData(p, s, hp, k, hs, v, n, ve, ne);
            }

            @Override
            public void encode(ByteBuf buf, OpenData d) {
                BlockPos.STREAM_CODEC.encode(buf, d.pos);
                ByteBufCodecs.VAR_INT.encode(buf, d.savedSlots);
                ByteBufCodecs.BOOL.encode(buf, d.hasPasscode);
                ByteBufCodecs.VAR_INT.encode(buf, d.kind);
                ByteBufCodecs.VAR_INT.encode(buf, d.heldSlot);
                ByteBufCodecs.BOOL.encode(buf, d.vacuum);
                ByteBufCodecs.BOOL.encode(buf, d.nesting);
                ByteBufCodecs.BOOL.encode(buf, d.vacuumEnabled);
                ByteBufCodecs.BOOL.encode(buf, d.nestingEnabled);
            }
        };
    }

    private final Container container;
    private final MegaInventory megaInventory;
    private final ContainerLevelAccess access;
    private final MegaLockHost lockHost;
    private final Block validBlock;
    private final CloseSound closeSound;
    private final @Nullable HeldMegaShulkerHost heldHost;
    private final Player player;
    private int scrollRow;
    private String searchQuery = "";
    private int[] viewIndices;
    private int viewSize;
    private final ItemStack[] clientView = new ItemStack[VISIBLE_SLOTS];
    private int filledSlots;
    private int totalItems;
    private int hasPasscodeFlag;
    private boolean vacuumUpgrade;
    private boolean nestingUpgrade;
    private int vacuumEnabledFlag = 1;
    private int nestingEnabledFlag = 1;

    private enum CloseSound { CHEST, ENDER, SHULKER }

    public MegaChestMenu(int containerId, Inventory playerInv, MegaChestBlockEntity blockEntity) {
        this(containerId, playerInv, blockEntity.getContainer(), blockEntity.getMegaInventory(),
                blockEntity, ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos()),
                ModRegistries.MEGA_CHEST, CloseSound.CHEST, null);
    }

    public MegaChestMenu(int containerId, Inventory playerInv, MegaShulkerBoxBlockEntity blockEntity) {
        this(containerId, playerInv, blockEntity.getContainer(), blockEntity.getMegaInventory(),
                blockEntity, ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos()),
                ModRegistries.MEGA_SHULKER_BOX, CloseSound.SHULKER, null);
    }

    public MegaChestMenu(int containerId, Inventory playerInv, Container container, MegaInventory megaInventory,
                           MegaLockHost lockHost, ContainerLevelAccess access, Block validBlock) {
        this(containerId, playerInv, container, megaInventory, lockHost, access, validBlock,
                validBlock == ModRegistries.MEGA_ENDER_CHEST ? CloseSound.ENDER
                : validBlock == ModRegistries.MEGA_SHULKER_BOX ? CloseSound.SHULKER
                : CloseSound.CHEST, null);
    }

    public static MegaChestMenu forHeldShulker(int containerId, Inventory playerInv,
            SimpleContainer handler, HeldMegaShulkerHost host) {
        return new MegaChestMenu(containerId, playerInv, handler, new ContainerMegaInventory(handler),
                host, ContainerLevelAccess.NULL, ModRegistries.MEGA_SHULKER_BOX, CloseSound.SHULKER, host);
    }

    private MegaChestMenu(int containerId, Inventory playerInv, Container container, MegaInventory megaInventory,
                           MegaLockHost lockHost, ContainerLevelAccess access, Block validBlock,
                           CloseSound closeSound, @Nullable HeldMegaShulkerHost heldHost) {
        super(ModRegistries.MEGA_CHEST_MENU, containerId);
        this.container = container;
        this.megaInventory = megaInventory;
        this.lockHost = lockHost;
        this.player = playerInv.player;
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
            @Override public int get() { return scrollRow; }
            @Override public void set(int v) { scrollRow = Math.max(0, Math.min(v, maxScrollRow())); clearScrollingCaches(); }
        });
        addDataSlot(new DataSlot() {
            @Override public int get() { return filledSlots; }
            @Override public void set(int v) { filledSlots = Math.max(0, v); }
        });
        addDataSlot(new DataSlot() {
            @Override public int get() { return totalItems; }
            @Override public void set(int v) { totalItems = Math.max(0, v); }
        });
        addDataSlot(new DataSlot() {
            @Override public int get() { return lockHost.hasPasscode() ? 1 : 0; }
            @Override public void set(int v) { hasPasscodeFlag = v != 0 ? 1 : 0; }
        });
        addDataSlot(new DataSlot() {
            @Override public int get() { return viewSize; }
            @Override public void set(int v) { viewSize = Math.max(0, v); clearScrollingCaches(); }
        });
        addDataSlot(new DataSlot() {
            @Override public int get() { return vacuumEnabledFlag; }
            @Override public void set(int v) { vacuumEnabledFlag = v != 0 ? 1 : 0; }
        });
        addDataSlot(new DataSlot() {
            @Override public int get() { return nestingEnabledFlag; }
            @Override public void set(int v) { nestingEnabledFlag = v != 0 ? 1 : 0; }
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

    public static MegaChestMenu fromNetwork(int containerId, Inventory playerInv, OpenData data) {
        return switch (data.kind()) {
            case OpenData.KIND_HELD_SHULKER -> {
                int slots = data.savedSlots() > 0 ? data.savedSlots() : 27;
                SimpleContainer clientContainer = new SimpleContainer(slots);
                MegaInventory inv = new ContainerMegaInventory(clientContainer);
                MegaLockHost host = HeldMegaShulkerHost.clientHost(data.hasPasscode());
                MegaChestMenu menu = new MegaChestMenu(containerId, playerInv, clientContainer, inv, host,
                        ContainerLevelAccess.NULL, ModRegistries.MEGA_SHULKER_BOX, CloseSound.SHULKER, null);
                menu.applyUpgradeFlags(data.vacuum(), data.nesting(), data.vacuumEnabled(), data.nestingEnabled());
                yield menu;
            }
            case OpenData.KIND_PLACED_SHULKER -> {
                BlockPos pos = data.pos();
                BlockEntity be = playerInv.player.level().getBlockEntity(pos);
                if (be instanceof MegaShulkerBoxBlockEntity shulker) {
                    if (data.savedSlots() > 0) shulker.ensureSlotCount(data.savedSlots());
                    if (data.hasPasscode() && !shulker.hasPasscode()) {
                        shulker.applyLock(new MegaLock("?", false));
                    }
                    MegaChestMenu menu = new MegaChestMenu(containerId, playerInv, shulker);
                    menu.applyUpgradeFlags(data.vacuum(), data.nesting(), data.vacuumEnabled(), data.nestingEnabled());
                    yield menu;
                }
                SimpleContainer cc = new SimpleContainer(data.savedSlots() > 0 ? data.savedSlots() : 27);
                MegaInventory inv = new ContainerMegaInventory(cc);
                MegaLockHost host = HeldMegaShulkerHost.clientHost(data.hasPasscode());
                MegaChestMenu menu = new MegaChestMenu(containerId, playerInv, cc, inv, host,
                        ContainerLevelAccess.create(playerInv.player.level(), pos),
                        ModRegistries.MEGA_SHULKER_BOX, CloseSound.SHULKER, null);
                menu.applyUpgradeFlags(data.vacuum(), data.nesting(), data.vacuumEnabled(), data.nestingEnabled());
                yield menu;
            }
            case OpenData.KIND_ENDER -> {
                BlockPos pos = data.pos();
                int slots = data.savedSlots() > 0 ? data.savedSlots() : MegaEnderInventories.slotCount();
                SimpleContainer clientContainer = new SimpleContainer(slots);
                MegaInventory inv = new ContainerMegaInventory(clientContainer);
                BlockEntity be = playerInv.player.level().getBlockEntity(pos);
                MegaLockHost lockHost;
                if (be instanceof MegaEnderChestBlockEntity ender) {
                    if (data.hasPasscode() && !ender.hasPasscode()) {
                        ender.applyLock(new MegaLock("?", false));
                    }
                    lockHost = ender;
                } else {
                    lockHost = HeldMegaShulkerHost.clientHost(data.hasPasscode());
                }
                yield new MegaChestMenu(containerId, playerInv, clientContainer, inv, lockHost,
                        ContainerLevelAccess.create(playerInv.player.level(), pos),
                        ModRegistries.MEGA_ENDER_CHEST, CloseSound.ENDER, null);
            }
            default -> {
                BlockPos pos = data.pos();
                BlockEntity be = playerInv.player.level().getBlockEntity(pos);
                if (be instanceof MegaChestBlockEntity mega) {
                    if (data.savedSlots() > 0) mega.ensureSlotCount(data.savedSlots());
                    if (data.hasPasscode() && !mega.hasPasscode()) {
                        mega.applyLock(new MegaLock("?", false));
                    }
                    yield new MegaChestMenu(containerId, playerInv, mega);
                }
                MegaChestBlockEntity dummy = new MegaChestBlockEntity(pos,
                        ModRegistries.MEGA_CHEST.defaultBlockState());
                yield new MegaChestMenu(containerId, playerInv, dummy);
            }
        };
    }

    private void applyUpgradeFlags(boolean vacuum, boolean nesting, boolean vacuumEnabled, boolean nestingEnabled) {
        this.vacuumUpgrade = vacuum;
        this.nestingUpgrade = nesting;
        this.vacuumEnabledFlag = vacuumEnabled ? 1 : 0;
        this.nestingEnabledFlag = nestingEnabled ? 1 : 0;
    }

    public boolean isClientSide() { return player.level().isClientSide(); }

    public ItemStack getClientView(int localIndex) {
        ItemStack s = clientView[localIndex];
        return s == null ? ItemStack.EMPTY : s;
    }
    public void setClientView(int localIndex, ItemStack stack) {
        clientView[localIndex] = stack.isEmpty() ? ItemStack.EMPTY : stack;
    }

    public int getScrollRow() { return scrollRow; }
    public int getFilledSlots() { return filledSlots; }
    public int getTotalItems() { return totalItems; }
    public int getSlotCapacity() { return megaInventory.size(); }
    public String getSearchQuery() { return searchQuery; }

    public boolean hasPasscode() {
        return isClientSide() ? hasPasscodeFlag != 0 : lockHost.hasPasscode();
    }

    public boolean hasVacuumUpgrade() { return vacuumUpgrade; }
    public boolean hasNestingUpgrade() { return nestingUpgrade; }
    public boolean isVacuumUpgradeEnabled() { return vacuumEnabledFlag != 0; }
    public boolean isNestingUpgradeEnabled() { return nestingEnabledFlag != 0; }

    public void setVacuumUpgradeEnabledLocal(boolean enabled) { vacuumEnabledFlag = enabled ? 1 : 0; }
    public void setNestingUpgradeEnabledLocal(boolean enabled) { nestingEnabledFlag = enabled ? 1 : 0; }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_TOGGLE_VACUUM) { toggleShulkerUpgrade(true); return true; }
        if (id == BUTTON_TOGGLE_NESTING) { toggleShulkerUpgrade(false); return true; }
        return false;
    }

    public void toggleShulkerUpgrade(boolean vacuumKind) {
        if (isClientSide()) return;
        boolean isShulker = heldHost != null || lockHost instanceof MegaShulkerBoxBlockEntity;
        if (!isShulker) return;
        if (vacuumKind ? !vacuumUpgrade : !nestingUpgrade) return;

        if (heldHost != null) {
            if (!heldHost.stillHolding()) return;
            ItemStack stack = heldHost.stack();
            MegaShulkerMods mods = MegaShulkerBoxItem.modsFrom(stack);
            MegaShulkerMods next = vacuumKind ? mods.toggleVacuumEnabled() : mods.toggleNestingEnabled();
            if (next.equals(mods)) return;
            stack.set(ModRegistries.MEGA_SHULKER_MODS, next);
            vacuumEnabledFlag = next.vacuumEnabled() ? 1 : 0;
            nestingEnabledFlag = next.nestingEnabled() ? 1 : 0;
            broadcastChanges();
            return;
        }

        if (lockHost instanceof MegaShulkerBoxBlockEntity shulker) {
            MegaShulkerMods mods = shulker.toMods();
            MegaShulkerMods next = vacuumKind ? mods.toggleVacuumEnabled() : mods.toggleNestingEnabled();
            if (next.equals(mods)) return;
            shulker.applyModsAndSync(next);
            vacuumEnabledFlag = next.vacuumEnabled() ? 1 : 0;
            nestingEnabledFlag = next.nestingEnabled() ? 1 : 0;
            broadcastChanges();
        }
    }

    public void lockChest(String code) {
        if (isClientSide()) return;
        if (!(player instanceof ServerPlayer sp)) return;
        if (!lockHost.lockWith(code)) {
            sp.sendOverlayMessage(Component.translatable("message.portablemegachest.lock.need_code"));
            return;
        }
        hasPasscodeFlag = 1;
        sp.sendOverlayMessage(Component.translatable("message.portablemegachest.lock.locked_ok"));
        sp.closeContainer();
    }

    public void clearLock() {
        if (isClientSide() || !(player instanceof ServerPlayer sp)) return;
        lockHost.clearLock();
        hasPasscodeFlag = 0;
        sp.sendOverlayMessage(Component.translatable("message.portablemegachest.lock.cleared"));
        broadcastChanges();
    }

    public void setSearchQuery(String query) {
        this.searchQuery = ItemSearch.normalizeQuery(query);
        this.scrollRow = 0;
        clearScrollingCaches();
        if (!isClientSide()) {
            rebuildView();
            broadcastChanges();
        }
    }

    public int absoluteSlot(int localIndex) {
        int viewIndex = scrollRow * COLUMNS + localIndex;
        if (viewIndices == null) {
            return viewIndex < megaInventory.size() ? viewIndex : -1;
        }
        return viewIndex < viewIndices.length ? viewIndices[viewIndex] : -1;
    }

    public boolean isLocalSlotActive(int localIndex) {
        int viewIndex = scrollRow * COLUMNS + localIndex;
        return viewIndex >= 0 && viewIndex < getViewSize();
    }

    public int getViewSize() {
        if (isClientSide()) return viewSize;
        return viewIndices == null ? megaInventory.size() : viewIndices.length;
    }

    public ItemStack getAbsoluteStack(int absoluteIndex) {
        if (absoluteIndex < 0 || absoluteIndex >= megaInventory.size()) return ItemStack.EMPTY;
        return megaInventory.getStack(absoluteIndex).copy();
    }

    public void setAbsoluteStack(int absoluteIndex, ItemStack stack) {
        if (absoluteIndex < 0 || absoluteIndex >= megaInventory.size()) return;
        if (stack.isEmpty()) {
            megaInventory.setStack(absoluteIndex, ItemStack.EMPTY);
            return;
        }
        if (!megaInventory.isValid(absoluteIndex, stack)) return;
        int max = Math.max(1, stack.getMaxStackSize());
        int put = Math.min(max, stack.getCount());
        megaInventory.setStack(absoluteIndex, stack.copyWithCount(put));
    }

    public boolean mayPlaceAbsolute(int absoluteIndex, ItemStack stack) {
        return absoluteIndex >= 0 && absoluteIndex < megaInventory.size()
                && megaInventory.isValid(absoluteIndex, stack);
    }

    public int maxScrollRow() {
        int total = getViewSize();
        int rows = (int) Math.ceil(total / (double) COLUMNS);
        return Math.max(0, rows - VISIBLE_ROWS);
    }

    public void setScrollRow(int row) {
        int clamped = Math.max(0, Math.min(row, maxScrollRow()));
        if (clamped == scrollRow) return;
        this.scrollRow = clamped;
        clearScrollingCaches();
        broadcastChanges();
    }

    private void clearScrollingCaches() {
        for (Slot slot : slots) {
            if (slot instanceof ScrollingSlot s) s.clearCache();
        }
    }

    private void recountTotals() {
        int filled = 0, items = 0;
        for (int i = 0; i < megaInventory.size(); i++) {
            ItemStack s = megaInventory.getStack(i);
            if (!s.isEmpty()) {
                filled++;
                items += s.getCount();
            }
        }
        this.filledSlots = filled;
        this.totalItems = items;
    }

    private void rebuildView() {
        if (searchQuery.isEmpty()) {
            viewIndices = null;
            viewSize = megaInventory.size();
            scrollRow = Math.min(scrollRow, maxScrollRow());
            return;
        }
        List<Integer> matches = new ArrayList<>();
        for (int i = 0; i < megaInventory.size(); i++) {
            ItemStack s = megaInventory.getStack(i);
            if (!s.isEmpty() && ItemSearch.matches(s, searchQuery)) {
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
        int size = megaInventory.size();
        List<ItemStack> stacks = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            ItemStack s = megaInventory.getStack(i);
            if (!s.isEmpty()) stacks.add(s.copy());
            megaInventory.setStack(i, ItemStack.EMPTY);
        }
        Map<String, ItemStack> merged = new LinkedHashMap<>();
        for (ItemStack s : stacks) {
            String key = s.typeHolder().getRegisteredName() + "|" + s.getComponentsPatch().toString();
            ItemStack existing = merged.get(key);
            if (existing == null) {
                merged.put(key, s);
            } else if (ItemStack.isSameItemSameComponents(existing, s)) {
                existing.grow(s.getCount());
            } else {
                merged.put(key + "#" + merged.size(), s);
            }
        }
        List<ItemStack> finalStacks = new ArrayList<>();
        for (ItemStack s : merged.values()) {
            int max = Math.max(1, s.getMaxStackSize());
            int remaining = s.getCount();
            while (remaining > 0) {
                int put = Math.min(max, remaining);
                finalStacks.add(s.copyWithCount(put));
                remaining -= put;
            }
        }
        finalStacks.sort(Comparator.comparing((ItemStack s) -> s.typeHolder().getRegisteredName())
                .thenComparing(ItemStack::getCount, Comparator.reverseOrder()));
        for (int i = 0; i < finalStacks.size() && i < size; i++) {
            megaInventory.setStack(i, finalStacks.get(i));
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
                heldHost.writeContents((SimpleContainer) container);
            }
            var sound = switch (closeSound) {
                case ENDER -> SoundEvents.ENDER_CHEST_CLOSE;
                case SHULKER -> SoundEvents.SHULKER_BOX_CLOSE;
                case CHEST -> SoundEvents.CHEST_CLOSE;
            };
            if (heldHost != null) {
                player.level().playSound(null, player.blockPosition(), sound,
                        SoundSource.PLAYERS, 0.5F, player.getRandom().nextFloat() * 0.1F + 0.9F);
            } else if (lockHost instanceof MegaLidHost lidHost) {
                // Close sound plays from the lid tracker once the last viewer leaves.
                lidHost.stopOpen(player);
            } else {
                access.execute((level, pos) -> level.playSound(null, pos, sound,
                        SoundSource.BLOCKS, 0.5F, player.getRandom().nextFloat() * 0.1F + 0.9F));
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        if (heldHost != null) {
            return heldHost.stillHolding() && heldHost.stack().getItem() == ModRegistries.MEGA_SHULKER_BOX_ITEM;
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
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        result = stack.copy();
        int chestSlots = VISIBLE_SLOTS;
        int playerStart = chestSlots;
        int playerEnd = slots.size();
        if (index < chestSlots) {
            if (!moveItemStackTo(stack, playerStart, playerEnd, true)) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackIntoChest(stack, -1)) return ItemStack.EMPTY;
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
        if (preferred >= 0 && preferred < megaInventory.size()) {
            placeIntoCell(preferred, stack, true);
        }
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < megaInventory.size(); i++) {
                if (stack.isEmpty()) return true;
                placeIntoCell(i, stack, pass == 0);
            }
        }
        return stack.getCount() < original;
    }

    /** Merges into cell {@code i} when {@code matchingOnly}, otherwise fills it only if empty. */
    private void placeIntoCell(int i, ItemStack stack, boolean matchingOnly) {
        ItemStack existing = megaInventory.getStack(i);
        if (matchingOnly) {
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, stack)) return;
        } else if (!existing.isEmpty()) {
            return;
        }
        if (!megaInventory.isValid(i, stack)) return;
        int canPlace = stack.getMaxStackSize() - existing.getCount();
        if (canPlace <= 0) return;
        int move = Math.min(canPlace, stack.getCount());
        ItemStack placed = existing.isEmpty()
                ? stack.copyWithCount(move)
                : existing.copyWithCount(existing.getCount() + move);
        megaInventory.setStack(i, placed);
        stack.shrink(move);
    }
}
