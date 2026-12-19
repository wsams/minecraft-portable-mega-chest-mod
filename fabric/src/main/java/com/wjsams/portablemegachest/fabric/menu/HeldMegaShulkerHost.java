package com.wjsams.portablemegachest.fabric.menu;

import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.component.MegaShulkerMods;
import com.wjsams.portablemegachest.config.MegaChestConfig;
import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.fabric.inventory.ContainerMegaInventory;
import com.wjsams.portablemegachest.fabric.item.MegaShulkerBoxItem;
import com.wjsams.portablemegachest.inventory.MegaInventory;
import com.wjsams.portablemegachest.menu.MegaLockHost;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

public final class HeldMegaShulkerHost implements MegaLockHost {
    private final ServerPlayer player;
    private final int slot;

    public HeldMegaShulkerHost(ServerPlayer player, int slot) {
        this.player = player;
        this.slot = slot;
    }

    public int slot() { return slot; }

    public ItemStack stack() {
        return player.getInventory().getItem(slot);
    }

    public boolean stillHolding() {
        return stack().getItem() instanceof MegaShulkerBoxItem;
    }

    public SimpleContainer createHandler() {
        ItemStack stack = stack();
        MegaContents contents = stack.getOrDefault(ModRegistries.MEGA_CONTENTS, MegaContents.EMPTY);
        MegaChestTier tier = MegaShulkerBoxItem.tierFromStack(stack);
        int slots = contents.size() > 0 ? contents.size() : MegaChestConfig.slotsFor(tier);
        SimpleContainer container = new SimpleContainer(slots) {
            @Override
            public void setChanged() {
                super.setChanged();
                writeContents(this);
            }

            @Override
            public boolean canPlaceItem(int index, ItemStack s) {
                if (s.isEmpty()) return true;
                if (s.is(ModRegistries.MEGA_SHULKER_BOX_ITEM) || s.is(ModRegistries.MEGA_ENDER_CHEST_ITEM)
                        || s.is(ModRegistries.MEGA_WRENCH_ITEM)) {
                    return false;
                }
                if (s.is(ModRegistries.MEGA_CHEST_ITEM)) {
                    return MegaShulkerBoxItem.modsFrom(stack()).nestingActive();
                }
                return true;
            }
        };
        if (contents.size() > 0) {
            MegaInventory inv = new ContainerMegaInventory(container);
            contents.applyTo(inv);
        }
        return container;
    }

    public void writeContents(SimpleContainer container) {
        ItemStack stack = stack();
        if (!(stack.getItem() instanceof MegaShulkerBoxItem)) return;
        stack.set(ModRegistries.MEGA_CONTENTS, MegaContents.fromInventory(new ContainerMegaInventory(container)));
    }

    @Override
    public boolean hasPasscode() {
        return stack().getOrDefault(ModRegistries.MEGA_LOCK, MegaLock.EMPTY).hasPasscode();
    }

    @Override
    public boolean lockWith(String newCode) {
        ItemStack stack = stack();
        if (!(stack.getItem() instanceof MegaShulkerBoxItem)) return false;
        MegaLock current = stack.getOrDefault(ModRegistries.MEGA_LOCK, MegaLock.EMPTY);
        String normalized = MegaLock.normalize(newCode);
        String passcode = normalized.isEmpty() ? current.passcode() : normalized;
        if (passcode.isEmpty()) return false;
        stack.set(ModRegistries.MEGA_LOCK, new MegaLock(passcode, true));
        return true;
    }

    @Override
    public void clearLock() {
        ItemStack stack = stack();
        if (stack.getItem() instanceof MegaShulkerBoxItem) {
            stack.remove(ModRegistries.MEGA_LOCK);
        }
    }

    @Override
    public void markStorageChanged() {}

    public static MegaLockHost clientHost(boolean hasPasscode) {
        return new MegaLockHost() {
            private boolean passcode = hasPasscode;

            @Override public boolean hasPasscode() { return passcode; }

            @Override
            public boolean lockWith(String newCode) { passcode = true; return true; }

            @Override
            public void clearLock() { passcode = false; }

            @Override
            public void markStorageChanged() {}
        };
    }
}
