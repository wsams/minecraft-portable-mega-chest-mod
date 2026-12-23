package com.wjsams.portablemegachest.guide;

import java.util.List;

/**
 * Chapter order and page counts for the Portable Mega Handbook. Page text lives in the lang file
 * under {@link #pageKey}; this class stays free of Minecraft types so unit tests can check it.
 */
public final class HandbookLayout {
    public static final String PREFIX = "book.portablemegachest.handbook.";
    public static final String TITLE_KEY = PREFIX + "title";
    public static final String INTRO_KEY = PREFIX + "intro";
    public static final String CONTENTS_KEY = PREFIX + "contents";

    /** Pages before the first chapter: the title page and the contents page. */
    public static final int FRONT_PAGES = 2;

    public record Chapter(String id, int pages) {}

    public static final List<Chapter> CHAPTERS = List.of(
            new Chapter("chests", 4),
            new Chapter("upgrading", 1),
            new Chapter("coloring", 1),
            new Chapter("using", 1),
            new Chapter("locks", 2),
            new Chapter("networks", 3),
            new Chapter("furnace", 4),
            new Chapter("wrench", 4),
            new Chapter("ender", 2),
            new Chapter("shulker", 3),
            new Chapter("locators", 2),
            new Chapter("death", 2),
            new Chapter("advancements", 1));

    private HandbookLayout() {}

    public static String chapterTitleKey(Chapter chapter) {
        return PREFIX + "chapter." + chapter.id();
    }

    /** Lang key of page {@code page} (1-based) of {@code chapter}. */
    public static String pageKey(Chapter chapter, int page) {
        return PREFIX + chapter.id() + "." + page;
    }

    /** 0-based index of the chapter's first page in the whole book. */
    public static int firstPageIndex(Chapter chapter) {
        int index = FRONT_PAGES;
        for (Chapter c : CHAPTERS) {
            if (c.equals(chapter)) {
                return index;
            }
            index += c.pages();
        }
        throw new IllegalArgumentException("unknown chapter " + chapter.id());
    }

    public static int totalPages() {
        return FRONT_PAGES + CHAPTERS.stream().mapToInt(Chapter::pages).sum();
    }
}
