package com.wjsams.portablemegachest.fabric.blockentity;

import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.fabric.network.MegaChestNetwork;
import com.wjsams.portablemegachest.fabric.network.NetworkInventory;
import com.wjsams.portablemegachest.furnace.AbstractMegaFurnaceBlockEntity;
import com.wjsams.portablemegachest.furnace.FurnaceNetworkStorage;
import com.wjsams.portablemegachest.furnace.MegaFurnaceMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class MegaFurnaceBlockEntity extends AbstractMegaFurnaceBlockEntity {
    public MegaFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.MEGA_FURNACE_BE, pos, state);
    }

    @Override
    protected MenuType<MegaFurnaceMenu> menuType() {
        return ModRegistries.MEGA_FURNACE_MENU;
    }

    @Override
    protected @Nullable FurnaceNetworkStorage findNetwork(ServerLevel level) {
        MegaChestNetwork network = MegaChestNetwork.discoverFrom(level, getBlockPos());
        return network.isEmpty() ? null : new NetworkInventory(network);
    }

    @Override
    protected boolean isForbiddenItem(ItemStack stack) {
        return stack.is(ModRegistries.MEGA_CHEST_ITEM)
                || stack.is(ModRegistries.MEGA_ENDER_CHEST_ITEM)
                || stack.is(ModRegistries.MEGA_SHULKER_BOX_ITEM)
                || stack.is(ModRegistries.MEGA_WRENCH_ITEM)
                || stack.is(ModRegistries.MEGA_FURNACE_ITEM);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        applyLock(components.get(ModRegistries.MEGA_LOCK));
        super.applyImplicitComponents(components);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        MegaLock lock = toLock();
        if (lock.hasPasscode()) {
            components.set(ModRegistries.MEGA_LOCK, lock);
        }
    }
}
