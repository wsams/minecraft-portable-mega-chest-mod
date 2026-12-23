package com.wjsams.portablemegachest.fabric.blockentity;

import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.config.MegaChestConfig;
import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.fabric.block.MegaChestBlock;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaLidAnimation;
import com.wjsams.portablemegachest.block.MegaLidHost;
import com.wjsams.portablemegachest.block.MegaLidTracker;
import com.wjsams.portablemegachest.fabric.inventory.ContainerMegaInventory;
import com.wjsams.portablemegachest.fabric.inventory.MegaContainerSerialization;
import com.wjsams.portablemegachest.fabric.item.MegaChestItem;
import com.wjsams.portablemegachest.fabric.menu.MegaChestMenu;
import com.wjsams.portablemegachest.inventory.MegaInventory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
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
import org.jspecify.annotations.Nullable;

public class MegaChestBlockEntity extends BlockEntity implements MenuProvider, MegaStorageBlockEntity, MegaLidHost {
    private final MegaLidTracker lidTracker = new MegaLidTracker(
            this, MegaLidAnimation.Style.HINGE, SoundEvents.CHEST_OPEN, SoundEvents.CHEST_CLOSE,
            player -> player.containerMenu instanceof MegaChestMenu menu && menu.isHostedBy(this));
    private SimpleContainer inventory;
    private int slotCount;
    private int dyeColor = -1;
    private String passcode = "";
    private boolean locked;
    private int contentRevision;

    public MegaChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.MEGA_CHEST_BE, pos, state);
        this.slotCount = MegaChestConfig.slotsFor(state.getValue(MegaChestBlock.TIER));
        this.inventory = createInventory(this.slotCount);
    }

    private SimpleContainer createInventory(int size) {
        SimpleContainer container = new SimpleContainer(size) {
            @Override
            public void setChanged() {
                super.setChanged();
                contentRevision++;
                MegaChestBlockEntity.this.setChanged();
            }

            @Override
            public boolean canPlaceItem(int index, ItemStack stack) {
                return !stack.is(ModRegistries.MEGA_CHEST_ITEM)
                        && !stack.is(ModRegistries.MEGA_ENDER_CHEST_ITEM)
                        && !stack.is(ModRegistries.MEGA_SHULKER_BOX_ITEM)
                        && !stack.is(ModRegistries.MEGA_WRENCH_ITEM);
            }
        };
        return container;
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

    @Override
    public void markStorageChanged() {
        setChanged();
    }

    @Override
    public Container getContainer() {
        return inventory;
    }

    @Override
    public MegaInventory getMegaInventory() {
        return new ContainerMegaInventory(inventory);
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
        return MegaContents.fromInventory(getMegaInventory());
    }

    public void loadFromItem(ItemStack stack) {
        MegaContents contents = stack.getOrDefault(ModRegistries.MEGA_CONTENTS, MegaContents.EMPTY);
        if (contents.size() > 0) {
            resize(contents.size());
            contents.applyTo(getMegaInventory());
        } else {
            MegaChestTier tier = MegaChestItem.tierFromStack(stack);
            resize(MegaChestConfig.slotsFor(tier));
        }
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        dyeColor = dyed != null ? dyed.rgb() : -1;
        applyLock(stack.getOrDefault(ModRegistries.MEGA_LOCK, MegaLock.EMPTY));
        setChangedAndSync();
    }

    public void writeToItem(ItemStack stack) {
        stack.set(ModRegistries.MEGA_CONTENTS, toContents());
        if (hasPasscode() || locked) {
            stack.set(ModRegistries.MEGA_LOCK, toLock());
        } else {
            stack.remove(ModRegistries.MEGA_LOCK);
        }
        if (hasDyeColor()) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(dyeColor));
        } else {
            stack.remove(DataComponents.DYED_COLOR);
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
        SimpleContainer old = inventory;
        int oldSize = old == null ? 0 : old.getContainerSize();
        slotCount = Math.max(27, newSize);
        inventory = createInventory(slotCount);
        if (old != null) {
            int copy = Math.min(oldSize, slotCount);
            for (int i = 0; i < copy; i++) {
                ItemStack stack = old.getItem(i);
                if (!stack.isEmpty()) {
                    inventory.setItem(i, stack.copy());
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
        MegaContainerSerialization.saveAllItems(output, inventory.getItems());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int saved = input.getIntOr("SlotCount", MegaChestConfig.slotsFor(getTier()));
        resize(saved);
        dyeColor = input.getIntOr("Color", -1);
        passcode = MegaLock.normalize(input.getStringOr("Passcode", ""));
        locked = input.getBooleanOr("Locked", false) && !passcode.isEmpty();
        NonNullList<ItemStack> items = inventory.getItems();
        MegaContainerSerialization.loadAllItems(input, items);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Color", dyeColor);
        tag.putInt("SlotCount", slotCount);
        tag.putBoolean("Locked", isLocked());
        tag.putBoolean("HasPasscode", hasPasscode());
        return tag;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(getTier().translationKey());
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new MegaChestMenu(containerId, playerInventory, this);
    }
}
