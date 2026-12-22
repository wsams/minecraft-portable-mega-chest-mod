package com.wjsams.portablemegachest.guide;

import com.wjsams.portablemegachest.Constants;
import com.wjsams.portablemegachest.config.MegaChestConfig;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Gives each player one handbook on their first join. The hidden advancement
 * {@link #RECEIVED} records the gift, so no extra player data is stored.
 */
public final class HandbookGift {
    public static final Identifier RECEIVED = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "handbook/received");
    private static final String CRITERION = "received";

    private HandbookGift() {}

    public static void onJoin(ServerPlayer player, Item handbook) {
        if (!MegaChestConfig.giveHandbookOnFirstJoin()) {
            return;
        }
        AdvancementHolder holder = player.level().getServer().getAdvancements().get(RECEIVED);
        if (holder == null) {
            return;
        }
        PlayerAdvancements advancements = player.getAdvancements();
        if (advancements.getOrStartProgress(holder).isDone()) {
            return;
        }
        ItemStack book = new ItemStack(handbook);
        if (!player.getInventory().add(book)) {
            player.drop(book, false, Prediction.SERVER_ONLY);
        }
        advancements.award(holder, CRITERION);
    }
}
