package com.wjsams.portablemegachest.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.config.MegaChestConfig;
import com.wjsams.portablemegachest.furnace.MegaFurnaceLayout;
import com.wjsams.portablemegachest.guide.HandbookLayout.Chapter;
import com.wjsams.portablemegachest.util.WrenchCapacity;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Builds the handbook's pages from lang keys each time it opens, filling in the current config
 * (tier sizes, network cap, wrench capacity) so the numbers match the server.
 */
public final class MegaHandbookPages {
    private MegaHandbookPages() {}

    public static List<Component> build() {
        List<Component> pages = new ArrayList<>(HandbookLayout.totalPages());
        pages.add(titled(Component.translatable(HandbookLayout.TITLE_KEY),
                Component.translatable(HandbookLayout.INTRO_KEY)));
        pages.add(contents());
        for (Chapter chapter : HandbookLayout.CHAPTERS) {
            for (int page = 1; page <= chapter.pages(); page++) {
                Component body = Component.translatable(HandbookLayout.pageKey(chapter, page), args(chapter.id(), page));
                pages.add(page == 1
                        ? titled(Component.translatable(HandbookLayout.chapterTitleKey(chapter)), body)
                        : body);
            }
        }
        return pages;
    }

    private static Component titled(MutableComponent title, Component body) {
        return Component.empty()
                .append(title.withStyle(ChatFormatting.BOLD))
                .append("\n\n")
                .append(body);
    }

    private static Component contents() {
        MutableComponent page = Component.translatable(HandbookLayout.CONTENTS_KEY).withStyle(ChatFormatting.BOLD);
        for (Chapter chapter : HandbookLayout.CHAPTERS) {
            int target = HandbookLayout.firstPageIndex(chapter) + 1;
            page.append(Component.literal("\n").withStyle(style -> style.withBold(false)));
            page.append(Component.translatable(HandbookLayout.chapterTitleKey(chapter))
                    .withStyle(style -> style.withBold(false)
                            .withColor(ChatFormatting.DARK_BLUE)
                            .withClickEvent(new ClickEvent.ChangePage(target))));
        }
        return page;
    }

    private static Object[] args(String chapter, int page) {
        return switch (chapter + "." + page) {
            case "chests.2" -> perTier(MegaChestConfig::slotsFor);
            case "networks.2" -> new Object[] {MegaChestConfig.maxNetworkSize()};
            case "furnace.2" -> perTier(tier -> MegaFurnaceLayout.lanesFor(tier.chestEquivalent()));
            case "wrench.3" -> perTier(tier -> WrenchCapacity.limit(
                    tier.chestEquivalent(), MegaChestTier.NETHERITE.chestEquivalent(), MegaChestConfig.maxNetworkSize()));
            case "ender.2" -> new Object[] {MegaChestConfig.slotsFor(MegaChestTier.DIAMOND)};
            default -> new Object[0];
        };
    }

    private static Object[] perTier(ToIntFunction<MegaChestTier> value) {
        MegaChestTier[] tiers = MegaChestTier.values();
        Object[] out = new Object[tiers.length];
        for (int i = 0; i < tiers.length; i++) {
            out[i] = value.applyAsInt(tiers[i]);
        }
        return out;
    }
}
