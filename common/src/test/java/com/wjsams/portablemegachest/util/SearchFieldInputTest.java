package com.wjsams.portablemegachest.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Spec: gui-menus.md — JEI-safe search/passcode key policy. */
class SearchFieldInputTest {
    @Test
    void inactiveFieldNeverConsumes() {
        assertFalse(SearchFieldInput.shouldConsumeKeyPress(false, false, false));
        assertFalse(SearchFieldInput.shouldConsumeKeyPress(false, true, false));
        assertFalse(SearchFieldInput.shouldConsumeKeyPress(false, false, true));
    }

    @Test
    void focusedFieldConsumesLettersSoJeiCannotStealThem() {
        assertTrue(SearchFieldInput.shouldConsumeKeyPress(true, false, false));
    }

    @Test
    void focusedFieldConsumesWhenEditBoxAlreadyHandled() {
        assertTrue(SearchFieldInput.shouldConsumeKeyPress(true, true, false));
        assertTrue(SearchFieldInput.shouldConsumeKeyPress(true, true, true));
    }

    @Test
    void escapeFallsThroughSoContainerCanClose() {
        assertFalse(SearchFieldInput.shouldConsumeKeyPress(true, false, true));
    }

    @Test
    void inventoryKeyEIsNonEscapeAndConsumedWhileFocused() {
        // E is just another non-Escape key from this helper's perspective.
        assertTrue(SearchFieldInput.shouldConsumeKeyPress(true, false, false));
    }
}
