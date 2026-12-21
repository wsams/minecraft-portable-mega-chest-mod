package com.wjsams.portablemegachest.blockentity;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestBlock;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaLidAnimation;
import com.wjsams.portablemegachest.block.MegaLidHost;
import com.wjsams.portablemegachest.block.MegaLidTracker;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.inventory.NeoForgeInventories;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.config.ModConfig;
import com.wjsams.portablemegachest.item.MegaChestItem;
import com.wjsams.portablemegachest.menu.MegaChestMenu;
import com.wjsams.portablemegachest.menu.MegaLockHost;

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
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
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

public class MegaChestBlockEntity extends BlockEntity implements MenuProvider, MegaStorageBlockEntity, MegaLidHost {
    private final MegaLidTracker lidTracker = new MegaLidTracker(
            this, MegaLidAnimation.Style.HINGE, SoundEvents.CHEST_OPEN, SoundEvents.CHEST_CLOSE,
            player -> player.containerMenu instanceof MegaChestMenu menu && menu.isHostedBy(this));
    private ItemStacksResourceHandler inventory;
    private int slotCount;
    private int dyeColor = -1; // -1 = undyed
    private String passcode = "";
    private boolean locked;
    /** Bumps whenever a slot changes, so the console can resend crafting stock. */
    private int contentRevision;

    public MegaChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.MEGA_CHEST_BE.get(), pos, state);
        this.slotCount = ModConfig.slotsFor(state.getValue(MegaChestBlock.TIER));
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
                return !resource.is(ModRegistries.MEGA_CHEST_ITEM.get())
                        && !resource.is(ModRegistries.MEGA_ENDER_CHEST_ITEM.get())
                        && !resource.is(ModRegistries.MEGA_SHULKER_BOX_ITEM.get())
                        && !resource.is(ModRegistries.MEGA_WRENCH_ITEM.get());
            }
        };
    }

    @Override
    public void markStorageChanged() {
        setChanged();
    }

    @Override
    public MegaLidTracker lidTracker() {
        return lidTracker;
    }

    public static void lidAnimateTick(Level level, BlockPos pos, BlockState state, MegaChestBlockEntity be) {
        be.lidTracker.lid().tick();
    }

    @Override
    public boolean triggerEvent(int id, int data) {
        return lidTracker.triggerEvent(id, data) || super.triggerEvent(id, data);
    }

    public ItemStacksResourceHandler getInventory() {
        return inventory;
    }

    public int getSlotCount() {
        return slotCount;
    }

    public int contentRevision() {
        return contentRevision;
    }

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

    /** Unlock with a matching key; passcode stays set. */
    public void unlock() {
        if (locked) {
            locked = false;
            setChangedAndSync();
        }
    }

    /**
     * Set or keep the passcode and lock. Empty {@code newCode} reuses the existing passcode.
     * Returns false if there is nothing to lock with.
     */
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

    public MegaChestTier getTier() {
        return getBlockState().getValue(MegaChestBlock.TIER);
    }

    public boolean hasDyeColor() {
        return dyeColor >= 0;
    }

    public int getTintColor() {
        return hasDyeColor() ? ARGB.opaque(dyeColor) : getTier().defaultColor();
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
            MegaChestTier tier = MegaChestItem.tierFromStack(stack);
            resize(ModConfig.slotsFor(tier));
        }
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        dyeColor = dyed != null ? dyed.rgb() : -1;
        applyLock(stack.getOrDefault(ModRegistries.MEGA_LOCK.get(), MegaLock.EMPTY));
        setChangedAndSync();
    }

    public void writeToItem(ItemStack stack) {
        stack.set(ModRegistries.MEGA_CONTENTS.get(), toContents());
        if (hasPasscode() || locked) {
            stack.set(ModRegistries.MEGA_LOCK.get(), toLock());
        } else {
            stack.remove(ModRegistries.MEGA_LOCK.get());
        }
        if (hasDyeColor()) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(dyeColor));
        } else {
            stack.remove(DataComponents.DYED_COLOR);
        }
    }

    /** Client menus and chunk sync call this so the handler matches the saved size. */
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
        output.putInt("Color", dyeColor);
        output.putString("Passcode", passcode);
        output.putBoolean("Locked", locked);
        inventory.serialize(output.child("Inventory"));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int saved = input.getIntOr("SlotCount", ModConfig.slotsFor(getTier()));
        resize(saved);
        dyeColor = input.getIntOr("Color", -1);
        passcode = MegaLock.normalize(input.getStringOr("Passcode", ""));
        locked = input.getBooleanOr("Locked", false) && !passcode.isEmpty();
        inventory.deserialize(input.childOrEmpty("Inventory"));
        growToSlotCount();
    }

    /** NeoForge's deserialize swaps in the saved stack list as-is, so NBT with fewer entries would shrink the chest. */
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
        tag.putInt("Color", dyeColor);
        tag.putInt("SlotCount", slotCount);
        // Never sync the plaintext passcode to nearby clients.
        tag.putBoolean("Locked", isLocked());
        tag.putBoolean("HasPasscode", hasPasscode());
        return tag;
    }

    @Override
    public void handleUpdateTag(ValueInput input) {
        dyeColor = input.getIntOr("Color", -1);
        ensureSlotCount(input.getIntOr("SlotCount", slotCount));
        // Client only needs lock flags for hoppers/UI; passcode stays server-side.
        locked = input.getBooleanOr("Locked", false);
        if (!input.getBooleanOr("HasPasscode", false)) {
            passcode = "";
            locked = false;
        } else if (passcode.isEmpty()) {
            // Placeholder so isLocked()/hasPasscode() work on the client without the secret.
            passcode = "?";
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(getTier().translationKey());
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
    }
}
