package com.wjsams.portablemegachest.fabric.client;

import com.wjsams.portablemegachest.fabric.network.ClearLockPacket;
import com.wjsams.portablemegachest.fabric.network.LockPacket;
import com.wjsams.portablemegachest.furnace.MegaFurnaceMenu;
import com.wjsams.portablemegachest.furnace.client.MegaFurnaceScreen;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class FabricMegaFurnaceScreen extends MegaFurnaceScreen {
    public FabricMegaFurnaceScreen(MegaFurnaceMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
    }

    @Override
    protected void sendLock(String code) {
        ClientPlayNetworking.send(new LockPacket(code));
    }

    @Override
    protected void sendClearLock() {
        ClientPlayNetworking.send(new ClearLockPacket());
    }
}
