package com.wjsams.portablemegachest.blockentity;

import java.util.UUID;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaEnderChestBlock;
import com.wjsams.portablemegachest.block.MegaLidAnimation;
import com.wjsams.portablemegachest.block.MegaLidHost;
import com.wjsams.portablemegachest.block.MegaLidTracker;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.item.MegaEnderChestItem;
import com.wjsams.portablemegachest.menu.MegaChestMenu;
import com.wjsams.portablemegachest.menu.MegaLockHost;
import com.wjsams.portablemegachest.storage.MegaEnderInventories;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import org.jspecify.annotations.Nullable;

/**
 * Terminal for the per-player mega-ender inventory. Holds owner (hoppers), lock, and dye only.
 */
public class MegaEnderChestBlockEntity extends BlockEntity implements MenuProvider, MegaLockHost, MegaLidHost {
    private final MegaLidTracker lidTracker = new MegaLidTracker(
            this, MegaLidAnimation.Style.HINGE, SoundEvents.ENDER_CHEST_OPEN, SoundEvents.ENDER_CHEST_CLOSE,
            player -> player.containerMenu instanceof MegaChestMenu menu && menu.isHostedBy(this));
    private @Nullable UUID owner;
    private int dyeColor = -1;
    private String passcode = "";
    private boolean locked;

    public MegaEnderChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.MEGA_ENDER_CHEST_BE.get(), pos, state);
    }

    public @Nullable UUID getOwner() {
        return owner;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        setChangedAndSync();
    }

    public @Nullable ItemStacksResourceHandler getOwnerInventory() {
        if (owner == null || !(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return MegaEnderInventories.get(serverLevel).getInventory(owner);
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

    @Override
    public MegaLidTracker lidTracker() {
        return lidTracker;
    }

    public static void lidAnimateTick(Level level, BlockPos pos, BlockState state, MegaEnderChestBlockEntity be) {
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

    public MegaLock toLock() {
        return new MegaLock(passcode, locked);
    }

    public void applyLock(MegaLock lock) {
        MegaLock value = lock == null ? MegaLock.EMPTY : lock;
        passcode = MegaLock.normalize(value.passcode());
        locked = value.locked() && !passcode.isEmpty();
    }

    public boolean hasDyeColor() {
        return dyeColor >= 0;
    }

    public int getTintColor() {
        return hasDyeColor() ? ARGB.opaque(dyeColor) : getBlockState().getValue(MegaEnderChestBlock.TIER).defaultColor();
    }

    public void loadFromItem(ItemStack stack) {
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        dyeColor = dyed != null ? dyed.rgb() : -1;
        applyLock(stack.getOrDefault(ModRegistries.MEGA_LOCK.get(), MegaLock.EMPTY));
        setChangedAndSync();
    }

    public void writeToItem(ItemStack stack) {
        // Contents stay in per-player storage — never written to the item.
        stack.set(DataComponents.BLOCK_STATE,
                MegaEnderChestItem.stateFor(getBlockState().getValue(MegaEnderChestBlock.TIER)));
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

    private void setChangedAndSync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Color", dyeColor);
        output.putString("Passcode", passcode);
        output.putBoolean("Locked", locked);
        if (owner != null) {
            output.store("Owner", UUIDUtil.CODEC, owner);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        dyeColor = input.getIntOr("Color", -1);
        passcode = MegaLock.normalize(input.getStringOr("Passcode", ""));
        locked = input.getBooleanOr("Locked", false) && !passcode.isEmpty();
        owner = input.read("Owner", UUIDUtil.CODEC).orElse(null);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Color", dyeColor);
        tag.putBoolean("Locked", isLocked());
        tag.putBoolean("HasPasscode", hasPasscode());
        return tag;
    }

    @Override
    public void handleUpdateTag(ValueInput input) {
        dyeColor = input.getIntOr("Color", -1);
        locked = input.getBooleanOr("Locked", false);
        if (!input.getBooleanOr("HasPasscode", false)) {
            passcode = "";
            locked = false;
        } else if (passcode.isEmpty()) {
            passcode = "?";
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.portablemegachest.mega_ender_chest");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        ItemStacksResourceHandler handler;
        if (level instanceof ServerLevel serverLevel) {
            handler = MegaEnderInventories.get(serverLevel).getInventory(player.getUUID());
        } else {
            handler = new ItemStacksResourceHandler(MegaEnderInventories.slotCount());
        }
        return new MegaChestMenu(
                containerId,
                playerInventory,
                handler,
                this,
                ContainerLevelAccess.create(level, worldPosition),
                ModRegistries.MEGA_ENDER_CHEST.get());
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(worldPosition);
        buf.writeVarInt(MegaEnderInventories.slotCount());
        buf.writeBoolean(hasPasscode());
    }
}
