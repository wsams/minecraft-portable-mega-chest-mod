package com.wjsams.portablemegachest.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.wjsams.portablemegachest.guide.HandbookLayout.Chapter;

/** Spec: handbook-advancements.md — every handbook page and advancement has text that fits. */
class HandbookContentTest {
    private static final Path LANG = Path.of("src/main/resources/assets/portablemegachest/lang/en_us.json");
    private static final Path ADVANCEMENTS = Path.of("src/main/resources/data/portablemegachest/advancement");
    private static final Pattern ENTRY = Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern TRANSLATE = Pattern.compile("\"translate\"\\s*:\\s*\"([^\"]+)\"");

    /** The vanilla book shows 14 lines; a line holds roughly 19 average-width characters. */
    private static final int LINES_PER_PAGE = 14;
    private static final int CHARS_PER_LINE = 19;

    private static Map<String, String> lang() throws IOException {
        Map<String, String> out = new HashMap<>();
        Matcher m = ENTRY.matcher(Files.readString(LANG));
        while (m.find()) {
            out.put(m.group(1), m.group(2).replace("\\n", "\n"));
        }
        return out;
    }

    @Test
    void everyPageHasText() throws IOException {
        Map<String, String> lang = lang();
        for (String key : List.of(HandbookLayout.TITLE_KEY, HandbookLayout.INTRO_KEY, HandbookLayout.CONTENTS_KEY)) {
            assertNotNull(lang.get(key), "missing " + key);
        }
        for (Chapter chapter : HandbookLayout.CHAPTERS) {
            assertNotNull(lang.get(HandbookLayout.chapterTitleKey(chapter)), "missing title for " + chapter.id());
            for (int page = 1; page <= chapter.pages(); page++) {
                String key = HandbookLayout.pageKey(chapter, page);
                assertNotNull(lang.get(key), "missing " + key);
            }
            assertFalse(lang.containsKey(HandbookLayout.pageKey(chapter, chapter.pages() + 1)),
                    "chapter " + chapter.id() + " has more lang pages than HandbookLayout lists");
        }
    }

    @Test
    void pagesFitOnABookPage() throws IOException {
        Map<String, String> lang = lang();
        assertTrue(1 + HandbookLayout.CHAPTERS.size() <= LINES_PER_PAGE, "contents page overflows");
        for (Chapter chapter : HandbookLayout.CHAPTERS) {
            assertTrue(lang.get(HandbookLayout.chapterTitleKey(chapter)).length() <= CHARS_PER_LINE,
                    "chapter title wraps on the contents page: " + chapter.id());
            for (int page = 1; page <= chapter.pages(); page++) {
                String key = HandbookLayout.pageKey(chapter, page);
                // Chapter openers carry a bold title line and a blank line.
                int lines = wrappedLines(lang.get(key)) + (page == 1 ? 2 : 0);
                assertTrue(lines <= LINES_PER_PAGE, key + " needs about " + lines + " lines");
            }
        }
        int intro = wrappedLines(lang.get(HandbookLayout.INTRO_KEY)) + 2;
        assertTrue(intro <= LINES_PER_PAGE, "intro needs about " + intro + " lines");
    }

    @Test
    void firstPageIndexesFollowChapterOrder() {
        Chapter first = HandbookLayout.CHAPTERS.getFirst();
        assertEquals(HandbookLayout.FRONT_PAGES, HandbookLayout.firstPageIndex(first));
        Chapter last = HandbookLayout.CHAPTERS.getLast();
        assertEquals(HandbookLayout.totalPages() - last.pages(), HandbookLayout.firstPageIndex(last));
    }

    @Test
    void advancementTextIsTranslated() throws IOException {
        Map<String, String> lang = lang();
        List<String> missing = new ArrayList<>();
        try (Stream<Path> files = Files.walk(ADVANCEMENTS)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                Matcher m = TRANSLATE.matcher(Files.readString(file));
                while (m.find()) {
                    if (!lang.containsKey(m.group(1))) {
                        missing.add(m.group(1));
                    }
                }
            }
        }
        assertTrue(missing.isEmpty(), "missing advancement lang keys: " + missing);
    }

    @Test
    void handbookGiftFlagAdvancementExists() {
        assertTrue(Files.isRegularFile(ADVANCEMENTS.resolve("handbook/received.json")));
        assertTrue(Files.isRegularFile(ADVANCEMENTS.resolve("main/root.json")));
    }

    /** Greedy word wrap with a sample number in place of each {@code %s}. */
    private static int wrappedLines(String text) {
        int lines = 0;
        for (String paragraph : text.replace("%s", "8888").split("\n", -1)) {
            int width = 0;
            lines++;
            for (String word : paragraph.split(" ")) {
                int needed = width == 0 ? word.length() : width + 1 + word.length();
                if (needed > CHARS_PER_LINE && width > 0) {
                    lines++;
                    width = word.length();
                } else {
                    width = needed;
                }
            }
        }
        return lines;
    }
}
