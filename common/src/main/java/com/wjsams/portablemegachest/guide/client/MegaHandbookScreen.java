package com.wjsams.portablemegachest.guide.client;

import com.wjsams.portablemegachest.guide.MegaHandbookPages;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;

/** Opens the handbook in the vanilla book screen. Client only. */
public final class MegaHandbookScreen {
    private MegaHandbookScreen() {}

    public static void open() {
        Minecraft.getInstance().gui.setScreen(new BookViewScreen(new BookViewScreen.BookAccess(MegaHandbookPages.build())));
    }
}
