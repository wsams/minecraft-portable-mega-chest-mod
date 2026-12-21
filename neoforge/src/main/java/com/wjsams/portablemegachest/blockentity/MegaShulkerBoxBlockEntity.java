package com.wjsams.portablemegachest.blockentity;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaLidAnimation;
import com.wjsams.portablemegachest.block.MegaLidHost;
import com.wjsams.portablemegachest.block.MegaLidTracker;
import com.wjsams.portablemegachest.block.MegaShulkerBoxBlock;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.inventory.NeoForgeInventories;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.component.MegaShulkerMods;
import com.wjsams.portablemegachest.component.MegaTrimColor;
import com.wjsams.portablemegachest.config.ModConfig;
import com.wjsams.portablemegachest.item.MegaShulkerBoxItem;
import com.wjsams.portablemegachest.menu.MegaChestMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.CommonColors;
import net.minecraft.world.MenuProvider;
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
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jspecify.annotations.Nullable;

public class MegaShulkerBoxBlockEntity extends BlockEntity implements MenuProvider, MegaStorageBlockEntity, MegaLidHost {
    private final MegaLidTracker lidTracker = new MegaLidTracker(
            this, MegaLidAnimation.Style.SHULKER, SoundEvents.SHULKER_BOX_OPEN, SoundEvents.SHULKER_BOX_CLOSE,
            player -> player.containerMenu instanceof MegaChestMenu menu && menu.isHostedBy(this));
    private ItemStacksResourceHandler inventory;
    private int slotCount;
    private int shellColor = -1; // -1 = default purple
    private int trimColor = -1; // -1 = tier default
    private String passcode = "";
    private boolean locked;
    private boolean vacuum;
    private boolean nesting;
    private boolean vacuumEnabled = true;
    private boolean nestingEnabled = true;
    private int contentRevision;

