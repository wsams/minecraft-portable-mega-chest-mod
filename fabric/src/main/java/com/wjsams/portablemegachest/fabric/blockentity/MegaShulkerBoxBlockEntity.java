package com.wjsams.portablemegachest.fabric.blockentity;

import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaLidAnimation;
import com.wjsams.portablemegachest.block.MegaLidHost;
import com.wjsams.portablemegachest.block.MegaLidTracker;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.component.MegaShulkerMods;
import com.wjsams.portablemegachest.component.MegaTrimColor;
import com.wjsams.portablemegachest.config.MegaChestConfig;
import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.fabric.block.MegaShulkerBoxBlock;
import com.wjsams.portablemegachest.fabric.inventory.ContainerMegaInventory;
import com.wjsams.portablemegachest.fabric.inventory.MegaContainerSerialization;
import com.wjsams.portablemegachest.fabric.item.MegaShulkerBoxItem;
import com.wjsams.portablemegachest.fabric.menu.MegaChestMenu;
import com.wjsams.portablemegachest.inventory.MegaInventory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.CommonColors;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public class MegaShulkerBoxBlockEntity extends BlockEntity implements MenuProvider, MegaStorageBlockEntity, MegaLidHost {
    private final MegaLidTracker lidTracker = new MegaLidTracker(
            this, MegaLidAnimation.Style.SHULKER, SoundEvents.SHULKER_BOX_OPEN, SoundEvents.SHULKER_BOX_CLOSE,
            player -> player.containerMenu instanceof MegaChestMenu menu && menu.isHostedBy(this));
    private SimpleContainer inventory;
    private int slotCount;
    private int shellColor = -1;
    private int trimColor = -1;
    private String passcode = "";
    private boolean locked;
    private boolean vacuum;
    private boolean nesting;
    private boolean vacuumEnabled = true;
    private boolean nestingEnabled = true;
    private int contentRevision;

    public MegaShulkerBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.MEGA_SHULKER_BOX_BE, pos, state);
        this.slotCount = MegaChestConfig.slotsFor(state.getValue(MegaShulkerBoxBlock.TIER));
        this.inventory = createInventory(this.slotCount);
    }

    private SimpleContainer createInventory(int size) {
        return new SimpleContainer(size) {
            @Override
            public void setChanged() {
                super.setChanged();
                contentRevision++;
                MegaShulkerBoxBlockEntity.this.setChanged();
            }

            @Override
            public boolean canPlaceItem(int index, ItemStack stack) {
                if (stack.isEmpty()) return true;
                if (stack.is(ModRegistries.MEGA_SHULKER_BOX_ITEM) || stack.is(ModRegistries.MEGA_ENDER_CHEST_ITEM)
                        || stack.is(ModRegistries.MEGA_WRENCH_ITEM)) {
                    return false;
                }
                if (stack.is(ModRegistries.MEGA_CHEST_ITEM)) {
                    return nesting && nestingEnabled;
                }
                return true;
            }
        };
    }

    @Override
    public MegaLidTracker lidTracker() {
        return lidTracker;
    }

    public static void lidAnimateTick(Level level, BlockPos pos, BlockState state, MegaShulkerBoxBlockEntity be) {
        be.lidTracker.lid().tick();
    }

    @Override
    public boolean triggerEvent(int id, int data) {
        return lidTracker.triggerEvent(id, data) || super.triggerEvent(id, data);
    }

    @Override
    public void markStorageChanged() { setChanged(); }

    @Override
    public Container getContainer() { return inventory; }

    @Override
    public MegaInventory getMegaInventory() { return new ContainerMegaInventory(inventory); }

    @Override
    public int getSlotCount() { return slotCount; }

    @Override
    public int contentRevision() { return contentRevision; }

    @Override
    public boolean isLocked() { return locked && hasPasscode(); }

    @Override
    public boolean hasPasscode() { return !passcode.isEmpty(); }

    public boolean matchesPasscode(String attempt) {
        return hasPasscode() && passcode.equals(MegaLock.normalize(attempt));
    }

    public void unlock() {
        if (locked) { locked = false; setChangedAndSync(); }
    }

    @Override
    public boolean lockWith(String newCode) {
        String normalized = MegaLock.normalize(newCode);
        if (!normalized.isEmpty()) passcode = normalized;
        if (!hasPasscode()) return false;
        locked = true;
        setChangedAndSync();
        return true;
    }

    @Override
    public void clearLock() {
        passcode = "";
        locked = false;
        setChangedAndSync();
    }

    public MegaLock toLock() { return new MegaLock(passcode, locked); }

    public void applyLock(MegaLock lock) {
        MegaLock value = lock == null ? MegaLock.EMPTY : lock;
        passcode = MegaLock.normalize(value.passcode());
        locked = value.locked() && !passcode.isEmpty();
    }

    public MegaShulkerMods toMods() { return new MegaShulkerMods(vacuum, nesting, vacuumEnabled, nestingEnabled); }

    public void applyMods(MegaShulkerMods mods) {
        MegaShulkerMods value = mods == null ? MegaShulkerMods.NONE : mods;
        vacuum = value.vacuum();
        nesting = value.nesting();
        vacuumEnabled = value.vacuumEnabled();
        nestingEnabled = value.nestingEnabled();
    }

    public boolean hasVacuum() { return vacuum; }
    public boolean hasNesting() { return nesting; }
    public boolean isVacuumEnabled() { return vacuumEnabled; }
    public boolean isNestingEnabled() { return nestingEnabled; }

    public void applyModsAndSync(MegaShulkerMods mods) {
        applyMods(mods);
        setChangedAndSync();
    }

    public MegaChestTier getTier() {
        return getBlockState().getValue(MegaShulkerBoxBlock.TIER);
    }

    public boolean hasShellColor() { return shellColor >= 0; }
    public boolean hasTrimColor() { return trimColor >= 0; }

    public int getShellTintColor() {
        return hasShellColor() ? ARGB.opaque(shellColor) : ARGB.opaque(CommonColors.TEXTURE_TINT_COLORS.pick(DyeColor.PURPLE));
    }

    public int getTrimTintColor() {
        return hasTrimColor() ? ARGB.opaque(trimColor) : getTier().defaultColor();
    }

    public MegaContents toContents() {
        return MegaContents.fromInventory(getMegaInventory());
    }

    public void loadFromItem(ItemStack stack) {
        MegaContents contents = stack.getOrDefault(ModRegistries.MEGA_CONTENTS, MegaContents.EMPTY);
        if (contents.size() > 0) {
            resize(contents.size());
            contents.applyTo(getMegaInventory());
        } else {
            MegaChestTier tier = MegaShulkerBoxItem.tierFromStack(stack);
            resize(MegaChestConfig.slotsFor(tier));
        }
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        shellColor = dyed != null ? dyed.rgb() : -1;
        MegaTrimColor trim = stack.get(ModRegistries.MEGA_TRIM_COLOR);
        trimColor = trim != null ? trim.rgb() : -1;
        applyLock(stack.getOrDefault(ModRegistries.MEGA_LOCK, MegaLock.EMPTY));
        applyMods(stack.getOrDefault(ModRegistries.MEGA_SHULKER_MODS, MegaShulkerMods.NONE));
        setChangedAndSync();
    }

    public void writeToItem(ItemStack stack) {
        stack.set(ModRegistries.MEGA_CONTENTS, toContents());
        if (hasPasscode() || locked) {
            stack.set(ModRegistries.MEGA_LOCK, toLock());
        } else {
            stack.remove(ModRegistries.MEGA_LOCK);
        }
        if (hasShellColor()) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(shellColor));
        } else {
            stack.remove(DataComponents.DYED_COLOR);
        }
        if (hasTrimColor()) {
            stack.set(ModRegistries.MEGA_TRIM_COLOR, new MegaTrimColor(trimColor));
        } else {
            stack.remove(ModRegistries.MEGA_TRIM_COLOR);
        }
        MegaShulkerMods mods = toMods();
        if (mods.hasAny()) {
            stack.set(ModRegistries.MEGA_SHULKER_MODS, mods);
        } else {
            stack.remove(ModRegistries.MEGA_SHULKER_MODS);
        }
    }

    public void ensureSlotCount(int slots) {
        if (slots > 0 && slots != slotCount) resize(slots);
    }

    private void resize(int newSize) {
        if (newSize == slotCount && inventory != null) return;
        SimpleContainer old = inventory;
        int oldSize = old == null ? 0 : old.getContainerSize();
        slotCount = Math.max(27, newSize);
        inventory = createInventory(slotCount);
        if (old != null) {
            int copy = Math.min(oldSize, slotCount);
            for (int i = 0; i < copy; i++) {
                ItemStack s = old.getItem(i);
                if (!s.isEmpty()) inventory.setItem(i, s.copy());
            }
        }
    }

    private void setChangedAndSync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("SlotCount", slotCount);
        output.putInt("ShellColor", shellColor);
        output.putInt("TrimColor", trimColor);
        output.putString("Passcode", passcode);
        output.putBoolean("Locked", locked);
        output.putBoolean("Vacuum", vacuum);
        output.putBoolean("Nesting", nesting);
        output.putBoolean("VacuumEnabled", vacuumEnabled);
        output.putBoolean("NestingEnabled", nestingEnabled);
        MegaContainerSerialization.saveAllItems(output, inventory.getItems());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int saved = input.getIntOr("SlotCount", MegaChestConfig.slotsFor(getTier()));
        resize(saved);
        shellColor = input.getIntOr("ShellColor", -1);
        trimColor = input.getIntOr("TrimColor", -1);
        passcode = MegaLock.normalize(input.getStringOr("Passcode", ""));
        locked = input.getBooleanOr("Locked", false) && !passcode.isEmpty();
        vacuum = input.getBooleanOr("Vacuum", false);
        nesting = input.getBooleanOr("Nesting", false);
        vacuumEnabled = input.getBooleanOr("VacuumEnabled", true);
        nestingEnabled = input.getBooleanOr("NestingEnabled", true);
        NonNullList<ItemStack> items = inventory.getItems();
        MegaContainerSerialization.loadAllItems(input, items);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("ShellColor", shellColor);
        tag.putInt("TrimColor", trimColor);
        tag.putInt("SlotCount", slotCount);
        tag.putBoolean("Locked", isLocked());
        tag.putBoolean("HasPasscode", hasPasscode());
        tag.putBoolean("Vacuum", vacuum);
        tag.putBoolean("Nesting", nesting);
        tag.putBoolean("VacuumEnabled", vacuumEnabled);
        tag.putBoolean("NestingEnabled", nestingEnabled);
        return tag;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(MegaShulkerBoxItem.translationKey(getTier()));
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new MegaChestMenu(containerId, playerInventory, this);
    }
}
