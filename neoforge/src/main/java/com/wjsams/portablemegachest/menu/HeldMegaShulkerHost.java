package com.wjsams.portablemegachest.menu;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.inventory.NeoForgeInventories;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.config.ModConfig;
import com.wjsams.portablemegachest.item.MegaShulkerBoxItem;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

/**
 * Lock/contents host backed by a Mega Shulker item stack in a player inventory slot.
 */
public final class HeldMegaShulkerHost implements MegaLockHost {
    private final ServerPlayer player;
    private final int slot;

    public HeldMegaShulkerHost(ServerPlayer player, int slot) {
        this.player = player;
        this.slot = slot;
    }

    public int slot() {
        return slot;
    }

    public ItemStack stack() {
        return player.getInventory().getItem(slot);
    }

    public boolean stillHolding() {
        ItemStack stack = stack();
        return stack.getItem() instanceof MegaShulkerBoxItem;
    }

    public ItemStacksResourceHandler createHandler() {
        ItemStack stack = stack();
        MegaContents contents = stack.getOrDefault(ModRegistries.MEGA_CONTENTS.get(), MegaContents.EMPTY);
        MegaChestTier tier = MegaShulkerBoxItem.tierFromStack(stack);
        int slots = contents.size() > 0 ? contents.size() : ModConfig.slotsFor(tier);
        ItemStacksResourceHandler handler = new ItemStacksResourceHandler(slots) {
            @Override
            protected void onContentsChanged(int index, ItemStack previousStack) {
                writeContents(this);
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
                    return MegaShulkerBoxItem.modsFrom(stack()).nestingActive();
                }
                return true;
            }
        };
        if (contents.size() > 0) {
            NeoForgeInventories.applyTo(contents, handler);
        }
        return handler;
    }

    public void writeContents(ItemStacksResourceHandler handler) {
        ItemStack stack = stack();
        if (!(stack.getItem() instanceof MegaShulkerBoxItem)) {
            return;
        }
        stack.set(ModRegistries.MEGA_CONTENTS.get(), NeoForgeInventories.fromHandler(handler));
    }

    @Override
    public boolean hasPasscode() {
        return stack().getOrDefault(ModRegistries.MEGA_LOCK.get(), MegaLock.EMPTY).hasPasscode();
    }

    @Override
    public boolean lockWith(String newCode) {
        ItemStack stack = stack();
        if (!(stack.getItem() instanceof MegaShulkerBoxItem)) {
            return false;
        }
        MegaLock current = stack.getOrDefault(ModRegistries.MEGA_LOCK.get(), MegaLock.EMPTY);
        String normalized = MegaLock.normalize(newCode);
        String passcode = normalized.isEmpty() ? current.passcode() : normalized;
        if (passcode.isEmpty()) {
            return false;
        }
        stack.set(ModRegistries.MEGA_LOCK.get(), new MegaLock(passcode, true));
        return true;
    }

    @Override
    public void clearLock() {
        ItemStack stack = stack();
        if (stack.getItem() instanceof MegaShulkerBoxItem) {
            stack.remove(ModRegistries.MEGA_LOCK.get());
        }
    }

    @Override
    public void markStorageChanged() {
        // Item stack components are already mutated in place.
    }

    public static MegaLockHost clientHost(boolean hasPasscode) {
        return new MegaLockHost() {
            private boolean passcode = hasPasscode;

            @Override
            public boolean hasPasscode() {
                return passcode;
            }

            @Override
            public boolean lockWith(String newCode) {
                passcode = true;
                return true;
            }

            @Override
            public void clearLock() {
                passcode = false;
            }

            @Override
            public void markStorageChanged() {}
        };
    }
}