    public MegaShulkerBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.MEGA_SHULKER_BOX_BE.get(), pos, state);
        this.slotCount = ModConfig.slotsFor(state.getValue(MegaShulkerBoxBlock.TIER));
        this.inventory = createInventory(this.slotCount);
    }

    private ItemStacksResourceHandler createInventory(int size) {
        return new ItemStacksResourceHandler(size) {
            @Override
            protected void onContentsChanged(int index, ItemStack previousStack) {
                contentRevision++;
                setChanged();
            }

            @Override
            public boolean isValid(int index, ItemResource resource) {
                if (resource.isEmpty()) {
                    return true;
                }
                if (resource.is(ModRegistries.MEGA_SHULKER_BOX_ITEM.get())
                        || resource.is(ModRegistries.MEGA_ENDER_CHEST_ITEM.get())
                        || resource.is(ModRegistries.MEGA_WRENCH_ITEM.get())) {
                    return false;
                }
                if (resource.is(ModRegistries.MEGA_CHEST_ITEM.get())) {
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
    public void markStorageChanged() {
        setChanged();
    }

    @Override
    public ItemStacksResourceHandler getInventory() {
        return inventory;
    }

    @Override
    public int getSlotCount() {
        return slotCount;
    }

    @Override
    public int contentRevision() {
        return contentRevision;
    }

    @Override
    public boolean isLocked() {
        return locked && hasPasscode();
    }

    @Override
    public boolean hasPasscode() {
        return !passcode.isEmpty();
    }

    public boolean matchesPasscode(String attempt) {
        return hasPasscode() && passcode.equals(MegaLock.normalize(attempt));
    }

    public void unlock() {
        if (locked) {
            locked = false;
            setChangedAndSync();
        }
    }

    @Override
    public boolean lockWith(String newCode) {
        String normalized = MegaLock.normalize(newCode);
        if (!normalized.isEmpty()) {
            passcode = normalized;
        }
        if (!hasPasscode()) {
            return false;
        }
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

    public MegaLock toLock() {
        return new MegaLock(passcode, locked);
    }

    public void applyLock(MegaLock lock) {
        MegaLock value = lock == null ? MegaLock.EMPTY : lock;
        passcode = MegaLock.normalize(value.passcode());
        locked = value.locked() && !passcode.isEmpty();
    }

    public MegaShulkerMods toMods() {
        return new MegaShulkerMods(vacuum, nesting, vacuumEnabled, nestingEnabled);
    }

    public void applyMods(MegaShulkerMods mods) {
        MegaShulkerMods value = mods == null ? MegaShulkerMods.NONE : mods;
        vacuum = value.vacuum();
        nesting = value.nesting();
        vacuumEnabled = value.vacuumEnabled();
        nestingEnabled = value.nestingEnabled();
    }

    public boolean hasVacuum() {
        return vacuum;
    }

    public boolean hasNesting() {
        return nesting;
    }

    public boolean isVacuumEnabled() {
        return vacuumEnabled;
    }

    public boolean isNestingEnabled() {
        return nestingEnabled;
    }

    /** Persist mod flags (including enable toggles) and sync to clients. */
    public void applyModsAndSync(MegaShulkerMods mods) {
        applyMods(mods);
        setChangedAndSync();
    }

    public MegaChestTier getTier() {
        return getBlockState().getValue(MegaShulkerBoxBlock.TIER);
    }

    public boolean hasShellColor() {
        return shellColor >= 0;
    }

    public boolean hasTrimColor() {
        return trimColor >= 0;
    }

    /** Shell tint (body). Default purple when undyed. */
    public int getShellTintColor() {
        return hasShellColor()
                ? ARGB.opaque(shellColor)
                : ARGB.opaque(CommonColors.TEXTURE_TINT_COLORS.pick(DyeColor.PURPLE));
    }

    /** Trim tint (metal/lock). Tier default when undyed. */
    public int getTrimTintColor() {
        return hasTrimColor() ? ARGB.opaque(trimColor) : getTier().defaultColor();
    }

    public MegaContents toContents() {
        return NeoForgeInventories.fromHandler(inventory);
    }

    public void loadFromItem(ItemStack stack) {
        MegaContents contents = stack.getOrDefault(ModRegistries.MEGA_CONTENTS.get(), MegaContents.EMPTY);
        if (contents.size() > 0) {
            resize(contents.size());
            NeoForgeInventories.applyTo(contents, inventory);
        } else {
            MegaChestTier tier = MegaShulkerBoxItem.tierFromStack(stack);
            resize(ModConfig.slotsFor(tier));
        }
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        shellColor = dyed != null ? dyed.rgb() : -1;
        MegaTrimColor trim = stack.get(ModRegistries.MEGA_TRIM_COLOR.get());
        trimColor = trim != null ? trim.rgb() : -1;
        applyLock(stack.getOrDefault(ModRegistries.MEGA_LOCK.get(), MegaLock.EMPTY));
        applyMods(stack.getOrDefault(ModRegistries.MEGA_SHULKER_MODS.get(), MegaShulkerMods.NONE));
        setChangedAndSync();
    }

    public void writeToItem(ItemStack stack) {
        stack.set(ModRegistries.MEGA_CONTENTS.get(), toContents());
        if (hasPasscode() || locked) {
            stack.set(ModRegistries.MEGA_LOCK.get(), toLock());
        } else {
            stack.remove(ModRegistries.MEGA_LOCK.get());
        }
        if (hasShellColor()) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(shellColor));
        } else {
            stack.remove(DataComponents.DYED_COLOR);
        }
        if (hasTrimColor()) {
            stack.set(ModRegistries.MEGA_TRIM_COLOR.get(), new MegaTrimColor(trimColor));
        } else {
            stack.remove(ModRegistries.MEGA_TRIM_COLOR.get());
        }
        MegaShulkerMods mods = toMods();
        if (mods.hasAny()) {
            stack.set(ModRegistries.MEGA_SHULKER_MODS.get(), mods);
        } else {
            stack.remove(ModRegistries.MEGA_SHULKER_MODS.get());
        }
    }

    public void ensureSlotCount(int slots) {
        if (slots > 0 && slots != slotCount) {
            resize(slots);
        }
    }

    private void resize(int newSize) {
        if (newSize == slotCount && inventory != null) {
            return;
        }
        ItemStacksResourceHandler old = inventory;
        int oldSize = old == null ? 0 : old.size();
        slotCount = Math.max(27, newSize);
        inventory = createInventory(slotCount);
        if (old != null) {
            int copy = Math.min(oldSize, slotCount);
            for (int i = 0; i < copy; i++) {
                ItemStack stack = ItemUtil.getStack(old, i);
                if (!stack.isEmpty()) {
                    inventory.set(i, ItemResource.of(stack), stack.getCount());
                }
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
        inventory.serialize(output.child("Inventory"));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int saved = input.getIntOr("SlotCount", ModConfig.slotsFor(getTier()));
        resize(saved);
        shellColor = input.getIntOr("ShellColor", -1);
        trimColor = input.getIntOr("TrimColor", -1);
        passcode = MegaLock.normalize(input.getStringOr("Passcode", ""));
        locked = input.getBooleanOr("Locked", false) && !passcode.isEmpty();
        vacuum = input.getBooleanOr("Vacuum", false);
        nesting = input.getBooleanOr("Nesting", false);
        vacuumEnabled = input.getBooleanOr("VacuumEnabled", true);
        nestingEnabled = input.getBooleanOr("NestingEnabled", true);
        inventory.deserialize(input.childOrEmpty("Inventory"));
        growToSlotCount();
    }

    /** NeoForge's deserialize swaps in the saved stack list as-is, so NBT with fewer entries would shrink the box. */
    private void growToSlotCount() {
        if (inventory.size() < slotCount) {
            int target = slotCount;
            slotCount = inventory.size();
            resize(target);
        }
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
    public void handleUpdateTag(ValueInput input) {
        shellColor = input.getIntOr("ShellColor", -1);
        trimColor = input.getIntOr("TrimColor", -1);
        ensureSlotCount(input.getIntOr("SlotCount", slotCount));
        locked = input.getBooleanOr("Locked", false);
        vacuum = input.getBooleanOr("Vacuum", false);
        nesting = input.getBooleanOr("Nesting", false);
        vacuumEnabled = input.getBooleanOr("VacuumEnabled", true);
        nestingEnabled = input.getBooleanOr("NestingEnabled", true);
        if (!input.getBooleanOr("HasPasscode", false)) {
            passcode = "";
            locked = false;
        } else if (passcode.isEmpty()) {
            passcode = "?";
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(MegaShulkerBoxItem.translationKey(getTier()));
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new MegaChestMenu(containerId, playerInventory, this);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(worldPosition);
        buf.writeVarInt(getSlotCount());
        buf.writeBoolean(hasPasscode());
        buf.writeBoolean(false); // not held
        buf.writeBoolean(hasVacuum());
        buf.writeBoolean(hasNesting());
        buf.writeBoolean(isVacuumEnabled());
        buf.writeBoolean(isNestingEnabled());
    }
}
