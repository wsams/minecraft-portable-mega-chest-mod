package com.wjsams.portablemegachest.client;

import com.wjsams.portablemegachest.furnace.MegaFurnaceMenu;
import com.wjsams.portablemegachest.furnace.client.MegaFurnaceScreen;
import com.wjsams.portablemegachest.network.ClearLockPacket;
import com.wjsams.portablemegachest.network.LockPacket;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class NeoForgeMegaFurnaceScreen extends MegaFurnaceScreen {
    public NeoForgeMegaFurnaceScreen(MegaFurnaceMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
    }

    @Override
    protected void sendLock(String code) {
        ClientPacketDistributor.sendToServer(new LockPacket(code));
    }

    @Override
    protected void sendClearLock() {
        ClientPacketDistributor.sendToServer(new ClearLockPacket());
    }
}
