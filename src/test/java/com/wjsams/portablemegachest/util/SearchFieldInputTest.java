package com.wjsams.portablemegachest.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SearchFieldInputTest {
    @Test
    void unfocusedFieldNeverConsumes() {
        assertFalse(SearchFieldInput.shouldConsumeKeyPress(false, false, false));
        assertFalse(SearchFieldInput.shouldConsumeKeyPress(false, true, false));
        assertFalse(SearchFieldInput.shouldConsumeKeyPress(false, false, true));
    }

    @Test
    void focusedFieldConsumesLettersSoOverlayBindsCannotStealThem() {
        // Typing "a" / craft: EditBox does not handle letters in keyPressed.
        assertTrue(SearchFieldInput.shouldConsumeKeyPress(true, false, false));
    }

    @Test
    void focusedFieldConsumesWhenEditBoxHandledTheKey() {
        assertTrue(SearchFieldInput.shouldConsumeKeyPress(true, true, false));
        // Even Escape if the box somehow handled it first.
        assertTrue(SearchFieldInput.shouldConsumeKeyPress(true, true, true));
    }

    @Test
    void focusedFieldDoesNotConsumeUnhandledEscapeSoContainerCanClose() {
        assertFalse(SearchFieldInput.shouldConsumeKeyPress(true, false, true));
    }
}
